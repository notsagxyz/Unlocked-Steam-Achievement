package io.github.unlocked.steam;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Paints the Steam desktop achievement toast pixel by pixel, following the Steam client
 * stylesheet (steamui/css/sp.css). All coordinates are CSS pixels ("Steam px"); {@code k} is
 * the number of real pixels per CSS pixel.
 *
 * <pre>
 * DesktopToastContainer    283 x 70
 * DesktopToastPopup        radial-gradient(155.42% 100% at 0% 0%, #23262E 0%, #0e141b 100%)
 * DesktopToastTemplate     padding 10px, flex row, align-items center
 * Icon                     44 x 44, :after linear-gradient(to right, #3b414a 0%, #2c3138 95%),
 *                          box-shadow 0 0 3px rgba(0,0,0,.3333)
 * IconGlow (rare)          box-shadow 0 0 2px 1px rgba(255,184,78,.6), 0 0 16px 1px rgba(255,184,78,.4)
 * GlowContainerRoot        inset -20%, mask-image (static), mask-size 100%
 *   GlowContainer          inset -20%, mask-image, rotate 18s linear reverse
 *     RareAchievementIconGlow  inset -10px, repeating-conic-gradient(...), rotate 6s linear,
 *                          mix-blend-mode overlay
 * Content                  margin-left 12px
 *   Description (name)     Motiva Sans 14px, #dcdedf, line-height 20px
 *   SubText                Motiva Sans 12px, #8b929a, line-height 20px
 * </pre>
 */
public final class SteamToastPainter {
	public static final int W = 283;
	public static final int H = 70;
	public static final int PAD = 10;
	public static final int ICON = 44;
	public static final int ICON_X = PAD;
	public static final int ICON_Y = (H - ICON) / 2;
	/** Width of the area around the icon that the glow can reach (icon + 16px blur, clipped). */
	public static final int PATCH_W = 82;

	private static final int BG_FROM = 0x23262E;
	private static final int BG_TO = 0x0E141B;
	private static final int TILE_FROM = 0x3B414A;
	private static final int TILE_TO = 0x2C3138;
	private static final int NAME = 0xDCDEDF;
	private static final int SUB = 0x8B929A;
	private static final int GOLD = 0xFFB84E;

	// repeating-conic-gradient(rgba(255,217,0,.178) 0%, rgba(255,184,78,0) 6%,
	//   rgba(255,217,0,.178) 10%, rgb(255,184,78) 26%, rgba(255,217,0,.178) 35%,
	//   rgb(255,184,78) 40%, rgba(255,217,0,.178) 60%, rgb(255,184,78) 82%, rgba(255,217,0,.178) 100%)
	private static final float[] CONIC_AT = {0F, .06F, .10F, .26F, .35F, .40F, .60F, .82F, 1F};
	private static final float[][] CONIC = {
		{255, 217, 0, .178F}, {255, 184, 78, 0F}, {255, 217, 0, .178F}, {255, 184, 78, 1F},
		{255, 217, 0, .178F}, {255, 184, 78, 1F}, {255, 217, 0, .178F}, {255, 184, 78, 1F},
		{255, 217, 0, .178F},
	};

	private SteamToastPainter() {
	}

	public static int px(float steam, float k) {
		return Math.max(1, Math.round(steam * k));
	}

	// ------------------------------------------------------------------ background

	/** DesktopToastBackground "top" for the Top / Middle / Bottom toast classes. */
	public static final int LOGO_TOP = -10;
	public static final int LOGO_MIDDLE = -77;
	public static final int LOGO_BOTTOM = -148;

	/**
	 * The toast background with the faint Steam logo:
	 * {@code .DesktopToastBackground{position:absolute;top:<logoTop>;right:-75px;width:80%;opacity:.05}}
	 * holding the 36x36 SteamLogo svg in currentColor (body color #969696).
	 */
	public static int[] background(float k, int logoTop) {
		return background(k, true, logoTop, 255);
	}

	/** Background without the logo, at the given alpha (used for the item icon mode). */
	public static int[] plainBackground(float k, int alpha) {
		return background(k, false, 0, alpha);
	}

	private static int[] background(float k, boolean withLogo, int logoTop, int alpha) {
		int pw = px(W, k);
		int ph = px(H, k);
		BufferedImage img = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB);
		int[] out = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
		for (int y = 0; y < ph; y++) {
			for (int x = 0; x < pw; x++) {
				out[y * pw + x] = (alpha << 24) | bg((x + .5F) / k, (y + .5F) / k);
			}
		}
		java.util.List<java.awt.geom.Path2D.Float> logo = SteamAssets.steamLogo();
		if (withLogo && !logo.isEmpty()) {
			Graphics2D g = img.createGraphics();
			try {
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
				g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
				g.scale(k, k);
				g.clipRect(0, 0, W, H);
				float size = W * 0.8F;
				g.translate(W + 75F - size, logoTop);
				g.scale(size / 36F, size / 36F);
				g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.05F));
				g.setColor(new Color(0x969696));
				for (java.awt.geom.Path2D.Float path : logo) {
					g.fill(path);
				}
			} finally {
				g.dispose();
			}
		}
		return out;
	}

	/** radial-gradient(155.42% 100% at 0% 0%, ...): ellipse radii 1.5542 W by H from the top left. */
	static int bg(float sx, float sy) {
		float u = sx / (1.5542F * W);
		float v = sy / H;
		float t = Math.min(1F, (float) Math.sqrt(u * u + v * v));
		return lerpRgb(BG_FROM, BG_TO, t);
	}

	// ------------------------------------------------------------------ text

	/** Achievement name and description, on a transparent layer the size of the toast. */
	public static int[] text(float k, String name, String description) {
		int pw = px(W, k);
		int ph = px(H, k);
		BufferedImage img = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.scale(k, k);

			int x = PAD + ICON + 12;
			int maxWidth = W - x - PAD;
			boolean hasSub = description != null && !description.isBlank();
			float lineHeight = 20F;
			float block = hasSub ? lineHeight * 2 : lineHeight;
			float top = (H - block) / 2F;

			drawLine(g, name, SteamAssets.font(500, 14F), NAME, x, top, lineHeight, maxWidth);
			if (hasSub) {
				drawLine(g, description, SteamAssets.font(400, 12F), SUB, x, top + lineHeight, lineHeight, maxWidth);
			}
		} finally {
			g.dispose();
		}
		return ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
	}

	/** One line with white-space:nowrap and text-overflow:ellipsis, centred in its line box. */
	private static void drawLine(Graphics2D g, String text, Font font, int rgb, float x, float top,
		float lineHeight, int maxWidth) {
		g.setFont(font);
		FontMetrics fm = g.getFontMetrics();
		String shown = text;
		if (SteamAssets.textWidth(g, shown, font) > maxWidth) {
			String ellipsis = "…";
			int end = shown.length();
			while (end > 0 && SteamAssets.textWidth(g, shown.substring(0, end).stripTrailing() + ellipsis, font) > maxWidth) {
				end--;
			}
			shown = shown.substring(0, end).stripTrailing() + ellipsis;
		}
		float ascent = fm.getAscent();
		float descent = fm.getDescent();
		float baseline = top + (lineHeight - (ascent + descent)) / 2F + ascent;
		g.setColor(new Color(rgb));
		SteamAssets.drawText(g, shown, font, x, baseline);
	}

	// ------------------------------------------------------------------ icon area

	/**
	 * The area around the icon: background, rare glow ring, box-shadows and the icon tile, all
	 * composited exactly in CSS order. {@code ageMs} drives the ring animation.
	 */
	public static int[] iconArea(float k, boolean rare, long ageMs, IconAreaCache cache) {
		int pw = px(PATCH_W, k);
		int ph = px(H, k);
		if (cache.k != k || cache.rare != rare || cache.base == null) {
			cache.prepare(k, rare, pw, ph);
		}
		int[] out = new int[pw * ph];
		if (!rare) {
			for (int i = 0; i < out.length; i++) {
				out[i] = 0xFF000000 | cache.base[i];
			}
			return out;
		}

		float t = ageMs / 1000F;
		double spin = -t / 18.0 * 2 * Math.PI;          // container: 18s, reverse
		double ring = (t / 6.0 - t / 18.0) * 2 * Math.PI; // glow: 6s inside the container
		float cos = (float) Math.cos(-spin);
		float sin = (float) Math.sin(-spin);
		float cx = ICON_X + ICON / 2F;
		float cy = ICON_Y + ICON / 2F;
		float root = ICON * 1.4F;      // inset -20% of the 44px icon
		float container = root * 1.4F; // inset -20% of the root
		float glowHalf = container / 2F + 10F; // inset -10px of the container, overflow hidden
		float gcos = (float) Math.cos(-ring);
		float gsin = (float) Math.sin(-ring);

		for (int y = 0; y < ph; y++) {
			for (int x = 0; x < pw; x++) {
				int i = y * pw + x;
				int c = cache.base[i];
				float sx = (x + .5F) / k;
				float sy = (y + .5F) / k;
				if (!cache.insideIcon[i]) {
					float ru = (sx - (cx - root / 2F)) / root;
					float rv = (sy - (cy - root / 2F)) / root;
					float maskA = SteamAssets.rootMask(ru, rv);
					if (maskA > 0.002F) {
						float dx = sx - cx;
						float dy = sy - cy;
						// Undo the container rotation to sample its mask.
						float lx = dx * cos - dy * sin;
						float ly = dx * sin + dy * cos;
						float maskB = SteamAssets.spinMask(lx / container + .5F, ly / container + .5F);
						// The glow element itself is a rotated square with overflow:hidden.
						float gx = dx * gcos - dy * gsin;
						float gy = dx * gsin + dy * gcos;
						boolean insideGlow = Math.abs(gx) <= glowHalf && Math.abs(gy) <= glowHalf;
						if (maskB > 0.002F && insideGlow) {
							double angle = Math.atan2(dx, -dy) - ring;
							float p = (float) ((angle / (2 * Math.PI)) % 1.0);
							if (p < 0) p += 1F;
							float[] col = conic(p);
							float a = col[3] * maskA * maskB;
							if (a > 0.001F) {
								// mix-blend-mode:overlay has nothing to blend with: the masked
								// containers are isolated groups with a transparent backdrop, so
								// per the compositing spec the ring keeps its own colour.
								int rgb = (Math.round(col[0]) << 16) | (Math.round(col[1]) << 8) | Math.round(col[2]);
								c = over(argb(a, rgb), c);
							}
						}
					}
					c = over(cache.shadowOuter[i], c);
					c = over(cache.shadowInner[i], c);
				}
				out[i] = 0xFF000000 | (c & 0xFFFFFF);
			}
		}
		return out;
	}

	/** Static layers of the icon area, computed once per scale. */
	public static final class IconAreaCache {
		float k = -1F;
		boolean rare;
		int[] base;
		int[] shadowOuter;
		int[] shadowInner;
		boolean[] insideIcon;

		void prepare(float k, boolean rare, int pw, int ph) {
			this.k = k;
			this.rare = rare;
			int n = pw * ph;
			int[] base = new int[n];
			int[] outer = new int[n];
			int[] inner = new int[n];
			boolean[] inside = new boolean[n];
			for (int y = 0; y < ph; y++) {
				for (int x = 0; x < pw; x++) {
					int i = y * pw + x;
					float sx = (x + .5F) / k;
					float sy = (y + .5F) / k;
					boolean in = sx >= ICON_X && sx < ICON_X + ICON && sy >= ICON_Y && sy < ICON_Y + ICON;
					inside[i] = in;
					if (in) {
						// :after linear-gradient(to right, #3b414a 0%, #2c3138 95%)
						float t = Math.min(1F, ((sx - ICON_X) / ICON) / 0.95F);
						base[i] = lerpRgb(TILE_FROM, TILE_TO, t);
						continue;
					}
					int bg = bg(sx, sy);
					if (rare) {
						// 0 0 16px 1px rgba(255,184,78,.4) under 0 0 2px 1px rgba(255,184,78,.6)
						outer[i] = argb(.4F * boxShadow(sx, sy, 1F, 16F), GOLD);
						inner[i] = argb(.6F * boxShadow(sx, sy, 1F, 2F), GOLD);
						base[i] = bg;
					} else {
						// 0 0 3px rgba(0,0,0,.3333)
						base[i] = over(argb(.3333F * boxShadow(sx, sy, 0F, 3F), 0), bg);
					}
				}
			}
			if (!rare) {
				this.base = base;
				this.shadowOuter = null;
				this.shadowInner = null;
				this.insideIcon = inside;
				return;
			}
			this.base = base;
			this.shadowOuter = outer;
			this.shadowInner = inner;
			this.insideIcon = inside;
		}
	}

	/**
	 * Coverage of a CSS box-shadow at a point: the icon box grown by {@code spread} and
	 * blurred with a gaussian whose sigma is half the blur radius.
	 */
	static float boxShadow(float x, float y, float spread, float blur) {
		float x0 = ICON_X - spread;
		float x1 = ICON_X + ICON + spread;
		float y0 = ICON_Y - spread;
		float y1 = ICON_Y + ICON + spread;
		float sigma = blur / 2F;
		float s = (float) (sigma * Math.sqrt(2));
		float fx = .5F * (erf((x - x0) / s) - erf((x - x1) / s));
		float fy = .5F * (erf((y - y0) / s) - erf((y - y1) / s));
		return Math.max(0F, Math.min(1F, fx * fy));
	}

	/** Abramowitz-Stegun 7.1.26, max error 1.5e-7. */
	static float erf(float x) {
		float sign = Math.signum(x);
		x = Math.abs(x);
		float t = 1F / (1F + .3275911F * x);
		float y = 1F - (((((1.061405429F * t - 1.453152027F) * t) + 1.421413741F) * t - .284496736F) * t + .254829592F)
			* t * (float) Math.exp(-x * x);
		return sign * y;
	}

	/** Conic gradient colour at a position, interpolated in premultiplied space like CSS. */
	static float[] conic(float p) {
		for (int i = 0; i < CONIC_AT.length - 1; i++) {
			if (p <= CONIC_AT[i + 1]) {
				float t = (p - CONIC_AT[i]) / (CONIC_AT[i + 1] - CONIC_AT[i]);
				float[] a = CONIC[i];
				float[] b = CONIC[i + 1];
				float alpha = a[3] + (b[3] - a[3]) * t;
				float[] out = new float[4];
				for (int ch = 0; ch < 3; ch++) {
					float pre = a[ch] * a[3] + (b[ch] * b[3] - a[ch] * a[3]) * t;
					out[ch] = alpha > 0 ? pre / alpha : a[ch];
				}
				out[3] = alpha;
				return out;
			}
		}
		return CONIC[0].clone();
	}

	/** mix-blend-mode: overlay of a colour over an opaque backdrop, then source-over. */
	static int overlayOver(int backdrop, float[] src, float alpha) {
		int out = 0;
		for (int shift = 16, ch = 0; shift >= 0; shift -= 8, ch++) {
			float cb = ((backdrop >> shift) & 0xFF) / 255F;
			float cs = src[ch] / 255F;
			float blended = cb <= .5F ? 2F * cb * cs : 1F - 2F * (1F - cb) * (1F - cs);
			float result = blended * alpha + cb * (1F - alpha);
			out |= Math.round(Math.max(0F, Math.min(1F, result)) * 255F) << shift;
		}
		return out;
	}

	static int argb(float alpha, int rgb) {
		int a = Math.round(Math.max(0F, Math.min(1F, alpha)) * 255F);
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	/** Source-over of a translucent colour on an opaque one. */
	static int over(int src, int dst) {
		int a = src >>> 24;
		if (a == 0) return dst;
		float t = a / 255F;
		return lerpRgb(dst, src, t);
	}

	static int lerpRgb(int a, int b, float t) {
		int r = Math.round(((a >> 16) & 0xFF) + ((((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t));
		int g = Math.round(((a >> 8) & 0xFF) + ((((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t));
		int bl = Math.round((a & 0xFF) + (((b & 0xFF) - (a & 0xFF)) * t));
		return (r << 16) | (g << 8) | bl;
	}
}
