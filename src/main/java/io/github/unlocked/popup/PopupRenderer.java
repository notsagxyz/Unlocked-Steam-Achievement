package io.github.unlocked.popup;

import io.github.unlocked.compat.McCompat;
import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.steam.SteamAssets;
import io.github.unlocked.steam.SteamToastPainter;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Places the toasts exactly like the Steam client's desktop toast manager (sp.js):
 *
 * <pre>
 * Et = sum(animating ? ceil(h * percent) : h)          // height of the whole stack
 * stacking up:   De = bottom - Et;  y = De + Rt;      De += h - Rt
 * stacking down: De = top + Et;     y = De - Rt - h;  De -= h - Rt
 *   with Rt = floor(h * (1 - percent)), toasts in creation order
 * toast class: count > 2 and last -> Bottom, count > 1 and first -> Top, else Middle
 * </pre>
 *
 * Sizes are CSS pixels; scale 1.0 is exactly the size of a Steam toast on a 1080p desktop.
 * Positions are worked out in real framebuffer pixels so "flush to the corner" really touches
 * the edge, and textures are painted at screen resolution so they map 1:1 onto pixels.
 */
public final class PopupRenderer {
	private static final int W = SteamToastPainter.W;
	private static final int H = SteamToastPainter.H;

	/**
	 * ITEM_ICON background: the advancement item, large, tilted and faint, pushed against the
	 * right edge so only part of it shows (like the Steam logo in Steam's toast).
	 */
	private static final float BG_ITEM_SIZE = 116F;
	private static final float BG_ITEM_CX = W - 40F;
	private static final float BG_ITEM_CY = H / 2F + 12F;
	private static final float BG_ITEM_ANGLE = -18F;

	private PopupRenderer() {
	}

	/** Screen metrics for one frame. */
	public static final class Frame {
		/** Real pixels per CSS pixel. */
		public final float k;
		/** CSS pixels to GUI units. */
		public final float steamToGui;
		/** Screen size in CSS pixels. */
		public final float viewW;
		public final float viewH;

		Frame(float k, float steamToGui, float viewW, float viewH) {
			this.k = k;
			this.steamToGui = steamToGui;
			this.viewW = viewW;
			this.viewH = viewH;
		}
	}

	public static Frame frame() {
		UnlockedConfig cfg = UnlockedConfig.get();
		Minecraft mc = Minecraft.getInstance();
		double guiScale = mc.getWindow().getGuiScale();
		int fbW = mc.getWindow().getWidth();
		int fbH = mc.getWindow().getHeight();
		// Rounded to 1/20 so textures are not rebuilt on every tiny change.
		float k = Math.max(0.3F, Math.round(cfg.scale * fbH / 1080F * 20F) / 20F);
		return new Frame(k, (float) (k / guiScale), fbW / k, fbH / k);
	}

	/** Top left corner of the toast nearest to the anchored edge, in CSS pixels. */
	public static float baseX(Frame f, UnlockedConfig cfg) {
		return cfg.anchorX * (f.viewW - W);
	}

	public static float baseY(Frame f, UnlockedConfig cfg) {
		return cfg.anchorY * (f.viewH - H);
	}

	public static void render(Canvas canvas) {
		long now = System.currentTimeMillis();
		DevDemo.maybeRun(now);
		List<Popup> popups = PopupManager.tick(now);
		if (popups.isEmpty() || McCompat.hudHidden() || HudEditor.open) return;
		draw(canvas, popups, now, false);
	}

	/**
	 * Draws the sample toasts of the HUD editor at the configured place. The newest one replays
	 * its entrance with {@code newestPercent} so the slide direction can be seen.
	 */
	public static void renderPreview(Canvas canvas, List<Popup> preview, float newestPercent) {
		int last = preview.size() - 1;
		draw(canvas, preview, System.currentTimeMillis(), i -> i == last ? newestPercent : 1F, i -> i == last && newestPercent < 1F);
	}

	private static void draw(Canvas canvas, List<Popup> popups, long now, boolean preview) {
		long display = PopupManager.displayMs();
		draw(canvas, popups, now, i -> popups.get(i).percentDone(now, display), i -> popups.get(i).animating(now, display));
	}

