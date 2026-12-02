package io.github.unlocked.popup;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.UnlockedCommands;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * Development only (-Dunlocked.smoke=true): on the title screen, shows a normal and a rare popup,
 * saves a screenshot and closes the game. Lets every loader and Minecraft version be checked
 * end to end without anyone at the keyboard.
 */
public final class SmokeTest {
	public static final boolean ENABLED = Boolean.getBoolean("unlocked.smoke");
	private static int ticks;

	private SmokeTest() {
	}

	/** -Dunlocked.smokeWorld=true: create a world, earn real advancements in it, screenshot, quit. */
	public static final boolean WORLD = Boolean.getBoolean("unlocked.smokeWorld");
	private static int stage;
	private static int worldTicks;

	public static void tick(Minecraft mc) {
		if (ENABLED && WORLD) {
			tickWorld(mc);
			return;
		}
		// Start counting once a screen (the title screen) is up, after the loading overlay.
		Object screen = ENABLED ? currentScreen(mc) : null;
		// Wait out the resource-loading overlay too: item textures are not ready under it.
		if (screen == null || currentOverlay(mc) != null) return;
		ticks++;
		if (ticks == 50) {
			// A loader warning or error screen here means the mod did not load cleanly.
			UnlockedClient.LOGGER.info("Unlocked! smoke test: screen = " + screen.getClass().getName());
		} else if (ticks == 60) {
			UnlockedCommands.test(false, c -> { });
			UnlockedCommands.test(true, c -> { });
			UnlockedClient.LOGGER.info("Unlocked! smoke test: popups shown");
		} else if (ticks == 90) {
			screenshot(mc);
		} else if (ticks == 110) {
			UnlockedClient.LOGGER.info("Unlocked! smoke test: done");
			mc.stop();
		}
	}

	private static void tickWorld(Minecraft mc) {
		Object screen = currentScreen(mc);
		switch (stage) {
			case 0 -> {
				// Title screen up and loading done: open the Create World screen.
				if (screen == null || currentOverlay(mc) != null || ++worldTicks < 40) return;
				try {
					Class<?> cws = Class.forName("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen");
					for (Method m : cws.getMethods()) {
						if (!m.getName().equals("openFresh") || m.getParameterCount() != 2) continue;
						Object back = m.getParameterTypes()[1] == Runnable.class ? (Runnable) () -> { } : screen;
						m.invoke(null, mc, back);
						break;
					}
					UnlockedClient.LOGGER.info("Unlocked! smoke test: opening Create World");
				} catch (Throwable t) {
					UnlockedClient.LOGGER.warn("Unlocked! smoke test: could not open Create World", t);
					mc.stop();
				}
				stage = 1;
				worldTicks = 0;
			}
			case 1 -> {
				// Press "Create New World" once its screen is up.
				if (screen == null || !screen.getClass().getSimpleName().equals("CreateWorldScreen")) return;
				if (++worldTicks < 20) return;
				try {
					Method create = screen.getClass().getDeclaredMethod("onCreate");
					create.setAccessible(true);
					create.invoke(screen);
					UnlockedClient.LOGGER.info("Unlocked! smoke test: creating world");
				} catch (Throwable t) {
					UnlockedClient.LOGGER.warn("Unlocked! smoke test: could not create world", t);
					mc.stop();
				}
				stage = 2;
				worldTicks = 0;
			}
			case 2 -> {
				// In the world: grant real advancements through the integrated server.
				if (mc.level == null || mc.player == null || screen != null || mc.getSingleplayerServer() == null) return;
				if (++worldTicks < 100) return;
				var server = mc.getSingleplayerServer();
				server.execute(() -> {
					server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
						"advancement grant @a only minecraft:story/mine_diamond");
					server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
						"advancement grant @a only minecraft:adventure/adventuring_time");
				});
				UnlockedClient.LOGGER.info("Unlocked! smoke test: advancements granted in world");
				stage = 3;
				worldTicks = 0;
			}
			case 3 -> {
				worldTicks++;
				if (worldTicks == 40) {
					screenshot(mc);
				} else if (worldTicks == 60) {
					UnlockedClient.LOGGER.info("Unlocked! smoke test: done");
					mc.stop();
				}
			}
			default -> { }
		}
	}

	/** Screenshot.grab changed signature across versions, so it is looked up by reflection. */
	private static void screenshot(Minecraft mc) {
		try {
			Class<?> shot = Class.forName("net.minecraft.client.Screenshot");
			// 26.3+: Minecraft no longer exposes its render target, but has the F2-key overload.
			try {
				shot.getMethod("grab", Minecraft.class, boolean.class).invoke(null, mc, false);
				UnlockedClient.LOGGER.info("Unlocked! smoke test: screenshot saved");
				return;
			} catch (NoSuchMethodException ignored) {
				// older versions: grab with an explicit render target below
			}
			Object target = call(mc, "getMainRenderTarget", "mainRenderTarget");
			// Renamed across versions: fall back to whichever Minecraft getter returns a render target.
			for (Method m : Minecraft.class.getMethods()) {
				if (target != null) break;
				if (m.getParameterCount() == 0 && m.getReturnType().getSimpleName().endsWith("RenderTarget")) {
					target = m.invoke(mc);
				}
			}
			for (Method m : shot.getMethods()) {
				if (!m.getName().equals("grab") && !m.getName().equals("method_1659") && !m.getName().equals("m_92289_")) continue;
				Class<?>[] p = m.getParameterTypes();
				java.util.function.Consumer<Object> done = c -> UnlockedClient.LOGGER.info("Unlocked! smoke test: screenshot saved");
				if (p.length == 3 && p[0] == java.io.File.class) {
					m.invoke(null, mc.gameDirectory, target, done);
					return;
				}
				if (p.length == 4 && p[0] == java.io.File.class && p[1] == String.class) {
					m.invoke(null, mc.gameDirectory, "unlocked-smoke.png", target, done);
					return;
				}
			}
			for (Method m : shot.getMethods()) {
				if (m.getName().equals("grab")) UnlockedClient.LOGGER.warn("Unlocked! smoke test: unknown grab overload {}", m);
			}
		} catch (Throwable t) {
			UnlockedClient.LOGGER.warn("Unlocked! smoke test: screenshot failed", t);
		}
	}

	/** Minecraft.screen moved to Minecraft.gui in 26.2, so the dev test looks it up either way. */
	private static Object currentScreen(Minecraft mc) {
		try {
			return Minecraft.class.getField("screen").get(mc);
		} catch (ReflectiveOperationException e) {
			try {
				Object gui = Minecraft.class.getField("gui").get(mc);
				return call(gui, "screen", "getScreen");
			} catch (ReflectiveOperationException e2) {
				return null;
			}
		}
	}

	/** The loading overlay moved to Minecraft.gui alongside the screen in 26.2. */
	private static Object currentOverlay(Minecraft mc) {
		Object o = call(mc, "getOverlay");
		if (o != null) return o;
		try {
			return call(Minecraft.class.getField("gui").get(mc), "overlay", "getOverlay");
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	private static Object call(Object target, String... names) {
		for (String n : names) {
			try {
				return target.getClass().getMethod(n).invoke(target);
			} catch (ReflectiveOperationException ignored) {
				// try the next name
			}
		}
		return null;
	}
}
