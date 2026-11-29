package io.github.unlocked.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.unlocked.UnlockedClient;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

/** Plain JSON config stored in config/unlocked.json. Every field has a safe default. */
public final class UnlockedConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static UnlockedConfig instance = new UnlockedConfig();

	/** Master switch for the whole mod. */
	public boolean enabled = true;
	/** Replace the vanilla advancement toast (top right) with the Unlocked! popup. */
	public boolean replaceVanillaToasts = true;
	/**
	 * Where the toasts sit, as a fraction of the free space: 0 = left/top edge, 1 = right/bottom
	 * edge. 1,1 is the Steam default, flush to the bottom right corner. Set by dragging in the
	 * HUD editor (Mod Menu or /unlocked config). Toasts stack upwards in the lower half of the
	 * screen and downwards in the upper half.
	 */
	public float anchorX = 1.0F;
	public float anchorY = 1.0F;
	/**
	 * Where new toasts slide in from: AUTO (the nearest screen edge; in a corner this is Steam's
	 * own behaviour), BOTTOM, TOP, LEFT or RIGHT.
	 */
	public String slideFrom = "AUTO";
	/** Background art: STEAM_LOGO (like Steam), ITEM_ICON (the advancement item) or NONE. */
	public String background = "STEAM_LOGO";
	/** Size multiplier. 1.0 = the exact pixel size of a Steam toast on a 1080p screen. */
	public float scale = 1.0F;
	/** How long each popup stays fully visible, in seconds. */
	public float displaySeconds = 5.0F;
	/** Maximum number of popups on screen at once; the rest wait in a queue. */
	public int maxVisible = 3;
	/** Show the advancement description under its title. */
	public boolean showDescription = true;
	/** Challenge advancements get the golden "rare achievement" look. */
	public boolean rareEffects = true;
	/** Folder with Motiva Sans .ttf/.otf files. Empty = config/unlocked/fonts. */
	public String fontFolder = "";

	/** Play a sound when a popup appears. */
	public boolean playSound = true;
	/** Look for a local Steam install and use its notification sound (never bundled). */
	public boolean useSteamSound = true;
	/** File inside the steamui/sounds folder of Steam, for example "deck_ui_achievement_toast.wav". */
	public String steamSoundFile = "desktop_toast_default.wav";
	/** Absolute path to any .wav file. Takes priority over everything else when set. */
	public String customSoundPath = "";
	/** 0.0 - 1.0, multiplied by the Minecraft master volume. */
	public float volume = 0.8F;

	public static UnlockedConfig get() {
		return instance;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("unlocked.json");
	}

	public static void load() {
		Path file = path();
		UnlockedConfig loaded = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, UnlockedConfig.class);
			} catch (Exception e) {
				UnlockedClient.LOGGER.warn("Could not read {}, using defaults", file, e);
			}
		}
		instance = loaded == null ? new UnlockedConfig() : loaded;
		instance.sanitize();
		save();
	}

	public static void save() {
		try {
			Files.createDirectories(path().getParent());
			try (Writer writer = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			UnlockedClient.LOGGER.warn("Could not save config", e);
		}
	}

	private void sanitize() {
		scale = clamp(scale, 0.4F, 4.0F);
		displaySeconds = clamp(displaySeconds, 1.0F, 30.0F);
		volume = clamp(volume, 0.0F, 1.0F);
		anchorX = clamp(anchorX, 0.0F, 1.0F);
		anchorY = clamp(anchorY, 0.0F, 1.0F);
		maxVisible = Math.max(1, Math.min(6, maxVisible));
		slideFrom = slideFrom == null ? "AUTO" : slideFrom.toUpperCase(Locale.ROOT);
		if (!java.util.Set.of("AUTO", "BOTTOM", "TOP", "LEFT", "RIGHT").contains(slideFrom)) slideFrom = "AUTO";
		background = background == null ? "STEAM_LOGO" : background.toUpperCase(Locale.ROOT);
		if (!background.equals("STEAM_LOGO") && !background.equals("ITEM_ICON") && !background.equals("NONE")) {
			background = "STEAM_LOGO";
		}
		if (steamSoundFile == null || steamSoundFile.isBlank()) steamSoundFile = "desktop_toast_default.wav";
		if (customSoundPath == null) customSoundPath = "";
		if (fontFolder == null) fontFolder = "";
	}

	/** Toasts stack upwards when anchored in the lower half of the screen, like Steam. */
	public boolean stacksUp() {
		return anchorY >= 0.5F;
	}

	/**
	 * The slide direction actually used. AUTO comes in from the nearest screen edge: in a corner
	 * that is Steam's own behaviour (from below at the bottom, from above at the top); against
	 * the left or right side, away from the corners, it comes in from that side.
	 */
	public String effectiveSlide() {
		if (!slideFrom.equals("AUTO")) return slideFrom;
		float vertical = Math.min(anchorY, 1F - anchorY);
		float horizontal = Math.min(anchorX, 1F - anchorX);
		if (horizontal < vertical) return anchorX < 0.5F ? "LEFT" : "RIGHT";
		return stacksUp() ? "BOTTOM" : "TOP";
	}

	private static float clamp(float v, float min, float max) {
		return Float.isNaN(v) ? min : Math.max(min, Math.min(max, v));
	}
}
