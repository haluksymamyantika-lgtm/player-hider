package com.example.playerhider;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class PlayerHiderScreen extends Screen {
	private static final int W = 260;
	private static final int H = 190;
	private static final int ACCENT = 0xFF7C6CFF;
	private static final int GREEN = 0xFF34D399;
	private static final int RED = 0xFFF87171;
	private static final int GRAY = 0xFF9CA3AF;

	private int left;
	private int top;
	private KeyBinding waiting; // klawisz czekający na nowe przypisanie
	private float knob = PlayerHider.isEnabled() ? 1 : 0;
	private long lastFrame = Util.getMeasuringTimeMs();

	public PlayerHiderScreen() {
		super(Text.literal("PLAYER HIDER"));
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;

		addDrawableChild(new Flat(left + W - 70, top + 39, 52, 20, () -> Text.empty(),
				() -> PlayerHider.toggle(client), true));
		addKeyButton(PlayerHiderClient.toggleKey, top + 90);
		addKeyButton(PlayerHiderClient.menuKey, top + 116);
		addDrawableChild(new Flat(left + 16, top + H - 34, 110, 22,
				() -> Text.literal("Domyślne klawisze"), () -> {
			bind(PlayerHiderClient.toggleKey, PlayerHiderClient.toggleKey.getDefaultKey());
			bind(PlayerHiderClient.menuKey, PlayerHiderClient.menuKey.getDefaultKey());
		}, false));
		addDrawableChild(new Flat(left + W - 126, top + H - 34, 110, 22,
				() -> Text.literal("Gotowe"), this::close, false));
	}

	private void addKeyButton(KeyBinding key, int y) {
		addDrawableChild(new Flat(left + W - 108, y, 90, 20, () -> keyLabel(key), () -> waiting = key, false));
	}

	private Text keyLabel(KeyBinding key) {
		if (waiting == key) {
			return Text.literal("> naciśnij <");
		}
		return key.isUnbound() ? Text.literal("brak") : key.getBoundKeyLocalizedText();
	}

	private void bind(KeyBinding key, InputUtil.Key input) {
		key.setBoundKey(input);
		KeyBinding.updateKeysByCode();
		client.options.write();
		waiting = null;
	}

	private boolean hasConflict(KeyBinding key) {
		if (key.isUnbound()) {
			return false;
		}
		for (KeyBinding other : client.options.allKeys) {
			if (other != key && key.equals(other)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		super.renderBackground(context, mouseX, mouseY, delta);
		context.fill(left + 4, top + 4, left + W + 4, top + H + 4, 0x66000000); // cień
		context.fill(left, top, left + W, top + H, 0xF0111827);
		context.fillGradient(left, top, left + W, top + 28, 0xFF4338CA, 0xFF312E81);
		context.drawBorder(left, top, W, H, ACCENT);
		card(context, top + 34, 30);
		card(context, top + 86, 28);
		card(context, top + 112, 28);
	}

	private void card(DrawContext context, int y, int h) {
		context.fill(left + 10, y, left + W - 10, y + h, 0xFF1F2937);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		long now = Util.getMeasuringTimeMs();
		float step = (now - lastFrame) / 150f;
		lastFrame = now;
		knob = PlayerHider.isEnabled() ? Math.min(1, knob + step) : Math.max(0, knob - step);

		super.render(context, mouseX, mouseY, delta);

		context.drawCenteredTextWithShadow(textRenderer, title, left + W / 2, top + 10, 0xFFFFFFFF);
		boolean on = PlayerHider.isEnabled();
		context.drawTextWithShadow(textRenderer, Text.literal("Ukrywanie graczy"), left + 18, top + 39, 0xFFFFFFFF);
		context.drawTextWithShadow(textRenderer, Text.literal(on ? "● WŁĄCZONE" : "● WYŁĄCZONE"),
				left + 18, top + 51, on ? GREEN : RED);
		context.drawTextWithShadow(textRenderer, Text.literal("KLAWISZE"), left + 14, top + 73, GRAY);
		row(context, "Przełącznik", PlayerHiderClient.toggleKey, top + 96);
		row(context, "Otwórz menu", PlayerHiderClient.menuKey, top + 122);
		context.drawCenteredTextWithShadow(textRenderer,
				Text.literal(waiting == null ? "Kliknij klawisz, aby go zmienić" : "Esc anuluje, Delete usuwa"),
				left + W / 2, top + 144, GRAY);
	}

	private void row(DrawContext context, String label, KeyBinding key, int y) {
		boolean conflict = hasConflict(key);
		context.drawTextWithShadow(textRenderer, Text.literal(conflict ? label + " (konflikt!)" : label),
				left + 18, y, conflict ? RED : 0xFFFFFFFF);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (waiting != null) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				waiting = null;
			} else if (keyCode == GLFW.GLFW_KEY_DELETE) {
				bind(waiting, InputUtil.UNKNOWN_KEY);
			} else {
				bind(waiting, InputUtil.fromKeyCode(keyCode, scanCode));
			}
			return true;
		}
		if (PlayerHiderClient.toggleKey.matchesKey(keyCode, scanCode)) {
			PlayerHider.toggle(client);
			return true;
		}
		if (PlayerHiderClient.menuKey.matchesKey(keyCode, scanCode)) {
			close();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (waiting != null) {
			bind(waiting, InputUtil.Type.MOUSE.createFromCode(button));
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private interface Label {
		Text get();
	}

	/** Płaski przycisk; z flagą isSwitch rysuje przełącznik. */
	private class Flat extends PressableWidget {
		private final Label label;
		private final Runnable action;
		private final boolean isSwitch;

		Flat(int x, int y, int w, int h, Label label, Runnable action, boolean isSwitch) {
			super(x, y, w, h, label.get());
			this.label = label;
			this.action = action;
			this.isSwitch = isSwitch;
		}

		@Override
		public void onPress() {
			action.run();
		}

		@Override
		protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
			int x = getX();
			int y = getY();
			if (isSwitch) {
				context.fill(x, y, x + width, y + height, PlayerHider.isEnabled() ? 0xFF059669 : 0xFF4B5563);
				int knobX = x + 2 + (int) (knob * (width - height));
				context.fill(knobX, y + 2, knobX + height - 4, y + height - 2, 0xFFFFFFFF);
			} else {
				context.fill(x, y, x + width, y + height, isSelected() ? 0xFF4F46E5 : 0xFF374151);
				context.drawCenteredTextWithShadow(textRenderer, label.get(),
						x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
			}
			if (isSelected()) {
				context.drawBorder(x, y, width, height, ACCENT);
			}
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			appendDefaultNarrations(builder);
		}
	}
}
