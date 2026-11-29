package io.github.unlocked.steam;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.List;

/**
 * Paints the HUD editor's own UI in the Steam client style: the header pill with the Steam logo
 * and the toolbar of flat buttons. Sizes are CSS pixels, {@code k} real pixels per CSS pixel.
 */
public final class EditorChrome {
	private static final Color PANEL = new Color(14, 20, 27, 235);
	private static final Color PANEL_EDGE = new Color(255, 255, 255, 22);
	private static final Color BUTTON = new Color(255, 255, 255, 18);
	private static final Color BUTTON_HOVER = new Color(255, 255, 255, 40);
	private static final Color PRIMARY = new Color(0x1A9FFF);
	private static final Color PRIMARY_HOVER = new Color(0x47B4FF);
	private static final Color TEXT = new Color(0xDCDEDF);
	private static final Color WHITE = Color.WHITE;

	private static final int BUTTON_H = 38;
	private static final int BUTTON_PAD = 18;
	private static final int GAP = 8;
	private static final int OUTER = 8;

	private EditorChrome() {
	}

	/** Pixels plus size; {@code buttons} holds x0,y0,x1,y1 per button in CSS px (toolbar only). */
	public record Image(int[] argb, int width, int height, float cssWidth, float cssHeight, float[][] buttons) {
	}

	/** Steam logo and title in a dark pill. */
	public static Image header(float k, String title) {
		Font font = SteamAssets.font(500, 22F);
		FontMetrics fm = metrics(font);
		float logo = 32F;
		boolean hasLogo = !SteamAssets.steamLogo().isEmpty();
		float w = 20 + (hasLogo ? logo + 12 : 0) + width(title, font) + 24;
		float h = 56;
		return paint(k, w, h, g -> {
			panel(g, w, h, 10);
			float x = 20;
			if (hasLogo) {
				Graphics2D l = (Graphics2D) g.create();
				l.translate(x, (h - logo) / 2F);
				l.scale(logo / 36F, logo / 36F);
				l.setColor(WHITE);
				for (Path2D.Float p : SteamAssets.steamLogo()) l.fill(p);
				l.dispose();
				x += logo + 12;
			}
			g.setFont(font);
			g.setColor(WHITE);
			SteamAssets.drawText(g, title, font, x, baseline(fm, 0, h));
		}, null);
	}

	/** A row of flat buttons; {@code hover} and {@code primary} are indexes (or -1). */
	public static Image toolbar(float k, List<String> labels, int primary, int hover) {
		Font font = SteamAssets.font(500, 15F);
		FontMetrics fm = metrics(font);
		float[][] rects = new float[labels.size()][];
		float x = OUTER;
		for (int i = 0; i < labels.size(); i++) {
			float bw = width(labels.get(i), font) + BUTTON_PAD * 2;
			rects[i] = new float[] {x, OUTER, x + bw, OUTER + BUTTON_H};
			x += bw + GAP;
		}
		float w = x - GAP + OUTER;
		float h = BUTTON_H + OUTER * 2;
		return paint(k, w, h, g -> {
			panel(g, w, h, 10);
			g.setFont(font);
			for (int i = 0; i < labels.size(); i++) {
				float[] r = rects[i];
				boolean isPrimary = i == primary;
				boolean isHover = i == hover;
				g.setColor(isPrimary ? (isHover ? PRIMARY_HOVER : PRIMARY) : (isHover ? BUTTON_HOVER : BUTTON));
				g.fill(new RoundRectangle2D.Float(r[0], r[1], r[2] - r[0], r[3] - r[1], 8, 8));
				g.setColor(isPrimary ? WHITE : (isHover ? WHITE : TEXT));
				SteamAssets.drawText(g, labels.get(i), font, r[0] + BUTTON_PAD, baseline(fm, r[1], BUTTON_H));
			}
		}, rects);
	}

	/** A small label pill, e.g. the size while resizing. */
	public static Image label(float k, String text) {
		Font font = SteamAssets.font(500, 12F);
		FontMetrics fm = metrics(font);
		float w = width(text, font) + 16;
		float h = 22;
		return paint(k, w, h, g -> {
			g.setColor(PRIMARY);
			g.fill(new RoundRectangle2D.Float(0, 0, w, h, 11, 11));
			g.setFont(font);
			g.setColor(WHITE);
			SteamAssets.drawText(g, text, font, 8, baseline(fm, 0, h));
		}, null);
	}

	/** Round drag handle: white dot with a blue ring. */
	public static Image handle(float k, boolean active) {
		float size = 14;
		return paint(k, size, size, g -> {
			g.setColor(active ? PRIMARY_HOVER : PRIMARY);
			g.fill(new java.awt.geom.Ellipse2D.Float(0, 0, size, size));
			g.setColor(WHITE);
			g.fill(new java.awt.geom.Ellipse2D.Float(3.5F, 3.5F, size - 7, size - 7));
		}, null);
	}

	// ------------------------------------------------------------------ helpers

	private interface Painter {
		void paint(Graphics2D g);
	}

	private static Image paint(float k, float w, float h, Painter painter, float[][] buttons) {
		int pw = Math.max(1, Math.round(w * k));
		int ph = Math.max(1, Math.round(h * k));
		BufferedImage img = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g.scale(k, k);
			painter.paint(g);
		} finally {
			g.dispose();
		}
		int[] px = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
		return new Image(px, pw, ph, w, h, buttons);
	}

	private static void panel(Graphics2D g, float w, float h, float radius) {
		g.setColor(PANEL);
		g.fill(new RoundRectangle2D.Float(0, 0, w, h, radius * 2, radius * 2));
		g.setComposite(AlphaComposite.SrcOver);
		g.setStroke(new BasicStroke(1F));
		g.setColor(PANEL_EDGE);
		g.draw(new RoundRectangle2D.Float(0.5F, 0.5F, w - 1, h - 1, radius * 2, radius * 2));
	}

	private static FontMetrics metrics(Font font) {
		BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = tmp.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		FontMetrics fm = g.getFontMetrics(font);
		g.dispose();
		return fm;
	}

	private static float width(String text, Font font) {
		BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = tmp.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		float w = SteamAssets.textWidth(g, text, font);
		g.dispose();
		return (float) Math.ceil(w);
	}

	private static float baseline(FontMetrics fm, float top, float height) {
		return top + (height - (fm.getAscent() + fm.getDescent())) / 2F + fm.getAscent();
	}
}
