package net.alek.enderchestplus.client;

import net.alek.enderchestplus.client.gui.ShulkerRadialScreen;
import net.alek.enderchestplus.networking.OpenEnderChestPayload;
import net.alek.enderchestplus.networking.ShulkerPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class EnderChestPlusClient implements ClientModInitializer {

	private static KeyBinding keyBinding;
	private static final String ENDERCHEST_TITLE_KEY = "container.enderchest";

	private static int holdTicks = 0;
	private static boolean radialOpened = false;
	private static final int HOLD_THRESHOLD = 6; // ~0.3s at 20 tps, tune to feel

	private static List<ShulkerPayloads.ShulkerEntry> currentShulkerList = new ArrayList<>();

	public static KeyBinding getKeyBinding() {
		return keyBinding;
	}

	public static List<ShulkerPayloads.ShulkerEntry> getCurrentShulkerList() {
		return currentShulkerList;
	}

	@Override
	public void onInitializeClient() {
		keyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.enderchestplus.enderchest",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_Z,
				"key.categories.enderchestplus"
		));

		ClientPlayNetworking.registerGlobalReceiver(ShulkerPayloads.ShulkerListPayload.ID, (payload, context) -> currentShulkerList = payload.entries());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) return;

			boolean pressed = keyBinding.isPressed();

			if (pressed) {
				holdTicks++;
				if (holdTicks == HOLD_THRESHOLD && client.currentScreen == null && !radialOpened) {
					radialOpened = true;
					ClientPlayNetworking.send(new ShulkerPayloads.RequestShulkerListPayload());
					client.setScreen(new ShulkerRadialScreen());
				}
			} else {
				if (holdTicks > 0 && holdTicks < HOLD_THRESHOLD && client.currentScreen == null) {
					// quick tap — normal open
					ClientPlayNetworking.send(new OpenEnderChestPayload());
				}
				holdTicks = 0;
				radialOpened = false;
			}
		});

		// Close the ender chest screen itself when Z is pressed again while it's open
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
						if (keyBinding.matchesKey(key, scancode)) {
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