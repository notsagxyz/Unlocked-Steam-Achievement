package io.github.unlocked;

import io.github.unlocked.compat.CommandRegistrar;
import io.github.unlocked.compat.HudEditorScreen;
import io.github.unlocked.compat.McCompat;
import io.github.unlocked.compat.Platform;
import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.popup.HudEditor;
import io.github.unlocked.popup.SmokeTest;
import io.github.unlocked.sound.PopupSound;
import io.github.unlocked.steam.SteamAssets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader-independent start-up, called by each loader's entry point (Fabric, Forge, NeoForge). */
public final class UnlockedClient {
	public static final String MOD_ID = "unlocked";
	public static final Logger LOGGER = LoggerFactory.getLogger("Unlocked!");

	private UnlockedClient() {
	}

	public static void init() {
		UnlockedConfig.load();
		PopupSound.reload();
		Thread assets = new Thread(SteamAssets::reload, "Unlocked assets");
		assets.setDaemon(true);
		assets.start();
		CommandRegistrar.register();
		Platform.onClientTick(mc -> HudEditor.tick(mc, () -> McCompat.openScreen(new HudEditorScreen(null))));
		if (SmokeTest.ENABLED) Platform.onClientTick(SmokeTest::tick);
		LOGGER.info("Unlocked! loaded on {}", Platform.name());
	}
}
