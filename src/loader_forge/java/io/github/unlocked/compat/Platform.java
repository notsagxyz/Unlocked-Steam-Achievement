package io.github.unlocked.compat;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The few things that differ between mod loaders: Forge 47 - 55 (Minecraft 1.20.1 - 1.21.5). */
public final class Platform {
	private Platform() {
	}

	public static String name() {
		return "Forge";
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static boolean isDev() {
		return !FMLEnvironment.production;
	}

	public static void onClientTick(Consumer<Minecraft> listener) {
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
			if (e.phase == TickEvent.Phase.END) listener.accept(Minecraft.getInstance());
		});
	}
}