	/**
	 * Steam's layout: every toast is given {@code ceil(h * percent)} of space while it animates
	 * and {@code h} otherwise. Stacking up, the oldest toast is on top and the space is handed out
	 * from {@code bottom - total}; stacking down it is mirrored. The toast then slides inside its
	 * space from the chosen side, clipped at the edge it comes from (on a screen corner that edge
	 * is the edge of the screen, exactly like the Steam client).
	 */
	private static void draw(Canvas canvas, List<Popup> popups, long now,
		java.util.function.IntFunction<Float> percent, java.util.function.IntPredicate animating) {
		UnlockedConfig cfg = UnlockedConfig.get();
		Frame f = frame();
		int count = popups.size();

		float total = 0;
		float[] space = new float[count];
		for (int i = 0; i < count; i++) {
			space[i] = animating.test(i) ? (float) Math.ceil(H * percent.apply(i)) : H;
			total += space[i];
		}

		boolean up = cfg.stacksUp();
		String slide = cfg.effectiveSlide();
		float baseX = baseX(f, cfg);
		float base = baseY(f, cfg);
		float de = up ? base + H - total : base + total;

		canvas.beginLayer();
		for (int i = 0; i < count; i++) {
			Popup popup = popups.get(i);
			float p = percent.apply(i);
			float regionTop;
			float regionBottom;
			if (up) {
				regionTop = de;
				regionBottom = de + space[i];
				de += space[i];
			} else {
				regionBottom = de;
				regionTop = de - space[i];
				de -= space[i];
			}
			int rt = (int) Math.floor(H * (1F - p));
			int rx = (int) Math.floor(W * (1F - p));
			float x = baseX;
			float y;
			switch (slide) {
				case "TOP" -> y = regionBottom - H - rt;   // Steam, top positions
				case "LEFT" -> {
					y = up ? regionBottom - H : regionTop;
					x = baseX - rx;
				}
				case "RIGHT" -> {
					y = up ? regionBottom - H : regionTop;
					x = baseX + rx;
				}
				default -> y = regionTop + rt;             // Steam, bottom positions
			}
			int variant = count > 2 && i + 1 == count ? ToastGraphics.BOTTOM
				: count > 1 && i == 0 ? ToastGraphics.TOP
				: ToastGraphics.MIDDLE;

			// Snap to whole screen pixels so the textures land exactly on pixels.
			float sx = Math.round(x * f.k) / f.k;
			float sy = Math.round(y * f.k) / f.k;
			if (popup.shownAt < 0) popup.shownAt = now;
			boolean rare = popup.rare && cfg.rareEffects;
			popup.graphics().prepare(popup, f.k, rare, cfg.showDescription, now);

			boolean clip = p < 1F;
			if (clip) {
				// Hide the part that is still "behind" the edge the toast comes from.
				float g = f.steamToGui;
				int big = 100000;
				int cx0 = -big, cy0 = -big, cx1 = big, cy1 = big;
				switch (slide) {
					case "TOP" -> cy0 = (int) Math.floor(regionTop * g);
					case "LEFT" -> cx0 = (int) Math.floor(baseX * g);
					case "RIGHT" -> cx1 = (int) Math.ceil((baseX + W) * g);
					default -> cy1 = (int) Math.ceil(regionBottom * g);
				}
				if (cx1 <= cx0 || cy1 <= cy0) continue;
				canvas.scissor(cx0, cy0, cx1, cy1);
			}
			drawToast(canvas, popup, variant, sx, sy, f, cfg);
			if (clip) canvas.endScissor();
		}
		canvas.endLayer();
	}

	private static void drawToast(Canvas c, Popup popup, int variant, float x, float y, Frame f, UnlockedConfig cfg) {
		ToastGraphics gfx = popup.graphics();
		ItemStack icon = safeIcon(popup);
		String mode = popup.background != null ? popup.background : cfg.background;
		if (mode.equals("STEAM_LOGO") && SteamAssets.steamLogo().isEmpty()) {
			mode = "ITEM_ICON"; // no Steam install to read the logo from
		}

		c.push();
		c.scale(f.steamToGui);
		c.translate(x, y);

		if (mode.equals("ITEM_ICON") && !icon.isEmpty()) {
			c.blit(ToastGraphics.background(ToastGraphics.PLAIN), 0, 0, W, H);
			int gx0 = (int) Math.ceil(x * f.steamToGui);
			int gy0 = (int) Math.ceil(y * f.steamToGui);
			int gx1 = (int) Math.floor((x + W) * f.steamToGui);
			int gy1 = (int) Math.floor((y + H) * f.steamToGui);
			if (gx1 > gx0 && gy1 > gy0) {
				c.scissor(gx0, gy0, gx1, gy1);
				c.push();
				c.translate(BG_ITEM_CX, BG_ITEM_CY);
				c.rotate(BG_ITEM_ANGLE);
				c.scale(BG_ITEM_SIZE / 16F);
				c.translate(-8F, -8F);
				c.item(icon, 0, 0);
				c.pop();
				c.endScissor();
			}
			c.raise();
			c.blit(ToastGraphics.background(ToastGraphics.PLAIN_OVERLAY), 0, 0, W, H);
		} else if (mode.equals("STEAM_LOGO")) {
			c.blit(ToastGraphics.background(variant), 0, 0, W, H);
		} else {
			c.blit(ToastGraphics.background(ToastGraphics.PLAIN), 0, 0, W, H);
		}

		c.blit(gfx.iconArea(), 0, 0, SteamToastPainter.PATCH_W, H);
		c.blit(gfx.text(), 0, 0, W, H);
		if (!icon.isEmpty()) {
			// The achievement picture fills the 44px icon (img width/height 100%).
			c.raise();
			c.push();
			c.translate(SteamToastPainter.ICON_X, SteamToastPainter.ICON_Y);
			c.scale(SteamToastPainter.ICON / 16F);
			c.item(icon, 0, 0);
			c.pop();
		}
		c.pop();
	}

	private static ItemStack safeIcon(Popup popup) {
		try {
			return popup.icon();
		} catch (RuntimeException e) {
			return ItemStack.EMPTY;
		}
	}
}
