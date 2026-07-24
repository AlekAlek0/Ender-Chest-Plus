package net.alek.enderchestplus.util;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class InventorySorter {

    public static void sort(Inventory inventory) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
        }

        // Clear everything first — we'll rewrite it all back in sorted/merged order
        for (int i = 0; i < inventory.size(); i++) {
            inventory.setStack(i, ItemStack.EMPTY);
        }

        // Merge partial stacks of the same item (matching item + components) back together
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack stack : stacks) {
            boolean absorbed = false;

            for (ItemStack existing : merged) {
                if (ItemStack.areItemsAndComponentsEqual(existing, stack) && existing.getCount() < existing.getMaxCount()) {
                    int space = existing.getMaxCount() - existing.getCount();
                    int move = Math.min(space, stack.getCount());
                    existing.increment(move);
                    stack.decrement(move);
                    if (stack.isEmpty()) {
                        absorbed = true;
                        break;
                    }
                }
            }

            if (!stack.isEmpty()) {
                merged.add(stack);
                if (absorbed) {
                    // shouldn't happen (stack would be empty), but guards against double-adding
                }
            }
        }

        merged.sort(Comparator.comparing(stack -> Registries.ITEM.getId(stack.getItem()).toString()));

        for (int i = 0; i < merged.size() && i < inventory.size(); i++) {
            inventory.setStack(i, merged.get(i));
        }
    }
}