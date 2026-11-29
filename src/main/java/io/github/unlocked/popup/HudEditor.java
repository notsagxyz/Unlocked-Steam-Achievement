package io.github.unlocked.popup;

import io.github.unlocked.compat.TextureBridge;
import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.steam.EditorChrome;
import io.github.unlocked.steam.SteamToastPainter;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The HUD editor, shared by every Minecraft version. Drag anywhere to move the toasts (they snap
 * to the edges and the centre), drag the round handle or use the wheel to resize, and use the
 * Steam-style toolbar for the background art and slide-in side. The per-version HudEditorScreen
 * only forwards mouse events and drawing here.
 */
public final class HudEditor {
	private static final int W = SteamToastPainter.W;
	private static final int H = SteamToastPainter.H;
	/** Snap distance in CSS pixels of the toast. */
	private static final float SNAP = 10F;
	private static final int ACCENT = 0xFF1A9FFF;
	private static final String TITLE = "Steam Achievements";

	/** True while the editor is open: live toasts are hidden so only the preview shows. */
	static volatile boolean open;

	private final List<Popup> preview = List.of(
		new Popup(Component.translatable("advancements.story.mine_diamond.title"),
			Component.translatable("advancements.story.mine_diamond.description"),
			() -> new ItemStack(Items.DIAMOND), false),
		new Popup(Component.translatable("advancements.adventure.adventuring_time.title"),
			Component.translatable("advancements.adventure.adventuring_time.description"),
			() -> new ItemStack(Items.DIAMOND_BOOTS), true));

	private final ChromeTexture header = new ChromeTexture("editor/header");
	private final ChromeTexture toolbar = new ChromeTexture("editor/toolbar");
	private final ChromeTexture handleTex = new ChromeTexture("editor/handle");
	private final ChromeTexture sizeLabel = new ChromeTexture("editor/size");

	private Runnable close = () -> { };
	private long animationStart = System.currentTimeMillis();
	private boolean dragging;
	private boolean resizing;
	private float grabX;
	private float grabY;
	private float startScale;
	private double startDistance;
	private int hoverButton = -1;
	/** Toolbar buttons in GUI units: x0, y0, x1, y1. */
	private float[][] buttonRects = new float[0][];

	/** {@code add} is unused: the editor draws its own Steam-style buttons. */
	public void init(int width, int height, UnaryOperator<Button> add, Runnable close) {
		open = true;
		this.close = close;
	}

	// ------------------------------------------------------------------ drawing

