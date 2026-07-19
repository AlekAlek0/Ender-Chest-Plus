package net.alek.enderchestplus;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.fabricmc.api.ModInitializer;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import net.alek.enderchestplus.screen.VirtualShulkerScreenHandler;
import net.alek.enderchestplus.networking.OpenEnderChestPayload;
import net.alek.enderchestplus.networking.ShulkerPayloads;

import java.util.ArrayList;
import java.util.List;

public class EnderChestPlus implements ModInitializer {

	@Override
	public void onInitialize() {

		// Register both directions so client and server agree on packet shapes
		PayloadTypeRegistry.playC2S().register(OpenEnderChestPayload.ID, OpenEnderChestPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShulkerPayloads.RequestShulkerListPayload.ID, ShulkerPayloads.RequestShulkerListPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ShulkerPayloads.ShulkerListPayload.ID, ShulkerPayloads.ShulkerListPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShulkerPayloads.OpenShulkerPayload.ID, ShulkerPayloads.OpenShulkerPayload.CODEC);

		// Open the ender chest itself
		ServerPlayNetworking.registerGlobalReceiver(OpenEnderChestPayload.ID, (payload, context) -> {
			var player = context.player();

			player.getWorld().playSound(
					null,
					player.getBlockPos(),
					SoundEvents.BLOCK_ENDER_CHEST_OPEN,
					SoundCategory.BLOCKS,
					0.5f,
					1.0f
			);

			player.openHandledScreen(new NamedScreenHandlerFactory() {
				@Override
				public Text getDisplayName() {
					return Text.translatable("container.enderchest");
				}

				@Override
				public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity p) {
					return new net.alek.enderchestplus.screen.SoundedEnderChestScreenHandler(
							syncId, inv, p.getEnderChestInventory()
					);
				}
			});
		});

		// Reply with the list of shulker boxes currently sitting in the ender chest
		ServerPlayNetworking.registerGlobalReceiver(ShulkerPayloads.RequestShulkerListPayload.ID, (payload, context) -> {
			var player = context.player();
			var enderChestInv = player.getEnderChestInventory();

			List<ShulkerPayloads.ShulkerEntry> entries = new ArrayList<>();
			for (int i = 0; i < enderChestInv.size(); i++) {
				ItemStack stack = enderChestInv.getStack(i);
				if (!stack.isEmpty()
						&& stack.getItem() instanceof BlockItem blockItem
						&& blockItem.getBlock() instanceof ShulkerBoxBlock) {
					entries.add(new ShulkerPayloads.ShulkerEntry(i, stack.copy()));
				}
			}

			ServerPlayNetworking.send(player, new ShulkerPayloads.ShulkerListPayload(entries));
		});

		// Open the selected shulker box's contents as a virtual container
		ServerPlayNetworking.registerGlobalReceiver(ShulkerPayloads.OpenShulkerPayload.ID, (payload, context) -> {
			var player = context.player();
			var enderChestInv = player.getEnderChestInventory();
			int slot = payload.slotIndex();

			if (slot < 0 || slot >= enderChestInv.size()) return;

			ItemStack stack = enderChestInv.getStack(slot);
			if (stack.isEmpty()
					|| !(stack.getItem() instanceof BlockItem blockItem)
					|| !(blockItem.getBlock() instanceof ShulkerBoxBlock)) {
				return;
			}

			player.getWorld().playSound(
					null,
					player.getBlockPos(),
					SoundEvents.BLOCK_SHULKER_BOX_OPEN,
					SoundCategory.BLOCKS,
					0.5f,
					1.0f
			);

			player.openHandledScreen(new NamedScreenHandlerFactory() {
				@Override
				public Text getDisplayName() {
					return stack.getName();
				}

				@Override
				public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity p) {
					return VirtualShulkerScreenHandler.create(syncId, inv, stack, slot);
				}
			});
		});
	}
}