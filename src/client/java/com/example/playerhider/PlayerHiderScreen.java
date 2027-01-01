package com.example.playerhider;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PlayerHiderScreen extends Screen {
	private static final int W = 290;
	private static final int H = 228;
	private static final int BG = 0, CARD = 1, HOVER = 2, TXT = 3, MUTED = 4, A1 = 5, A2 = 6;
	private static final int ON = 0xFF10B981, OFF = 0xFF64748B, WARN = 0xFFF43F5E;

	private enum Theme {
		NOC("Noc", 0xFF0F1224, 0xFF1B2038, 0xFF2D3459, 0xFFFFFFFF, 0xFF94A3B8, 0xFF8B5CF6, 0xFF22D3EE),
		BIALY("Biały", 0xFFFFFFFF, 0xFFF1F5F9, 0xFFE2E8F0, 0xFF0F172A, 0xFF64748B, 0xFF000000, 0xFFFFFFFF),
		ROZ("Róż", 0xFF1F0F1D, 0xFF35172F, 0xFF522246, 0xFFFFF1F8, 0xFFD8A7C4, 0xFFEC4899, 0xFFFB923C),
		LAS("Las", 0xFF0B1A14, 0xFF132B21, 0xFF1F4433, 0xFFF0FDF4, 0xFF9CC5AD, 0xFF22C55E, 0xFFA3E635),
		OGIEN("Ogień", 0xFF1A0C08, 0xFF2E150D, 0xFF4A2214, 0xFFFFF7ED, 0xFFD6A68F, 0xFFEF4444, 0xFFFACC15);

		final String label;
		final int[] colors;

		Theme(String label, int... colors) {
			this.label = label;
			this.colors = colors;
		}
	}

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("playerhider_theme.txt");
	private static Theme theme = load();

	// Obiekty tworzone raz, a nie w każdej klatce
	private final ItemStack eye = new ItemStack(Items.ENDER_EYE);
	private final ItemStack head = new ItemStack(Items.PLAYER_HEAD);
	private final float[][] stars = new float[36][3];
	private final int[] col = theme.colors.clone();
	private int[] from = theme.colors.clone();
	private long switched;
	private final long opened = Util.getMeasuringTimeMs();
	private long now = opened;
	private float step;
	private float knob = PlayerHider.isEnabled() ? 1 : 0;
	private int left;
	private int top;
	private int players;
	private boolean toggleConflict;
	private boolean menuConflict;
	private String hint = "";
	private KeyBinding waiting;
	private final List<Splash> splashes = new ArrayList<>();

	private record Splash(int x, int y, long start) {
	}

	public PlayerHiderScreen() {
		super(Text.literal("PLAYER HIDER"));
		for (float[] s : stars) {
			s[0] = (float) Math.random();
			s[1] = (float) Math.random();
			s[2] = 0.3f + (float) Math.random();
		}
	}

	private static Theme load() {
		try {
			return Theme.valueOf(Files.readString(FILE).trim());
		} catch (IOException | IllegalArgumentException e) {
			return Theme.NOC;
		}
	}

	private void select(Theme next) {
		from = col.clone();
		switched = Util.getMeasuringTimeMs();
		theme = next;
		try {
			Files.writeString(FILE, next.name());
		} catch (IOException e) {
			// motyw działa, ale nie zapisze się po restarcie
		}
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		checkConflicts();
		countPlayers();

		addDrawableChild(new Glow(left + 12, top + 40, W - 24, 44, "Ukrywanie graczy",
				"Włącz lub wyłącz ukrywanie", () -> PlayerHider.toggle(client), (c, x, y, w, h) -> {
			boolean on = PlayerHider.isEnabled();
			if (on) { // pulsująca zielona ramka
				int alpha = 90 + (int) (Math.sin(now / 300.0) * 60);
				c.drawBorder(x, y, w, h, alpha << 24 | ON & 0xFFFFFF);
			}
			rounded(c, x + 8, y + 10, 24, 24, col[BG]);
			c.drawItem(on ? eye : head, x + 12, y + 14);
			text(c, "Ukrywanie graczy", x + 40, y + 11, col[TXT]);
			text(c, !on ? "● WYŁĄCZONE" : "● WŁĄCZONE  •  ukryci: " + players, x + 40, y + 26, on ? ON : WARN);
			pill(c, x + w - 60, y + 12, 48, 20, mix(OFF, ON, knob));
			pill(c, x + w - 58 + Math.round(knob * 28), y + 14, 16, 16, 0xFFFFFFFF);
		}));

		addKeyButton(PlayerHiderClient.toggleKey, top + 105);
		addKeyButton(PlayerHiderClient.menuKey, top + 129);

		int i = 0;
		for (Theme t : Theme.values()) {
			addDrawableChild(new Glow(left + 12 + i++ * 54, top + 169, 50, 24, t.label,
					"Motyw: " + t.label, () -> select(t), (c, x, y, w, h) -> {
				rounded(c, x + 2, y + 2, w - 4, h - 4, t.colors[BG]);
				center(c, t.label, x + w / 2, y + 6, t.colors[TXT]);
				c.fillGradient(x + 7, y + h - 7, x + w - 7, y + h - 4, t.colors[A1], t.colors[A2]);
				if (theme == t) {
					c.drawBorder(x, y, w, h, col[A1]);
				}
			}));
		}

		addButton(left + 12, "↺ Domyślne", "Przywróć klawisze Y i U oraz motyw Noc", () -> {
			bind(PlayerHiderClient.toggleKey, PlayerHiderClient.toggleKey.getDefaultKey());
			bind(PlayerHiderClient.menuKey, PlayerHiderClient.menuKey.getDefaultKey());
			select(Theme.NOC);
		});
		addButton(left + W - 138, "✔ Gotowe", "Zamknij menu", this::close);
	}

	private void addButton(int x, String label, String help, Runnable action) {
		addDrawableChild(new Glow(x, top + H - 25, 126, 19, label, help, action,
				(c, bx, by, w, h) -> center(c, label, bx + w / 2, by + 6, col[TXT])));
	}

	private void addKeyButton(KeyBinding key, int y) {
		addDrawableChild(new Glow(left + W - 120, y, 102, 20, "Zmień klawisz", "Kliknij, aby zmienić klawisz",
				() -> waiting = key, (c, x, by, w, h) -> {
			String label = waiting == key
					? (now / 400 % 2 == 0 ? "▶ naciśnij ◀" : "▷ naciśnij ◁")
					: key.isUnbound() ? "— brak —" : key.getBoundKeyLocalizedText().getString();
			center(c, label, x + w / 2, by + 6, waiting == key ? col[A1] : col[TXT]);
		}));
	}

	private void bind(KeyBinding key, InputUtil.Key input) {
		key.setBoundKey(input);
		KeyBinding.updateKeysByCode();
		client.options.write();
		waiting = null;
		checkConflicts();
	}

	// Liczone tylko po zmianie klawisza, a nie w każdej klatce
	private void checkConflicts() {
		toggleConflict = conflicts(PlayerHiderClient.toggleKey);
		menuConflict = conflicts(PlayerHiderClient.menuKey);
	}

	private boolean conflicts(KeyBinding key) {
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

	private void countPlayers() {
		players = client.world == null ? 0 : Math.max(0, client.world.getPlayers().size() - 1);
	}

	@Override
	public void tick() {
		countPlayers();
	}

	private void text(DrawContext c, String s, int x, int y, int color) {
		c.drawText(textRenderer, s, x, y, color, false);
	}

	private void center(DrawContext c, String s, int x, int y, int color) {
		text(c, s, x - textRenderer.getWidth(s) / 2, y, color);
	}

	private static int mix(int a, int b, float t) {
		int result = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int x = a >>> shift & 255;
			int y = b >>> shift & 255;
			result |= Math.round(x + (y - x) * t) << shift;
		}
		return result;
	}

	private int accent(float offset) {
		double phase = now / 700.0 + offset * Math.PI * 2;
		float wave = (float) Math.max(-1, Math.min(1, Math.sin(phase) * 1.8));
		return mix(col[A1], col[A2], (wave + 1) / 2);
	}

	private static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
		c.fill(x + 3, y, x + w - 3, y + 1, color);
		c.fill(x + 1, y + 1, x + w - 1, y + 3, color);
		c.fill(x, y + 3, x + w, y + h - 3, color);
		c.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
		c.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
	}

	/** Kształt pigułki / koła rysowany linia po linii. */
	private static void pill(DrawContext c, int x, int y, int w, int h, int color) {
		float r = h / 2f;
		for (int row = 0; row < h; row++) {
			float dy = row + 0.5f - r;
			int inset = Math.round(r - (float) Math.sqrt(r * r - dy * dy));
			c.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
		}
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		super.renderBackground(c, mouseX, mouseY, delta);
		float time = (now - opened) / 1000f;
		int first = col[A1] & 0xFFFFFF | 0xAA000000;
		int second = col[A2] & 0xFFFFFF | 0xAA000000;
		for (int i = 0; i < stars.length; i++) {
			float[] s = stars[i];
			int x = (int) (s[0] * width);
			int y = (int) (((s[1] - time * s[2] * 0.03f) % 1f + 1f) % 1f * height);
			float dx = x - mouseX;
			float dy = y - mouseY;
			float sq = dx * dx + dy * dy;
			if (sq < 2500 && sq > 0) { // pierwiastek tylko blisko kursora
				float dist = (float) Math.sqrt(sq);
				x += (int) (dx / dist * (50 - dist) * 0.5f);
				y += (int) (dy / dist * (50 - dist) * 0.5f);
			}
			int size = s[2] > 1 ? 2 : 1;
			c.fill(x, y, x + size, y + size, i % 2 == 0 ? first : second);
		}
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		long time = Util.getMeasuringTimeMs();
		step = Math.min(1f, (time - now) / 120f);
		now = time;
		knob += ((PlayerHider.isEnabled() ? 1 : 0) - knob) * step;
		float t = Math.min(1f, (now - switched) / 350f);
		for (int i = 0; i < col.length; i++) {
			col[i] = t < 1 ? mix(from[i], theme.colors[i], t) : theme.colors[i];
		}

		renderBackground(c, mouseX, mouseY, delta);
		float open = 1 - Math.min(1f, (now - opened) / 300f);
		int slide = (int) (open * open * open * 40);
		c.getMatrices().push();
		c.getMatrices().translate(0f, (float) slide, 0f);

		for (int i = 10; i > 1; i -= 2) { // neonowa poświata
			int alpha = (12 - i) * 7 << 24;
			rounded(c, left - i, top - i, W + i * 2, H + i * 2, accent(i / 40f) & 0xFFFFFF | alpha);
		}
		rounded(c, left - 2, top - 2, W + 4, H + 4, accent(0));
		rounded(c, left, top, W, H, col[BG]);
		c.fillGradient(left + 3, top + 3, left + W - 3, top + 33, col[A1] & 0xFFFFFF | 0x55000000, col[BG] & 0xFFFFFF);
		for (int x = 0; x < W - 24; x += 7) {
			c.fill(left + 12 + x, top + 32, left + 12 + Math.min(x + 7, W - 24), top + 34, accent(x / 500f));
		}
		rounded(c, left + 12, top + 101, W - 24, 52, col[CARD]);

		hint = "";
		for (var child : children()) {
			if (child instanceof Glow glow) {
				glow.render(c, mouseX, mouseY - slide, delta);
			}
		}

		c.getMatrices().push();
		c.getMatrices().translate(left + W / 2f, top + 11f, 0f);
		c.getMatrices().scale(1.5f, 1.5f, 1f);
		String name = "✦ PLAYER HIDER ✦";
		int neon = accent(0.25f);
		center(c, name, -1, 0, neon);
		center(c, name, 1, 0, neon);
		center(c, name, 0, -1, neon);
		center(c, name, 0, 1, neon);
		center(c, name, 0, 0, col[TXT]);
		c.getMatrices().pop();
center(c, "by Rezygnacja", left + W / 2, top + 23, col[MUTED]);
		text(c, "KLAWISZE", left + 14, top + 90, col[MUTED]);
		text(c, toggleConflict ? "Ukrywanie ⚠ konflikt" : "Ukrywanie", left + 22, top + 111,
				toggleConflict ? WARN : col[TXT]);
		text(c, menuConflict ? "Menu moda ⚠ konflikt" : "Menu moda", left + 22, top + 135,
				menuConflict ? WARN : col[TXT]);
		text(c, "MOTYW", left + 14, top + 158, col[MUTED]);
		if (waiting != null) {
			hint = "Esc – odbinduj  •  lewy klik – anuluj";
		} else if (hint.isEmpty() && PlayerHiderClient.menuKey.isUnbound()) {
			hint = "⚠ Menu nie ma klawisza!";
		}
		center(c, hint, left + W / 2, top + 193, col[MUTED]);
		c.getMatrices().pop();
		drawSplashes(c);
	}

	/** Kręgi na wodzie i krople w miejscu kliknięcia. */
	private void drawSplashes(DrawContext c) {
		splashes.removeIf(splash -> now - splash.start() > 700);
		c.getMatrices().push();
		c.getMatrices().translate(0f, 0f, 300f); // nad ikonami
		for (Splash splash : splashes) {
			float t = Math.max(0, now - splash.start()) / 700f;
			for (int ring = 0; ring < 3; ring++) {
				float rt = t * 1.4f - ring * 0.2f;
				if (rt <= 0 || rt >= 1) {
					continue;
				}
				int color = (int) ((1 - rt) * 230) << 24 | accent(ring * 0.2f) & 0xFFFFFF;
				for (int i = 0; i < 40; i++) {
					double angle = i * Math.PI / 20;
					dot(c, splash.x() + Math.cos(angle) * rt * 34, splash.y() + Math.sin(angle) * rt * 20, 1, color);
				}
			}
			int drop = (int) ((1 - t) * 255) << 24 | 0x7DD3FC;
			for (int i = 0; i < 12; i++) { // krople lecą w górę i spadają
				double angle = i * Math.PI / 6;
				double x = splash.x() + Math.cos(angle) * t * (18 + i % 3 * 7);
				double y = splash.y() - Math.abs(Math.sin(angle)) * t * 45 + t * t * 50;
				dot(c, x, y, 2, drop);
			}
		}
		c.getMatrices().pop();
	}

	private static void dot(DrawContext c, double x, double y, int size, int color) {
		c.fill((int) x, (int) y, (int) x + size, (int) y + size, color);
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
		splashes.add(new Splash((int) mouseX, (int) mouseY, Util.getMeasuringTimeMs()));
		client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_GENERIC_SPLASH, 1.5f, 0.35f));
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

	private interface Painter {
		void paint(DrawContext c, int x, int y, int w, int h);
	}

	private class Glow extends PressableWidget {
		private final String help;
		private final Runnable action;
		private final Painter painter;
		private float hover;
		private long pressed;

		Glow(int x, int y, int w, int h, String name, String help, Runnable action, Painter painter) {
			super(x, y, w, h, Text.literal(name));
			this.help = help;
			this.action = action;
			this.painter = painter;
		}

		@Override
		public void playDownSound(SoundManager soundManager) {
			// zamiast zwykłego kliknięcia gra plusk z mouseClicked
		}

		@Override
		public void onPress() {
			pressed = Util.getMeasuringTimeMs();
			action.run();
		}

		@Override
		protected void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
			hover += ((isHovered() ? 1 : 0) - hover) * step;
			if (isHovered()) {
				hint = help;
			}
			int x = getX();
			int y = getY() - Math.round(hover * 2);
			int neon = accent(getX() / 400f) & 0xFFFFFF;
			rounded(c, x - 3, y - 3, width + 6, height + 6, (int) (20 + hover * 50) << 24 | neon);
			rounded(c, x - 1, y - 1, width + 2, height + 2, (int) (110 + hover * 145) << 24 | neon);
			rounded(c, x, y, width, height, mix(col[CARD], col[HOVER], hover));
			painter.paint(c, x, y, width, height);
			float flash = 1 - Math.min(1f, (now - pressed) / 250f);
			if (flash > 0) {
				int grow = Math.round((1 - flash) * 5);
				c.drawBorder(x - grow, y - grow, width + grow * 2, height + grow * 2,
						(int) (flash * 255) << 24 | col[A1] & 0xFFFFFF);
			}
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			appendDefaultNarrations(builder);
		}
	}
}
