package net.alek.enderchestplus.client;

import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.api.ClientModInitializer;

import net.alek.enderchestplus.client.screen.ShulkerRadialScreen;
import net.alek.enderchestplus.networking.OpenEnderChestPayload;
import net.alek.enderchestplus.networking.ShulkerPayloads;

import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.Objects;
import java.util.List;

public class EnderChestPlusClient implements ClientModInitializer {

	private static KeyBinding enderChestKeyBinding;
	private static KeyBinding shulkerRadialKeyBinding;

	private static int holdTicks = 0;
	private static boolean radialOpened = false;
	private static final int HOLD_THRESHOLD = 6;

	private static List<ShulkerPayloads.ShulkerEntry> currentShulkerList = new ArrayList<>();

	public static KeyBinding getEnderChestKeyBinding() {
		return enderChestKeyBinding;
	}

	public static KeyBinding getShulkerBoxRadialKeyBinding() {
		return shulkerRadialKeyBinding;
	}

	public static List<ShulkerPayloads.ShulkerEntry> getCurrentShulkerList() {
		return currentShulkerList;
	}

	@Override
	public void onInitializeClient() {
		enderChestKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.enderchestplus.enderchest",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_Z,
				"key.categories.enderchestplus"
		));

		shulkerRadialKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.enderchestplus.shulkerboxradial",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_Y,
				"key.categories.enderchestplus"
		));

		ClientPlayNetworking.registerGlobalReceiver(ShulkerPayloads.ShulkerListPayload.ID,
				(payload, context) -> currentShulkerList = payload.entries());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) return;

			// Z — simple tap to open/close the ender chest, no hold behavior needed
			if (enderChestKeyBinding.wasPressed() && client.currentScreen == null) {
				ClientPlayNetworking.send(new OpenEnderChestPayload());
			}

			// Y — hold to open the shulker radial menu
			boolean radialPressed = shulkerRadialKeyBinding.isPressed();

			if (radialPressed) {
				holdTicks++;
				if (holdTicks == HOLD_THRESHOLD && client.currentScreen == null && !radialOpened) {
					radialOpened = true;
					ClientPlayNetworking.send(new ShulkerPayloads.RequestShulkerListPayload());
					client.setScreen(new ShulkerRadialScreen());
				}
			} else {
				holdTicks = 0;
				radialOpened = false;
			}
		});

		// Close the ender chest / shulker box screens when Z is pressed again while one is open
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {

			if (screen instanceof GenericContainerScreen genericScreen) {

				var handler = genericScreen.getScreenHandler();

				boolean isEnderChest = handler.getRows() == 3
						&& handler.getInventory().size() == 27
						&& handler.getInventory() == Objects.requireNonNull(client.player).getEnderChestInventory();

				boolean isShulkerBox = handler.getInventory().size() == 27
						&& handler.getInventory() != Objects.requireNonNull(client.player).getEnderChestInventory();

				if (isEnderChest || isShulkerBox) {
					ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> {
						if (enderChestKeyBinding.matchesKey(key, scancode)) {
							client.player.closeHandledScreen();
							return false;
						}
						return true;
					});
				}
			}
		});
	}
}