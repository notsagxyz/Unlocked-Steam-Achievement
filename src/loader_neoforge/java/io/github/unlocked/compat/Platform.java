package io.github.unlocked.compat;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The few things that differ between mod loaders: NeoForge 21+. */
public final class Platform {
	private Platform() {
	}

	public static String name() {
		return "NeoForge";
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	/** FMLEnvironment.production became isProduction() in NeoForge 21.9; look it up either way. */
	public static boolean isDev() {
		try {
			return !(boolean) FMLEnvironment.class.getMethod("isProduction").invoke(null);
		} catch (ReflectiveOperationException e) {
			try {
				return !FMLEnvironment.class.getField("production").getBoolean(null);
			} catch (ReflectiveOperationException e2) {
				return false;
			}
		}
	}

	public static void onClientTick(Consumer<Minecraft> listener) {
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> listener.accept(Minecraft.getInstance()));
	}
}
