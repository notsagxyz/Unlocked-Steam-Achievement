package io.github.unlocked;

import io.github.unlocked.compat.CommandRegistrar;
import io.github.unlocked.compat.HudEditorScreen;
import io.github.unlocked.compat.McCompat;
import io.github.unlocked.popup.HudEditor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.sound.PopupSound;
import io.github.unlocked.steam.SteamAssets;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class UnlockedClient implements ClientModInitializer {
	public static final String MOD_ID = "unlocked";
	public static final Logger LOGGER = LoggerFactory.getLogger("Unlocked!");

	@Override
	public void onInitializeClient() {
		UnlockedConfig.load();
		PopupSound.reload();
		Thread assets = new Thread(SteamAssets::reload, "Unlocked assets");
		assets.setDaemon(true);
		assets.start();
		CommandRegistrar.register();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> HudEditor.tick(mc,
			() -> McCompat.openScreen(new HudEditorScreen(null))));
	}
}
