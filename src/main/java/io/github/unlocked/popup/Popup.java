package io.github.unlocked.popup;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * One achievement toast. Timing follows the Steam client's desktop toast manager: a linear
 * 300 ms entering state (K = 300), the display time, then a linear 300 ms leaving state (V = 300).
 */
public final class Popup {
	public static final long ENTER_MS = 300L;
	public static final long EXIT_MS = 300L;

	public final Component title;
	public final Component description;
	private final Supplier<ItemStack> iconFactory;
	private ItemStack icon;
	public final boolean rare;
	/** Background art for this toast only (STEAM_LOGO, ITEM_ICON, NONE); null = the config. */
	public String background;

	private ToastGraphics graphics;
	long notBefore;
	long shownAt = -1L;

	public Popup(Component title, Component description, Supplier<ItemStack> icon, boolean rare) {
		this.title = title;
		this.description = description;
		this.iconFactory = icon;
		this.rare = rare;
	}

	/**
	 * The icon is created lazily on the render thread: on 26.x item stacks cannot be built
	 * before a world has loaded, and a broken icon must never take the game down.
	 */
	public ItemStack icon() {
		if (icon == null) {
			try {
				icon = iconFactory.get();
			} catch (RuntimeException e) {
				io.github.unlocked.UnlockedClient.LOGGER.debug("Unlocked! could not build popup icon", e);
				icon = ItemStack.EMPTY;
			}
			if (icon == null) icon = ItemStack.EMPTY;
		}
		return icon;
	}

	ToastGraphics graphics() {
		if (graphics == null) graphics = new ToastGraphics();
		return graphics;
	}

	void dispose() {
		if (graphics != null) graphics.release();
		graphics = null;
	}

	long lifetime(long displayMs) {
		return ENTER_MS + displayMs + EXIT_MS;
	}

	/**
	 * Steam's flPercentDone: (now - start) / K while entering, 1 while shown,
	 * 1 - (now - start) / V while leaving. Linear, no easing.
	 */
	float percentDone(long now, long displayMs) {
		long t = now - shownAt;
		if (t < ENTER_MS) {
			return Math.max(0F, t / (float) ENTER_MS);
		}
		if (t < ENTER_MS + displayMs) {
			return 1F;
		}
		return Math.max(0F, 1F - (t - ENTER_MS - displayMs) / (float) EXIT_MS);
	}

	/** True while entering or leaving: those toasts only take ceil(height * percent). */
	boolean animating(long now, long displayMs) {
		long t = now - shownAt;
		return t < ENTER_MS || t >= ENTER_MS + displayMs;
	}

	/** Fraction of the display time still left, for the optional progress bar. */
	float remaining(long now, long displayMs) {
		long t = now - shownAt - ENTER_MS;
		if (t <= 0) return 1F;
		return Math.max(0F, 1F - t / (float) displayMs);
	}

	long age(long now) {
		return now - shownAt;
	}
}
