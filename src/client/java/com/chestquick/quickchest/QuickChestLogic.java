package com.chestquick.quickchest;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class QuickChestLogic {

    public record MenuAction(int slotIndex, ItemStack stack) {}

    private static boolean isFiller(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.endsWith("_stained_glass_pane") || path.equals("barrier");
    }

    public static boolean looksLikeServerMenu(ChestMenu menu) {
        int containerSlots = menu.getRowCount() * 9;
        int fillerCount = 0;

        for (int i = 0; i < containerSlots; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (isFiller(stack)) {
                fillerCount++;
            }
        }
        return fillerCount >= 2;
    }

    public static List<MenuAction> extractActions(ChestMenu menu) {
        List<MenuAction> actions = new ArrayList<>();
        int containerSlots = menu.getRowCount() * 9;

        for (int i = 0; i < containerSlots; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (stack.isEmpty() || isFiller(stack)) continue;

            actions.add(new MenuAction(i, stack));
        }
        return actions;
    }

    public static void clickSlot(ChestMenu menu, int slotIndex) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null || client.player == null) return;

        Slot slot = menu.getSlot(slotIndex);
        if (slot.hasItem()) {
            client.gameMode.handleContainerInput(
                menu.containerId,
                slotIndex,
                0,
                ContainerInput.PICKUP,
                client.player
            );
        }
    }
}
