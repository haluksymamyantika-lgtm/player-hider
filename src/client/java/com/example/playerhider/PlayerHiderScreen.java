package com.example.playerhider;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class PlayerHiderScreen extends Screen {
	private static final int W = 270;
	private static final int H = 200;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GRAY = 0xFF94A3B8;
	private static final int GREEN = 0xFF34D399;
	private static final int RED = 0xFFFB7185;

	private final float[][] stars = new float[60][3];
	private final long opened = Util.getMeasuringTimeMs();
	private long lastFrame = opened;
	private float step;
	private float knob = PlayerHider.isEnabled() ? 1 : 0;
	private int left;
	private int top;
	private KeyBinding waiting;

	public PlayerHiderScreen() {
		super(Text.literal("✦ PLAYER HIDER ✦"));
		for (float[] s : stars) {
			s[0] = (float) Math.random();
			s[1] = (float) Math.random();
			s[2] = 0.3f + (float) Math.random();
		}
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		addDrawableChild(new Glow(left + 12, top + 36, W - 24, 42, null,
				() -> PlayerHider.toggle(client)));
		addKeyButton(PlayerHiderClient.toggleKey, top + 97);
		addKeyButton(PlayerHiderClient.menuKey, top + 123);
		addDrawableChild(new Glow(left + 12, top + H - 30, 118, 20, () -> Text.literal("↺ Domyślne"), () -> {
			bind(PlayerHiderClient.toggleKey, PlayerHiderClient.toggleKey.getDefaultKey());
			bind(PlayerHiderClient.menuKey, PlayerHiderClient.menuKey.getDefaultKey());
		}));
		addDrawableChild(new Glow(left + W - 130, top + H - 30, 118, 20,
				() -> Text.literal("✔ Gotowe"), this::close));
	}

	private void addKeyButton(KeyBinding key, int y) {
		addDrawableChild(new Glow(left + W - 112, y, 100, 20, () -> keyLabel(key), () -> waiting = key));
	}

	private Text keyLabel(KeyBinding key) {
		if (waiting == key) {
			boolean blink = Util.getMeasuringTimeMs() / 400 % 2 == 0;
			return Text.literal(blink ? "▶ naciśnij ◀" : "▷ naciśnij ◁");
		}
		return key.isUnbound() ? Text.literal("— brak —") : key.getBoundKeyLocalizedText();
	}

	private void bind(KeyBinding key, InputUtil.Key input) {
		key.setBoundKey(input);
		KeyBinding.updateKeysByCode();
		client.options.write();
		waiting = null;
	}

	private static int rainbow(float offset) {
		float hue = (Util.getMeasuringTimeMs() % 6000) / 6000f + offset;
		// tylko odcienie od turkusu do fioletu i różu
		float wave = Math.abs((hue % 1f) * 2 - 1);
		return 0xFF000000 | MathHelper.hsvToRgb(0.5f + wave * 0.4f, 0.65f, 1f);
	}

	private static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
		c.fill(x + 3, y, x + w - 3, y + 1, color);
		c.fill(x + 1, y + 1, x + w - 1, y + 3, color);
		c.fill(x, y + 3, x + w, y + h - 3, color);
		c.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
		c.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		super.renderBackground(c, mouseX, mouseY, delta);
		float time = (Util.getMeasuringTimeMs() - opened) / 1000f;
		for (float[] s : stars) {
			int x = (int) (s[0] * width);
			int y = (int) (((s[1] - time * s[2] * 0.03f) % 1f + 1f) % 1f * height);
			float dx = x - mouseX;
			float dy = y - mouseY;
			float dist = (float) Math.sqrt(dx * dx + dy * dy);
			if (dist < 50 && dist > 0) { // gwiazdki uciekają od kursora
				x += (int) (dx / dist * (50 - dist) * 0.5f);
				y += (int) (dy / dist * (50 - dist) * 0.5f);
			}
			int size = s[2] > 1 ? 2 : 1;
			c.fill(x, y, x + size, y + size, 0x99C4B5FD);
		}
	}

	private void panel(DrawContext c) {
		for (int i = 6; i > 0; i--) { // poświata
			rounded(c, left - i, top - i, W + i * 2, H + i * 2, (rainbow(0) & 0xFFFFFF) | 0x12000000);
		}
		rounded(c, left - 1, top - 1, W + 2, H + 2, rainbow(0));
		rounded(c, left, top, W, H, 0xFF0F1224);
		c.fillGradient(left + 3, top + 3, left + W - 3, top + 30, 0xFF2E2A72, 0xFF0F1224);
		for (int x = 0; x < W - 24; x += 2) { // tęczowa linia
			c.fill(left + 12 + x, top + 29, left + 14 + x, top + 30, rainbow(x / 500f));
		}
		rounded(c, left + 12, top + 94, W - 24, 52, 0xFF181C33);
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		long now = Util.getMeasuringTimeMs();
		step = Math.min(1f, (now - lastFrame) / 160f);
		lastFrame = now;
		knob += ((PlayerHider.isEnabled() ? 1 : 0) - knob) * step;

		// tło i widżety rysuje super.render, panel dokładamy w renderBackground
		float open = Math.min(1f, (now - opened) / 300f);
		int slide = (int) ((1 - open) * (1 - open) * (1 - open) * 40);

		renderBackground(c, mouseX, mouseY, delta);
		c.getMatrices().push();
		c.getMatrices().translate(0f, (float) slide, 0f);
		panel(c);
		for (var child : children()) {
			if (child instanceof Glow glow) {
				glow.render(c, mouseX, mouseY - slide, delta);
			}
		}

		c.getMatrices().push();
		c.getMatrices().translate(left + W / 2f, top + 11f, 0f);
		c.getMatrices().scale(1.3f, 1.3f, 1f);
		c.drawCenteredTextWithShadow(textRenderer, title, 0, 0, rainbow(0.15f));
		c.getMatrices().pop();

		c.drawTextWithShadow(textRenderer, Text.literal("KLAWISZE"), left + 14, top + 83, GRAY);
		row(c, "Ukrywanie", PlayerHiderClient.toggleKey, top + 103);
		row(c, "Menu moda", PlayerHiderClient.menuKey, top + 129);

		boolean noMenu = PlayerHiderClient.menuKey.isUnbound();
		String hint = waiting != null ? "Esc – odbinduj  •  lewy klik – anuluj"
				: noMenu ? "Bez klawisza menu nie otworzysz go!"
				: "Kliknij kafelek lub klawisz";
		c.drawCenteredTextWithShadow(textRenderer, Text.literal(hint), left + W / 2, top + 155,
				noMenu && waiting == null ? RED : GRAY);
		c.getMatrices().pop();
	}

	private void row(DrawContext c, String label, KeyBinding key, int y) {
		boolean conflict = false;
		for (KeyBinding other : client.options.allKeys) {
			conflict |= other != key && !key.isUnbound() && key.equals(other);
		}
		c.drawTextWithShadow(textRenderer, Text.literal(conflict ? label + " ⚠ konflikt" : label),
				left + 20, y, conflict ? RED : WHITE);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (waiting != null) {
			boolean unbind = keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE;
			bind(waiting, unbind ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(keyCode, scanCode));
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
			if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
				waiting = null;
			} else {
				bind(waiting, InputUtil.Type.MOUSE.createFromCode(button));
			}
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

	/** Przycisk ze świeceniem; bez etykiety jest kafelkiem z przełącznikiem. */
	private class Glow extends PressableWidget {
		private final Label label;
		private final Runnable action;
		private float hover;

		Glow(int x, int y, int w, int h, Label label, Runnable action) {
			super(x, y, w, h, label == null ? Text.literal("Ukrywanie graczy") : label.get());
			this.label = label;
			this.action = action;
		}

		@Override
		public void onPress() {
			action.run();
		}

		@Override
		protected void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
			hover += ((isHovered() ? 1 : 0) - hover) * step;
			int x = getX();
			int y = getY();
			int grow = Math.round(hover * 2);
			int alpha = (int) (hover * 255) << 24;
			rounded(c, x - grow - 1, y - 1, width + grow * 2 + 2, height + 2,
					alpha | (rainbow(0.1f) & 0xFFFFFF));
			rounded(c, x - grow, y, width + grow * 2, height, isHovered() ? 0xFF2D3258 : 0xFF222744);

			if (label != null) {
				c.drawCenteredTextWithShadow(textRenderer, label.get(), x + width / 2,
						y + (height - 8) / 2, WHITE);
				return;
			}
			boolean on = PlayerHider.isEnabled();
			c.drawTextWithShadow(textRenderer, Text.literal("Ukrywanie graczy"), x + 10, y + 10, WHITE);
			c.drawTextWithShadow(textRenderer, Text.literal(on ? "● WŁĄCZONE" : "● WYŁĄCZONE"),
					x + 10, y + 25, on ? GREEN : RED);
			int sx = x + width - 60;
			rounded(c, sx, y + 11, 48, 20, on ? 0xFF10B981 : 0xFF475569);
			rounded(c, sx + 2 + Math.round(knob * 28), y + 13, 16, 16, WHITE);
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			appendDefaultNarrations(builder);
		}
	}
}
