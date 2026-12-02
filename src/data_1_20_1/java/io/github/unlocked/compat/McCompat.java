package io.github.unlocked.compat;

import io.github.unlocked.popup.Popup;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.FrameType;
import net.minecraft.client.Minecraft;

/** Minecraft 1.20 - 1.20.1: Advancement (no holder), FrameType. */
public final class McCompat {
	private McCompat() {
	}

	public static Popup fromAdvancement(Advancement advancement) {
		if (advancement == null) return null;
		DisplayInfo d = advancement.getDisplay();
		if (d == null) return null;
		return new Popup(d.getTitle(), d.getDescription(), () -> d.getIcon().copy(), d.getFrame() == FrameType.CHALLENGE);
	}

	public static boolean hudHidden() {
		return Minecraft.getInstance().options.hideGui;
	}

	public static void openScreen(net.minecraft.client.gui.screens.Screen screen) {
		Minecraft.getInstance().setScreen(screen);
	}
}
