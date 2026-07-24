package net.alek.enderchestplus;

import net.alek.enderchestplus.networking.OpenEnderChestPayload;
import net.alek.enderchestplus.networking.ShulkerPayloads;
import net.alek.enderchestplus.networking.SortEnderChestPayload;
import net.alek.enderchestplus.screen.ModScreenHandlers;
import net.alek.enderchestplus.screen.SoundedEnderChestScreenHandler;
import net.alek.enderchestplus.screen.VirtualShulkerScreenHandler;
import net.alek.enderchestplus.util.InventorySorter;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;

import java.util.ArrayList;
import java.util.List;

public class EnderChestPlus implements ModInitializer {

	@Override
	public void onInitialize() {

		// Register mod screens
		ModScreenHandlers.register();

		// Register client to server mod network payloads
		PayloadTypeRegistry.playC2S().register(OpenEnderChestPayload.ID, OpenEnderChestPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShulkerPayloads.RequestShulkerListPayload.ID, ShulkerPayloads.RequestShulkerListPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShulkerPayloads.OpenShulkerPayload.ID, ShulkerPayloads.OpenShulkerPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SortEnderChestPayload.ID, SortEnderChestPayload.CODEC);

		// Register server to client mod network payloads
		PayloadTypeRegistry.playS2C().register(ShulkerPayloads.ShulkerListPayload.ID, ShulkerPayloads.ShulkerListPayload.CODEC);

		// Open the ender chest itself on request of the keybinding
		ServerPlayNetworking.registerGlobalReceiver(OpenEnderChestPayload.ID, (payload, context) ->
				openCustomEnderChest(context.player())
		);

		// Open the ender chest itself on request of right-clicking an ender chest block
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (world.isClient) return ActionResult.PASS;

			// If block is not an ender chest do nothing
			if (!world.getBlockState(hitResult.getBlockPos()).isOf(Blocks.ENDER_CHEST)) return ActionResult.PASS;

			// Open the ender chest and return success action result
			openCustomEnderChest((ServerPlayerEntity) player);
			return ActionResult.SUCCESS;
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

		// Sort the ender chest's contents on request
		ServerPlayNetworking.registerGlobalReceiver(SortEnderChestPayload.ID, (payload, context) -> {
			var player = context.player();
			InventorySorter.sort(player.getEnderChestInventory());
		});
	}

	private static void openCustomEnderChest(ServerPlayerEntity player) {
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
				return new SoundedEnderChestScreenHandler(syncId, inv, p.getEnderChestInventory());
			}
		});
	}
}