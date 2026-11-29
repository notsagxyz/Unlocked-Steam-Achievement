package io.github.unlocked.steam;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.sound.SteamSoundLocator;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Everything that makes the toast look like Steam but cannot be shipped in the jar is read
 * from the player's own computer at runtime:
 *
 * <ul>
 *   <li>Fonts: Steam's stylesheet asks for {@code "Motiva Sans", Arial, Helvetica, sans-serif}.
 *       Motiva Sans is used when the player has it (config/unlocked/fonts or installed in the
 *       system); otherwise we fall back exactly like Steam does.</li>
 *   <li>The two glow masks of the rare achievement ring, which Steam embeds as PNG data in
 *       steamui/css/sp.css. Without Steam, a soft generated mask is used instead.</li>
 * </ul>
 */
public final class SteamAssets {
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
			styled.addAttribute(java.awt.font.TextAttribute.FONT, font.canDisplay(cp) ? font : fallback, i, i + n);
			i += n;
		}
		return styled;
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
			? FabricLoader.getInstance().getConfigDir().resolve("unlocked").resolve("fonts")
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
			source = regular.getFamily() + " (Steam's CSS fallback; add Motiva Sans to " + folder + " for the exact look)";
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
		maskSource = "generated (Steam not found)";
		Optional<Path> css = findSteamCss();
		if (css.isEmpty()) return;
		try {
			String text = new String(Files.readAllBytes(css.get()), StandardCharsets.UTF_8);
			// Rule shared by both glow containers: "top:-20%;right:-20%;bottom:-20%;left:-20%;...mask-image"
			int shared = text.indexOf("top:-20%;right:-20%;bottom:-20%;left:-20%;-webkit-mask-image:url(data:image/png;base64,");
			if (shared < 0) return;
			String rootData = dataUrlAfter(text, shared);
			// The spinning container: animation-duration:18s ... mask-image in the same rule.
			int spin = text.indexOf("animation-duration:18s", shared);
			int ruleEnd = spin < 0 ? -1 : text.indexOf('}', spin);
			int spinStart = spin < 0 ? -1 : text.indexOf("mask-image:url(data:image/png;base64,", spin);
			String spinData = spinStart > 0 && spinStart < ruleEnd ? dataUrlAfter(text, spinStart) : null;
			if (rootData == null || spinData == null) return;

			BufferedImage a = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(rootData)));
			BufferedImage b = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(spinData)));
			if (a == null || b == null || a.getWidth() != b.getWidth()) return;
			maskSize = a.getWidth();
			rootMask = alpha(a);
			spinMask = alpha(b);
			maskSource = "Steam " + css.get();
		} catch (Exception e) {
			UnlockedClient.LOGGER.warn("Could not read the glow masks from Steam", e);
		}
	}

	private static String dataUrlAfter(String text, int from) {
		String marker = "base64,";
		int start = text.indexOf(marker, from);
		if (start < 0) return null;
		start += marker.length();
		int end = text.indexOf(')', start);
		return end < 0 ? null : text.substring(start, end).replace("\"", "").trim();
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
	 * shows faintly in its background. Read from steamui/sp.js; empty without Steam.
	 */
	public static java.util.List<java.awt.geom.Path2D.Float> steamLogo() {
		return logo;
	}

	private static void loadLogo() {
		logo = java.util.List.of();
		logoSource = "none (Steam not found)";
		Optional<Path> css = findSteamCss();
		if (css.isEmpty()) return;
		Path js = css.get().getParent().getParent().resolve("sp.js");
		if (!Files.isRegularFile(js)) return;
		try {
			String text = new String(Files.readAllBytes(js), StandardCharsets.UTF_8);
			java.util.regex.Matcher export = java.util.regex.Pattern.compile("SteamLogo:\\(\\)=>([A-Za-z_$][\\w$]*)").matcher(text);
			if (!export.find()) return;
			String fn = "function " + export.group(1) + "(";
			int start = text.indexOf(fn, export.end());
			if (start < 0) start = text.indexOf(fn);
			if (start < 0) return;
			int end = text.indexOf("function ", start + fn.length());
			String body = text.substring(start, end < 0 ? Math.min(text.length(), start + 5000) : end);
			if (!body.contains("viewBox:\"0 0 36 36\"")) return;
			java.util.List<java.awt.geom.Path2D.Float> paths = new java.util.ArrayList<>();
			java.util.regex.Matcher d = java.util.regex.Pattern.compile("d:\"([^\"]+)\"").matcher(body);
			while (d.find()) paths.add(SvgPath.parse(d.group(1)));
			if (!paths.isEmpty()) {
				logo = java.util.List.copyOf(paths);
				logoSource = "Steam " + js;
			}
		} catch (Exception e) {
			UnlockedClient.LOGGER.warn("Could not read the Steam logo", e);
		}
	}

	private static Optional<Path> findSteamCss() {
		Optional<Path> sound = SteamSoundLocator.find("desktop_toast_default.wav");
		if (sound.isPresent()) {
			// <steam>/steamui/sounds/x.wav -> <steam>/steamui/css/sp.css
			Path css = sound.get().getParent().getParent().resolve("css").resolve("sp.css");
			if (Files.isRegularFile(css)) return Optional.of(css);
		}
		File fallback = new File("C:\\Program Files (x86)\\Steam\\steamui\\css\\sp.css");
		return fallback.isFile() ? Optional.of(fallback.toPath()) : Optional.empty();
	}
}
