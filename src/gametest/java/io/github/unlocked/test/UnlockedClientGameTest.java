package io.github.unlocked.test;

import io.github.unlocked.UnlockedCommands;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * End to end check in a real world: grant vanilla advancements through the server, so the
 * popup goes through the same path as normal play, then save screenshots of the result.
 * Run with: gradlew :26.3:runClientGameTest (screenshots land in the run folder).
 */
public final class UnlockedClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			waitMs(context, 2500);

			world.getServer().runCommand("advancement grant @a only minecraft:story/mine_stone");
			waitMs(context, 200);
			context.takeScreenshot("unlocked-1-sliding-in");
			waitMs(context, 900);
			context.takeScreenshot("unlocked-2-normal");

			world.getServer().runCommand("advancement grant @a only minecraft:adventure/adventuring_time");
			waitMs(context, 1200);
			context.takeScreenshot("unlocked-3-rare-stacked");

			waitMs(context, 8000);
			context.runOnClient(client -> UnlockedCommands.demo(message -> { }));
			waitMs(context, 3600);
			context.takeScreenshot("unlocked-4-demo");

			// Item icon background instead of the Steam logo.
			waitMs(context, 6500);
			context.runOnClient(client -> {
				io.github.unlocked.config.UnlockedConfig.get().background = "ITEM_ICON";
				UnlockedCommands.demo(message -> { });
			});
			waitMs(context, 3600);
			context.takeScreenshot("unlocked-5-item-background");

			// Anchored at the top right: Steam slides these in from above.
			waitMs(context, 6500);
			context.runOnClient(client -> {
				io.github.unlocked.config.UnlockedConfig.get().anchorY = 0F;
				UnlockedCommands.test(false, message -> { });
			});
			waitMs(context, 1500);
			context.runOnClient(client -> UnlockedCommands.test(true, message -> { }));
			waitMs(context, 230);
			context.takeScreenshot("unlocked-5b-top-entering");
			waitMs(context, 6500);
			context.runOnClient(client -> io.github.unlocked.config.UnlockedConfig.get().anchorY = 1F);

			// The HUD editor.
			context.runOnClient(client -> {
				io.github.unlocked.config.UnlockedConfig.get().background = "STEAM_LOGO";
				io.github.unlocked.compat.McCompat.openScreen(new io.github.unlocked.compat.HudEditorScreen(null));
			});
			waitMs(context, 1500);
			context.takeScreenshot("unlocked-6-editor");

			// Drag the preview with the mouse, like a player would.
			var cfg = io.github.unlocked.config.UnlockedConfig.get();
			System.out.println("[drag-test] before anchor=" + cfg.anchorX + "," + cfg.anchorY);
			context.getInput().setCursorPos(900, 700); // empty space, not on the toasts
			context.waitTicks(2);
			// Button 1: swapped mouse buttons must work too (that was a real bug).
			context.getInput().holdMouse(1);
			context.waitTicks(2);
			for (int i = 0; i < 20; i++) {
				context.getInput().moveCursor(-30, -20);
				context.waitTick();
			}
			context.takeScreenshot("unlocked-6b-dragging");
			context.getInput().releaseMouse(1);
			context.waitTicks(2);
			System.out.println("[drag-test] after anchor=" + cfg.anchorX + "," + cfg.anchorY);
			context.takeScreenshot("unlocked-7-dragged");

			context.runOnClient(client -> io.github.unlocked.compat.McCompat.openScreen(null));
			cfg.anchorX = 1F;
			cfg.anchorY = 1F;
			context.runOnClient(client -> UnlockedCommands.showcase(message -> { }));
			waitMs(context, 4200);
			context.takeScreenshot("unlocked-8-showcase-logo");
			waitMs(context, 7800);
			context.takeScreenshot("unlocked-9-showcase-item");
			waitMs(context, 8000);
			context.takeScreenshot("unlocked-10-showcase-none");
			waitMs(context, 7000);
			context.runOnClient(client -> io.github.unlocked.compat.McCompat.openScreen(new io.github.unlocked.compat.HudEditorScreen(null)));
			context.waitTicks(5);

			for (int[] size : new int[][] {{854, 480}, {1366, 768}}) {
				context.getInput().resizeWindow(size[0], size[1]);
				context.waitTicks(5);
				cfg.anchorX = 1F;
				cfg.anchorY = 1F;
				context.waitTicks(2);
				double[] center = context.computeOnClient(client -> {
					var f = io.github.unlocked.popup.PopupRenderer.frame();
					float x = io.github.unlocked.popup.PopupRenderer.baseX(f, cfg) + 141F;
					float y = io.github.unlocked.popup.PopupRenderer.baseY(f, cfg) + 35F;
					System.out.println("[drag-test] " + size[0] + "x" + size[1] + " fb=" + client.getWindow().getWidth() + "x"
						+ client.getWindow().getHeight() + " gui=" + client.getWindow().getGuiScale() + " k=" + f.k
						+ " screen=" + client.getWindow().getScreenWidth() + "x" + client.getWindow().getScreenHeight());
					return new double[] {x * f.k, y * f.k};
				});
				context.getInput().setCursorPos(center[0], center[1]);
				context.waitTicks(2);
				context.getInput().holdMouse(0);
				context.waitTicks(2);
				for (int i = 0; i < 10; i++) {
					context.getInput().moveCursor(-15, -10);
					context.waitTick();
				}
				context.getInput().releaseMouse(0);
				context.waitTicks(2);
				System.out.println("[drag-test] " + size[0] + "x" + size[1] + " after anchor=" + cfg.anchorX + "," + cfg.anchorY);
			}
			context.runOnClient(client -> io.github.unlocked.compat.McCompat.openScreen(null));
		}
	}

	/** Our animation runs on the wall clock, so wait in real time while ticks keep going. */
	private static void waitMs(ClientGameTestContext context, long ms) {
		long end = System.currentTimeMillis() + ms;
		context.waitFor(client -> System.currentTimeMillis() >= end, ClientGameTestContext.NO_TIMEOUT);
	}
}
