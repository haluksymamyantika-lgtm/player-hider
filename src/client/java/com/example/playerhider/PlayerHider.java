package com.example.playerhider;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class PlayerHider {
	private static volatile boolean enabled = false;

	private PlayerHider() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void toggle(MinecraftClient client) {
		enabled = !enabled;
		if (client.player != null) {
			client.player.sendMessage(Text.literal("Ukrywanie graczy: ").append(statusText()), true);
		}
	}

	public static Text statusText() {
		return enabled
				? Text.literal("WŁĄCZONE").formatted(Formatting.GREEN, Formatting.BOLD)
				: Text.literal("WYŁĄCZONE").formatted(Formatting.RED, Formatting.BOLD);
	}

	/** Czy encja to inny gracz, którego należy teraz ukryć. */
	public static boolean isHidden(Entity entity) {
		// isClient() chroni logikę wbudowanego serwera (singleplayer / LAN)
		return enabled
				&& entity instanceof PlayerEntity
				&& entity.getWorld().isClient()
				&& entity != MinecraftClient.getInstance().player;
	}
}
