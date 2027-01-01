package com.example.playerhider;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

public class PlayerHiderScreen extends Screen {
	private ButtonWidget toggleButton;

	public PlayerHiderScreen() {
		super(Text.literal("Player Hider"));
	}

	@Override
	protected void init() {
		int x = width / 2 - 100;
		toggleButton = addDrawableChild(ButtonWidget.builder(buttonLabel(), button -> toggle())
				.dimensions(x, height / 2 - 10, 200, 20)
				.build());
		addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, button -> close())
				.dimensions(x, height / 2 + 16, 200, 20)
				.build());
	}

	private void toggle() {
		PlayerHider.toggle(client);
		toggleButton.setMessage(buttonLabel());
	}

	private static Text buttonLabel() {
		return Text.literal(PlayerHider.isEnabled() ? "Wyłącz ukrywanie" : "Włącz ukrywanie");
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		int center = width / 2;
		context.drawCenteredTextWithShadow(textRenderer, title, center, height / 2 - 60, 0xFFFFFF);
		context.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Ukrywanie graczy: ").append(PlayerHider.statusText()),
				center, height / 2 - 36, 0xFFFFFF);
		context.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Skróty: ")
						.append(PlayerHiderClient.toggleKey.getBoundKeyLocalizedText())
						.append(" – przełącznik, ")
						.append(PlayerHiderClient.menuKey.getBoundKeyLocalizedText())
						.append(" – menu"),
				center, height / 2 + 50, 0xAAAAAA);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (PlayerHiderClient.toggleKey.matchesKey(keyCode, scanCode)) {
			toggle();
			return true;
		}
		if (PlayerHiderClient.menuKey.matchesKey(keyCode, scanCode)) {
			close();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
