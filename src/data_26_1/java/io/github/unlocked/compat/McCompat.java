package io.github.unlocked.compat;

import io.github.unlocked.popup.Popup;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.Minecraft;

/** Minecraft 26.1: DisplayInfo getters, ItemStackTemplate icon. */
public final class McCompat {
	private McCompat() {
	}

	public static Popup fromAdvancement(AdvancementHolder holder) {
		if (holder == null) return null;
		return holder.value().display()
			.map(d -> new Popup(d.getTitle(), d.getDescription(), () -> d.getIcon().create(), d.getType() == AdvancementType.CHALLENGE))
			.orElse(null);
	}

	public static boolean hudHidden() {
		return Minecraft.getInstance().options.hideGui;
	}

	public static void openScreen(net.minecraft.client.gui.screens.Screen screen) {
		Minecraft.getInstance().setScreen(screen);
	}
}
