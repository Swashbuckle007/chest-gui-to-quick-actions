package com.example.quickchest.mixin;

import com.example.quickchest.QuickChestLogic;
import com.example.quickchest.QuickChestLogic.MenuAction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ContainerScreen.class)
public abstract class ContainerScreenMixin extends AbstractContainerScreen<ChestMenu> {

    @Unique
    private boolean quickMenuEnabled = false;
    @Unique
    private int lastActionHash = 0;

    public ContainerScreenMixin(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.quickMenuEnabled = QuickChestLogic.looksLikeServerMenu(this.menu);
        rebuildQuickMenu();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        List<MenuAction> actions = QuickChestLogic.extractActions(this.menu);
        int currentHash = actions.size() * 31 + (QuickChestLogic.looksLikeServerMenu(this.menu) ? 1 : 0);

        if (currentHash != this.lastActionHash) {
            this.lastActionHash = currentHash;
            if (!this.quickMenuEnabled && QuickChestLogic.looksLikeServerMenu(this.menu)) {
                this.quickMenuEnabled = true;
            }
            rebuildQuickMenu();
        }
    }

    @Unique
    private void rebuildQuickMenu() {
        this.clearWidgets();

        String toggleLabel = this.quickMenuEnabled ? "View Chest" : "Quick Menu";
        this.addRenderableWidget(Button.builder(Component.literal(toggleLabel), btn -> {
            this.quickMenuEnabled = !this.quickMenuEnabled;
            rebuildQuickMenu();
        }).bounds(this.width - 90, 8, 82, 20).build());

        if (!this.quickMenuEnabled) return;

        List<MenuAction> actions = QuickChestLogic.extractActions(this.menu);
        int buttonWidth = 200;
        int buttonHeight = 20;
        int spacing = 24;
        int startX = (this.width - buttonWidth) / 2;
        int maxVisible = Math.max(1, (this.height - 60) / spacing);
        int totalHeight = Math.min(actions.size(), maxVisible) * spacing;
        int startY = (this.height - totalHeight) / 2;

        for (int i = 0; i < Math.min(actions.size(), maxVisible); i++) {
            MenuAction action = actions.get(i);
            Component label = action.stack().getHoverName();

            this.addRenderableWidget(Button.builder(label, btn ->
                QuickChestLogic.clickSlot(this.menu, action.slotIndex())
            ).bounds(startX, startY + (i * spacing), buttonWidth, buttonHeight).build());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.quickMenuEnabled) {
            graphics.fill(0, 0, this.width, this.height, 0xFF101014);
            graphics.centeredText(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!this.quickMenuEnabled) {
            super.extractBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
    private void hideChestContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (this.quickMenuEnabled) {
            ci.cancel();
        }
    }

    @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
    private void hideChestLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.quickMenuEnabled) {
            ci.cancel();
        }
    }
}
