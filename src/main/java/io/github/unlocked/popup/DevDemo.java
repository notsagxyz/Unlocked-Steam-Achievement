package io.github.unlocked.popup;

import io.github.unlocked.UnlockedCommands;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Development only: with -Dunlocked.devDemo=true the demo plays by itself a few seconds after
 * the game window opens (and again every 12 s), so screenshots and recordings need no typing.
 */
final class DevDemo {
	private static final boolean ENABLED = Boolean.getBoolean("unlocked.devDemo")
		&& FabricLoader.getInstance().isDevelopmentEnvironment();
	private static long next = -1L;

	private DevDemo() {
	}

	static void maybeRun(long now) {
		// Only inside a world: item icons need the game registries.
		if (!ENABLED || net.minecraft.client.Minecraft.getInstance().level == null) {
			next = -1L;
			return;
		}
		if (next < 0) next = now + 3000L;
		if (now >= next) {
			next = now + 12000L;
			UnlockedCommands.demo(c -> { });
		}
	}
}
