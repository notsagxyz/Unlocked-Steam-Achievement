package io.github.unlocked.compat;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** The few things that differ between mod loaders: Fabric. */
public final class Platform {
	private Platform() {
	}

	public static String name() {
		return "Fabric";
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	public static boolean isDev() {
		return FabricLoader.getInstance().isDevelopmentEnvironment();
	}

	public static void onClientTick(Consumer<Minecraft> listener) {
		ClientTickEvents.END_CLIENT_TICK.register(listener::accept);
	}
}
