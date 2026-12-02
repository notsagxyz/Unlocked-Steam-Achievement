package io.github.unlocked.compat;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;

/** The few things that differ between mod loaders: NeoForge 20.2 - 20.4 (Minecraft 1.20.2 - 1.20.4). */
public final class Platform {
	private Platform() {
	}

	public static String name() {
		return "NeoForge";
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static boolean isDev() {
		return !FMLEnvironment.production;
	}

	public static void onClientTick(Consumer<Minecraft> listener) {
		NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
			if (e.phase == TickEvent.Phase.END) listener.accept(Minecraft.getInstance());
		});
	}
}
