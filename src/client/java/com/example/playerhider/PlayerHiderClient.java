package com.example.playerhider;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class PlayerHiderClient implements ClientModInitializer {
	public static KeyBinding toggleKey;
	public static KeyBinding menuKey;

	@Override
	public void onInitializeClient() {
		toggleKey = register("key.playerhider.toggle", GLFW.GLFW_KEY_Y);
		menuKey = register("key.playerhider.menu", GLFW.GLFW_KEY_U);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.wasPressed()) {
				PlayerHider.toggle(client);
			}
			while (menuKey.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new PlayerHiderScreen());
				}
			}
		});

		// FAIL po stronie klienta anuluje atak i nie wysyła pakietu do serwera
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
				world.isClient() && PlayerHider.isHidden(entity) ? ActionResult.FAIL : ActionResult.PASS);
	}

	private static KeyBinding register(String translationKey, int key) {
		return KeyBindingHelper.registerKeyBinding(
				new KeyBinding(translationKey, InputUtil.Type.KEYSYM, key, "category.playerhider"));
	}
}
