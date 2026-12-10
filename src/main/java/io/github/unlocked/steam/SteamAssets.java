package io.github.unlocked.steam;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.config.UnlockedConfig;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import io.github.unlocked.compat.Platform;

/**
 * The Steam look of the toast. The glow masks (from Steam's sp.css) and the Steam logo
 * (from sp.js) ship inside the jar under assets/unlocked/steam, and so does the font:
 *
 * <ul>
 *   <li>Fonts: Steam's stylesheet asks for {@code "Motiva Sans", Arial, Helvetica, sans-serif}.
 *       Motiva Sans ships in the jar (assets/unlocked/fonts); files in config/unlocked/fonts
 *       override it. Characters it lacks fall back to Arial, like Steam's CSS.</li>
 *   <li>The two glow masks of the rare achievement ring, which Steam embeds as PNG data in
 *       steamui/css/sp.css, bundled as glow_root.png and glow_spin.png.</li>
 * </ul>
 */
public final class SteamAssets {
	private static final String RESOURCES = "/assets/unlocked/steam/";
	private static final String[] FALLBACK_FAMILIES = {"Arial", "Helvetica", "SansSerif"};

	private static volatile Map<Integer, Font> fonts = Map.of();
	private static volatile String fontSource = "not loaded";
	private static volatile float[] rootMask;
	private static volatile float[] spinMask;
	private static volatile int maskSize;
	private static volatile String maskSource = "not loaded";

	private SteamAssets() {
	}

	public static synchronized void reload() {
		loadFonts();
		loadMasks();
		loadLogo();
		UnlockedClient.LOGGER.info("Unlocked! font: {} | glow masks: {} | logo: {}", fontSource, maskSource, logoSource);
	}

	public static String describe() {
		return "font: " + fontSource + ", glow: " + maskSource + ", logo: " + logoSource;
	}

	/** Motiva Sans (or the CSS fallback) at a CSS weight (400, 500, 700...) and pixel size. */
	public static Font font(int weight, float px) {
		Map<Integer, Font> map = fonts;
		Font base = map.get(weight);
		if (base == null) {
			// Nearest available weight, like a browser does.
			int best = 400;
			int bestDist = Integer.MAX_VALUE;
			for (int w : map.keySet()) {
				int dist = Math.abs(w - weight);
				if (dist < bestDist) {
					bestDist = dist;
					best = w;
				}
			}
			base = map.get(best);
		}
		if (base == null) {
			base = fallbackFont(weight);
		}
		return base.deriveFont(px);
	}

	private static final Map<Integer, Font> FALLBACKS = new java.util.concurrent.ConcurrentHashMap<>();

	/**
	 * Text with per-character font fallback, like a browser: characters the Steam font cannot
	 * draw (punctuation missing from a trial font, accents, other scripts) use the next font of
	 * Steam's CSS stack instead of disappearing.
	 */
	public static java.text.AttributedString styled(String text, Font font) {
		java.text.AttributedString styled = new java.text.AttributedString(text);
		if (text.isEmpty()) return styled;
		int weight = font.isBold() ? 700 : 400;
		Font fallback = FALLBACKS.computeIfAbsent(weight, SteamAssets::fallbackFont).deriveFont(font.getSize2D());
		int i = 0;
		while (i < text.length()) {
			int cp = text.codePointAt(i);
			int n = Character.charCount(cp);
			Font use = font.canDisplay(cp) ? font
				: fallback.canDisplay(cp) ? fallback
				: scriptFont(cp, weight, font.getSize2D());
			styled.addAttribute(java.awt.font.TextAttribute.FONT, use, i, i + n);
			i += n;
		}
		return styled;
	}

	/**
	 * Neither Motiva Sans nor Arial has Japanese, Chinese or Korean glyphs (Steam itself uses the
	 * system's fonts for those), so other scripts use the first installed font that can draw them.
	 */
	private static final String[] SCRIPT_FAMILIES = {
		// Japanese
		"Yu Gothic UI", "Yu Gothic", "Meiryo UI", "Meiryo", "MS UI Gothic", "Hiragino Sans", "Hiragino Kaku Gothic ProN",
		// Chinese
		"Microsoft YaHei UI", "Microsoft YaHei", "Microsoft JhengHei UI", "Microsoft JhengHei", "PingFang SC", "PingFang TC",
		// Korean
		"Malgun Gothic", "Apple SD Gothic Neo",
		// Linux and catch-alls
		"Noto Sans CJK JP", "Noto Sans CJK SC", "Noto Sans CJK KR", "Noto Sans", "Segoe UI", "Arial Unicode MS",
	};
	private static final Map<String, Font> SCRIPT_FONTS = new java.util.concurrent.ConcurrentHashMap<>();