	public void render(Canvas canvas, int mouseX, int mouseY, int width, int height) {
		UnlockedConfig cfg = UnlockedConfig.get();

		// Replay the entrance of the newest toast every 2.4 s so the slide direction is visible.
		long t = (System.currentTimeMillis() - animationStart) % 2400L;
		PopupRenderer.renderPreview(canvas, preview, Math.min(1F, t / (float) Popup.ENTER_MS));
		canvas.raise();

		float[] r = blockRect();
		boolean overHandle = overHandle(mouseX, mouseY, r);
		boolean active = dragging || resizing;
		boolean hoverBlock = inside(mouseX, mouseY, r);

		// Snap guides across the whole screen.
		if (dragging) {
			int guide = 0x991A9FFF;
			if (cfg.anchorX == 0F) canvas.fill(Math.round(r[0]), 0, Math.round(r[0]) + 1, height, guide);
			if (cfg.anchorX == 1F) canvas.fill(Math.round(r[2]) - 1, 0, Math.round(r[2]), height, guide);
			if (cfg.anchorX == 0.5F) canvas.fill(width / 2, 0, width / 2 + 1, height, guide);
			if (cfg.anchorY == 0F) canvas.fill(0, Math.round(r[1]), width, Math.round(r[1]) + 1, guide);
			if (cfg.anchorY == 1F) canvas.fill(0, Math.round(r[3]) - 1, width, Math.round(r[3]), guide);
			if (cfg.anchorY == 0.5F) canvas.fill(0, height / 2, width, height / 2 + 1, guide);
		}

		// Outline: soft white at rest, Steam blue when hovered or held.
		int x0 = Math.round(r[0]), y0 = Math.round(r[1]), x1 = Math.round(r[2]), y1 = Math.round(r[3]);
		if (active) canvas.fill(x0, y0, x1, y1, 0x221A9FFF);
		int line = active || hoverBlock || overHandle ? ACCENT : 0x66FFFFFF;
		int thick = active ? 2 : 1;
		canvas.fill(x0 - thick, y0 - thick, x1 + thick, y0, line);
		canvas.fill(x0 - thick, y1, x1 + thick, y1 + thick, line);
		canvas.fill(x0 - thick, y0, x0, y1, line);
		canvas.fill(x1, y0, x1 + thick, y1, line);

		float ui = uiScale();
		float[] h = handle(r);
		boolean handleHot = resizing || overHandle;
		handleTex.update(() -> EditorChrome.handle(ui, handleHot), "h" + handleHot + ui);
		handleTex.drawCentered(canvas, h[0], h[1], ui);

		if (handleHot) {
			String size = Math.round(cfg.scale * 100) + "%";
			sizeLabel.update(() -> EditorChrome.label(ui, size), size + ui);
			float lx = cfg.anchorX >= 0.5F ? h[0] - sizeLabel.guiWidth(ui) - 8 : h[0] + 8;
			float ly = cfg.stacksUp() ? h[1] - sizeLabel.guiHeight(ui) - 8 : h[1] + 8;
			sizeLabel.draw(canvas, lx, ly, ui);
		}

		// Header: Steam logo + title, top centre.
		header.update(() -> EditorChrome.header(ui, TITLE), TITLE + ui);
		header.draw(canvas, (width - header.guiWidth(ui)) / 2F, 10, ui);

		// Toolbar: top centre, under the header.
		List<String> labels = List.of(backgroundLabel(), slideLabel(),
			Component.translatable("unlocked.editor.reset").getString(),
			Component.translatable("unlocked.editor.done").getString());
		int hover = hoverButton;
		toolbar.update(() -> EditorChrome.toolbar(ui, labels, 3, hover), String.join("|", labels) + hover + ui);
		// Right under the header, so it never covers the hotbar.
		float tx = (width - toolbar.guiWidth(ui)) / 2F;
		float ty = 10 + header.guiHeight(ui) + 6;
		toolbar.draw(canvas, tx, ty, ui);
		float g = guiPerCss(ui);
		float[][] src = toolbar.image.buttons();
		float[][] rects = new float[src.length][];
		for (int i = 0; i < rects.length; i++) {
			rects[i] = new float[] {tx + src[i][0] * g, ty + src[i][1] * g, tx + src[i][2] * g, ty + src[i][3] * g};
		}
		buttonRects = rects;
		hoverButton = buttonAt(mouseX, mouseY);
	}

	// ------------------------------------------------------------------ input

	/** Toolbar buttons first; anywhere else grabs the toasts; the round handle resizes. */
	public boolean mouseClicked(double mx, double my, int button) {
		// Any mouse button: with swapped buttons (left-handed setups) the primary click arrives
		// as button 1, so filtering on button 0 made the whole editor unclickable.
		int b = buttonAt(mx, my);
		if (b >= 0) {
			switch (b) {
				case 0 -> cycleBackground();
				case 1 -> cycleSlide();
				case 2 -> reset();
				default -> close.run();
			}
			return true;
		}
		float[] r = blockRect();
		if (overHandle(mx, my, r)) {
			resizing = true;
			startScale = UnlockedConfig.get().scale;
			float[] a = fixedCorner(r);
			startDistance = Math.max(4, Math.hypot(mx - a[0], my - a[1]));
			return true;
		}
		dragging = true;
		PopupRenderer.Frame f = PopupRenderer.frame();
		UnlockedConfig cfg = UnlockedConfig.get();
		grabX = (float) (mx / f.steamToGui) - PopupRenderer.baseX(f, cfg);
		grabY = (float) (my / f.steamToGui) - PopupRenderer.baseY(f, cfg);
		return true;
	}

