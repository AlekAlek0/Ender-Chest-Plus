package net.alek.enderchestplus.networking;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class VirtualShulkerScreenHandler extends GenericContainerScreenHandler {

    private final int enderChestSlotIndex;

    public VirtualShulkerScreenHandler(int syncId, PlayerInventory playerInventory,
                                       Inventory virtualInventory, int enderChestSlotIndex) {
        super(ScreenHandlerType.GENERIC_9X3, syncId, playerInventory, virtualInventory, 3);
        this.enderChestSlotIndex = enderChestSlotIndex;
    }

    /**
     * Builds a handler backed by a temporary 27-slot inventory populated from the
     * shulker box ItemStack's stored contents (read via the ContainerComponent).
     */
    public static VirtualShulkerScreenHandler create(int syncId, PlayerInventory playerInventory,
                                                     ItemStack shulkerStack, int enderChestSlotIndex) {
        SimpleInventory virtualInventory = new SimpleInventory(27);

        ContainerComponent component = shulkerStack.get(DataComponentTypes.CONTAINER);
        if (component != null) {
            List<ItemStack> stacks = component.stream().toList();
            for (int i = 0; i < stacks.size() && i < 27; i++) {
                virtualInventory.setStack(i, stacks.get(i));
            }
        }

        return new VirtualShulkerScreenHandler(syncId, playerInventory, virtualInventory, enderChestSlotIndex);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);

        if (!player.getWorld().isClient) {
            var enderChestInv = player.getEnderChestInventory();
            ItemStack shulkerStack = enderChestInv.getStack(enderChestSlotIndex);

            List<ItemStack> newContents = new ArrayList<>();
            for (int i = 0; i < this.getInventory().size(); i++) {
                ItemStack stack = this.getInventory().getStack(i);
                if (!stack.isEmpty()) {
                    newContents.add(stack.copy());
                }
            }

            shulkerStack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(newContents));
            enderChestInv.setStack(enderChestSlotIndex, shulkerStack);

            player.getWorld().playSound(
                    null,
                    player.getBlockPos(),
                    SoundEvents.BLOCK_SHULKER_BOX_CLOSE,
                    SoundCategory.BLOCKS,
                    0.5f,
                    1.0f
            );
        }
    }
}