	private static Font scriptFont(int cp, int weight, float px) {
		String key = Character.UnicodeScript.of(cp) + "/" + weight;
		Font base = SCRIPT_FONTS.computeIfAbsent(key, k -> findScriptFont(cp, weight));
		return base.deriveFont(px);
	}

	private static Font findScriptFont(int cp, int weight) {
		int style = weight >= 600 ? Font.BOLD : Font.PLAIN;
		java.util.Set<String> installed = new java.util.HashSet<>();
		for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.ROOT)) {
			installed.add(name.toLowerCase(Locale.ROOT));
		}
		for (String family : SCRIPT_FAMILIES) {
			if (!installed.contains(family.toLowerCase(Locale.ROOT))) continue;
			Font f = new Font(family, style, 12);
			if (f.canDisplay(cp)) return f;
		}
		// Java's logical sans-serif font maps to the system's fonts for every script it knows.
		return new Font(Font.SANS_SERIF, style, 12);
	}

	public static float textWidth(java.awt.Graphics2D g, String text, Font font) {
		if (text.isEmpty()) return 0F;
		return new java.awt.font.TextLayout(styled(text, font).getIterator(), g.getFontRenderContext()).getAdvance();
	}

	public static void drawText(java.awt.Graphics2D g, String text, Font font, float x, float baseline) {
		if (text.isEmpty()) return;
		g.drawString(styled(text, font).getIterator(), x, baseline);
	}

	private static Font fallbackFont(int weight) {
		String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
		for (String family : FALLBACK_FAMILIES) {
			for (String name : available) {
				if (name.equalsIgnoreCase(family)) {
					return new Font(name, weight >= 600 ? Font.BOLD : Font.PLAIN, 12);
				}
			}
		}
		return new Font(Font.SANS_SERIF, weight >= 600 ? Font.BOLD : Font.PLAIN, 12);
	}

	// ------------------------------------------------------------------ fonts

	private static void loadFonts() {
		Map<Integer, Font> found = new HashMap<>();
		String source = null;

		UnlockedConfig cfg = UnlockedConfig.get();
		String configured = !cfg.fontFolder.isBlank() ? cfg.fontFolder : System.getProperty("unlocked.fontFolder", "");
		Path folder = configured.isBlank()
			? Platform.configDir().resolve("unlocked").resolve("fonts")
			: Path.of(configured);
		try {
			Files.createDirectories(folder);
		} catch (Exception ignored) {
			// Read only config folder: nothing to create, we only read from it.
		}
		if (Files.isDirectory(folder)) {
			try (Stream<Path> files = Files.list(folder)) {
				for (Path file : (Iterable<Path>) files::iterator) {
					String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
					if (!(lower.endsWith(".ttf") || lower.endsWith(".otf"))) continue;
					if (lower.contains("italic")) continue;
					try {
						Font font = Font.createFont(Font.TRUETYPE_FONT, file.toFile());
						int weight = weightOf(font.getFontName() + " " + lower);
						found.putIfAbsent(weight, font);
					} catch (Exception e) {
						UnlockedClient.LOGGER.warn("Could not load font {}", file, e);
					}
				}
			} catch (Exception e) {
				UnlockedClient.LOGGER.warn("Could not list {}", folder, e);
			}
			if (!found.isEmpty()) source = "files in " + folder;
		}

		if (found.isEmpty()) {
			// Built into the jar.
			for (String[] f : new String[][] {{"Regular", "400"}, {"Medium", "500"}, {"Bold", "700"}}) {
				try (java.io.InputStream in = SteamAssets.class.getResourceAsStream("/assets/unlocked/fonts/MotivaSans-" + f[0] + ".otf")) {
					if (in != null) found.put(Integer.parseInt(f[1]), Font.createFont(Font.TRUETYPE_FONT, in));
				} catch (Exception e) {
					UnlockedClient.LOGGER.warn("Could not load the built-in font {}", f[0], e);
				}
			}
			if (!found.isEmpty()) source = "built-in Motiva Sans";
		}

		if (found.isEmpty()) {
			// Installed in the system?
			for (String family : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
				if (family.toLowerCase(Locale.ROOT).startsWith("motiva sans")) {
					int weight = weightOf(family);
					found.putIfAbsent(weight, new Font(family, Font.PLAIN, 12));
				}
			}
			if (!found.isEmpty()) source = "installed Motiva Sans";
		}

		if (found.isEmpty()) {
			Font regular = fallbackFont(400);
			found.put(400, regular);
			found.put(700, fallbackFont(700));
			source = regular.getFamily() + " (Steam's CSS fallback)";
		}
		fonts = Map.copyOf(found);
		fontSource = source;
	}

	private static int weightOf(String name) {
		String n = name.toLowerCase(Locale.ROOT).replace("-", " ");
		if (n.contains("thin")) return 100;
		if (n.contains("extralight") || n.contains("extra light")) return 200;
		if (n.contains("light")) return 300;
		if (n.contains("medium")) return 500;
		if (n.contains("semibold") || n.contains("semi bold")) return 600;
		if (n.contains("extrabold") || n.contains("extra bold")) return 800;
		if (n.contains("black") || n.contains("heavy")) return 900;
		if (n.contains("bold")) return 700;
		return 400;
	}

	// ------------------------------------------------------------------ masks

	/** Alpha (0..1) of the static mask at normalised coordinates, or -1 when outside. */
	static float rootMask(float u, float v) {
		return sample(rootMask, u, v);
	}

	static float spinMask(float u, float v) {
		return sample(spinMask, u, v);
	}

	private static float sample(float[] mask, float u, float v) {
		if (u < 0F || v < 0F || u >= 1F || v >= 1F) return 0F;
		int n = maskSize;
		if (mask == null || n == 0) return softSquare(u, v);
		// Bilinear, like a browser scaling the mask image.
		float fx = u * n - 0.5F;
		float fy = v * n - 0.5F;
		int x0 = (int) Math.floor(fx);
		int y0 = (int) Math.floor(fy);
		float tx = fx - x0;
		float ty = fy - y0;
		float a = at(mask, n, x0, y0) * (1 - tx) + at(mask, n, x0 + 1, y0) * tx;
		float b = at(mask, n, x0, y0 + 1) * (1 - tx) + at(mask, n, x0 + 1, y0 + 1) * tx;
		return a * (1 - ty) + b * ty;
	}

	private static float at(float[] mask, int n, int x, int y) {
		x = Math.max(0, Math.min(n - 1, x));
		y = Math.max(0, Math.min(n - 1, y));
		return mask[y * n + x];
	}

	/** Used when Steam is not installed: a soft square that fades towards the edges. */
	private static float softSquare(float u, float v) {
		float d = Math.max(Math.abs(u - 0.5F), Math.abs(v - 0.5F)) * 2F;
		return Math.max(0F, Math.min(1F, (1F - d) / 0.35F));
	}

	private static void loadMasks() {
		rootMask = null;
		spinMask = null;
		maskSize = 0;
		maskSource = "generated (missing from jar)";
		try {
			BufferedImage a = readImage(RESOURCES + "glow_root.png");
			BufferedImage b = readImage(RESOURCES + "glow_spin.png");
			if (a == null || b == null || a.getWidth() != b.getWidth()) return;
			maskSize = a.getWidth();
			rootMask = alpha(a);
			spinMask = alpha(b);
			maskSource = "built-in";
		} catch (Exception e) {
			UnlockedClient.LOGGER.warn("Could not read the built-in glow masks", e);
		}
	}

	private static BufferedImage readImage(String path) throws java.io.IOException {
		try (java.io.InputStream in = SteamAssets.class.getResourceAsStream(path)) {
			return in == null ? null : ImageIO.read(in);
		}
	}

	private static float[] alpha(BufferedImage img) {
		int n = img.getWidth();
		float[] out = new float[n * n];
		for (int y = 0; y < n; y++) {
			for (int x = 0; x < n; x++) {
				out[y * n + x] = (img.getRGB(x, y) >>> 24) / 255F;
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ Steam logo

	private static volatile java.util.List<java.awt.geom.Path2D.Float> logo = java.util.List.of();
	private static volatile String logoSource = "not loaded";

	/**
	 * The paths of Steam's own SteamLogo component (viewBox 0 0 36 36), which the desktop toast
	 * shows faintly in its background. Taken from steamui/sp.js and bundled as logo.txt.
	 */
	public static java.util.List<java.awt.geom.Path2D.Float> steamLogo() {
		return logo;
	}

	private static void loadLogo() {
		logo = java.util.List.of();
		logoSource = "none (missing from jar)";
		try (java.io.InputStream in = SteamAssets.class.getResourceAsStream(RESOURCES + "logo.txt")) {
			if (in == null) return;
			java.util.List<java.awt.geom.Path2D.Float> paths = new java.util.ArrayList<>();
			for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
				if (!line.isBlank()) paths.add(SvgPath.parse(line.trim()));
			}
			if (!paths.isEmpty()) {
				logo = java.util.List.copyOf(paths);
				logoSource = "built-in";
			}
		} catch (Exception e) {
			UnlockedClient.LOGGER.warn("Could not read the built-in Steam logo", e);
		}
	}
}