	public boolean mouseDragged(double mx, double my) {
		UnlockedConfig cfg = UnlockedConfig.get();
		if (dragging) {
			PopupRenderer.Frame f = PopupRenderer.frame();
			float bx = (float) (mx / f.steamToGui) - grabX;
			float by = (float) (my / f.steamToGui) - grabY;
			float freeW = Math.max(1F, f.viewW - W);
			float freeH = Math.max(1F, f.viewH - H);
			cfg.anchorX = snap(bx, freeW);
			cfg.anchorY = snap(by, freeH);
			return true;
		}
		if (resizing) {
			float[] a = fixedCorner(blockRect());
			double d = Math.hypot(mx - a[0], my - a[1]);
			cfg.scale = clampScale((float) (startScale * d / startDistance));
			return true;
		}
		return false;
	}

	public void mouseReleased() {
		dragging = false;
		resizing = false;
	}

	public boolean mouseScrolled(double amount) {
		UnlockedConfig cfg = UnlockedConfig.get();
		cfg.scale = clampScale(Math.round((cfg.scale + (float) amount * 0.05F) * 100F) / 100F);
		return true;
	}

	/** Saves and frees every texture. */
	public void close() {
		open = false;
		UnlockedConfig.save();
		for (Popup p : preview) p.dispose();
		header.release();
		toolbar.release();
		handleTex.release();
		sizeLabel.release();
	}

	// ------------------------------------------------------------------ geometry

	/** UI chrome: real pixels per CSS pixel, like Steam on a 1080p screen. */
	private static float uiScale() {
		int fbH = Minecraft.getInstance().getWindow().getHeight();
		return Math.max(0.75F, Math.round(fbH / 1080F * 20F) / 20F);
	}

	private static float guiPerCss(float ui) {
		return (float) (ui / Minecraft.getInstance().getWindow().getGuiScale());
	}

	private int buttonAt(double mx, double my) {
		for (int i = 0; i < buttonRects.length; i++) {
			float[] b = buttonRects[i];
			if (mx >= b[0] && mx < b[2] && my >= b[1] && my < b[3]) return i;
		}
		return -1;
	}

	/** The stack of preview toasts, in GUI units: x0, y0, x1, y1. */
	private float[] blockRect() {
		PopupRenderer.Frame f = PopupRenderer.frame();
		UnlockedConfig cfg = UnlockedConfig.get();
		float x = PopupRenderer.baseX(f, cfg);
		float base = PopupRenderer.baseY(f, cfg);
		float stack = preview.size() * H;
		float top = cfg.stacksUp() ? base + H - stack : base;
		float s = f.steamToGui;
		return new float[] {x * s, top * s, (x + W) * s, (top + stack) * s};
	}

	private float[] fixedCorner(float[] r) {
		UnlockedConfig cfg = UnlockedConfig.get();
		return new float[] {cfg.anchorX >= 0.5F ? r[2] : r[0], cfg.stacksUp() ? r[3] : r[1]};
	}

	private float[] handle(float[] r) {
		UnlockedConfig cfg = UnlockedConfig.get();
		return new float[] {cfg.anchorX >= 0.5F ? r[0] : r[2], cfg.stacksUp() ? r[1] : r[3]};
	}

	private boolean overHandle(double mx, double my, float[] r) {
		float[] h = handle(r);
		float reach = Math.max(5F, 10F * guiPerCss(uiScale()));
		return Math.abs(mx - h[0]) <= reach && Math.abs(my - h[1]) <= reach;
	}

	private static boolean inside(double x, double y, float[] r) {
		return x >= r[0] && x < r[2] && y >= r[1] && y < r[3];
	}

	/** Position as a 0..1 fraction, snapped to the edges and the centre. */
	private static float snap(float v, float max) {
		if (v < SNAP) return 0F;
		if (v > max - SNAP) return 1F;
		if (Math.abs(v - max / 2F) < SNAP) return 0.5F;
		return v / max;
	}

	private static float clampScale(float s) {
		return Math.max(0.4F, Math.min(4F, s));
	}

	// ------------------------------------------------------------------ toolbar actions

	private void cycleBackground() {
		UnlockedConfig cfg = UnlockedConfig.get();
		cfg.background = switch (cfg.background) {
			case "STEAM_LOGO" -> "ITEM_ICON";
			case "ITEM_ICON" -> "NONE";
			default -> "STEAM_LOGO";
		};
	}

	private void cycleSlide() {
		UnlockedConfig cfg = UnlockedConfig.get();
		cfg.slideFrom = switch (cfg.slideFrom) {
			case "AUTO" -> "BOTTOM";
			case "BOTTOM" -> "TOP";
			case "TOP" -> "LEFT";
			case "LEFT" -> "RIGHT";
			default -> "AUTO";
		};
		animationStart = System.currentTimeMillis();
	}

	private void reset() {
		UnlockedConfig cfg = UnlockedConfig.get();
		cfg.anchorX = 1F;
		cfg.anchorY = 1F;
		cfg.scale = 1F;
		cfg.background = "STEAM_LOGO";
		cfg.slideFrom = "AUTO";
		animationStart = System.currentTimeMillis();
	}

	private static String backgroundLabel() {
		String key = "unlocked.editor.background." + UnlockedConfig.get().background.toLowerCase(Locale.ROOT);
		return Component.translatable("unlocked.editor.background", Component.translatable(key)).getString();
	}

	private static String slideLabel() {
		UnlockedConfig cfg = UnlockedConfig.get();
		Component dir = Component.translatable("unlocked.editor.slide." + cfg.slideFrom.toLowerCase(Locale.ROOT));
		if (cfg.slideFrom.equals("AUTO")) {
			dir = Component.translatable("unlocked.editor.slide.auto_of",
				Component.translatable("unlocked.editor.slide." + cfg.effectiveSlide().toLowerCase(Locale.ROOT)));
		}
		return Component.translatable("unlocked.editor.slide", dir).getString();
	}

	// ------------------------------------------------------------------ open from a command

	/** Used by /unlocked and /steam: opens on the next client tick, once the chat has closed. */
	private static volatile boolean openRequested;

	/** Input log, enabled with -Dunlocked.debugInput=true. */
	public static void debug(String message) {
		if (Boolean.getBoolean("unlocked.debugInput")) {
			io.github.unlocked.UnlockedClient.LOGGER.info("[editor-input] {}", message);
		}
	}

	public static void requestOpen() {
		openRequested = true;
	}

	public static void tick(Minecraft mc, Runnable openScreen) {
		if (openRequested) {
			openRequested = false;
			openScreen.run();
		}
	}

	// ------------------------------------------------------------------ textures

	/** One painted UI element and its GPU texture, repainted only when its key changes. */
	private static final class ChromeTexture {
		private final String path;
		private TexHandle tex;
		EditorChrome.Image image;
		String key;

		ChromeTexture(String path) {
			this.path = path;
		}

		void update(java.util.function.Supplier<EditorChrome.Image> painter, String newKey) {
			if (newKey.equals(key) && tex != null) return;
			EditorChrome.Image img = painter.get();
			if (tex == null || tex.width != img.width() || tex.height != img.height()) {
				if (tex != null) TextureBridge.release(tex);
				tex = TextureBridge.create(path, img.width(), img.height());
			}
			TextureBridge.upload(tex, img.argb());
			image = img;
			key = newKey;
		}

		float guiWidth(float ui) {
			return image == null ? 0 : image.cssWidth() * guiPerCss(ui);
		}

		float guiHeight(float ui) {
			return image == null ? 0 : image.cssHeight() * guiPerCss(ui);
		}

		void draw(Canvas c, float x, float y, float ui) {
			if (tex == null || image == null) return;
			float g = guiPerCss(ui);
			c.push();
			c.translate(x, y);
			c.scale(g);
			// The texture has image.width() real pixels for image.cssWidth() CSS pixels.
			c.push();
			c.scale(image.cssWidth() / image.width());
			c.blit(tex, 0, 0, image.width(), image.height());
			c.pop();
			c.pop();
		}

		void drawCentered(Canvas c, float cx, float cy, float ui) {
			draw(c, cx - guiWidth(ui) / 2F, cy - guiHeight(ui) / 2F, ui);
		}

		void release() {
			if (tex != null) TextureBridge.release(tex);
			tex = null;
			key = null;
			image = null;
		}
	}
}
