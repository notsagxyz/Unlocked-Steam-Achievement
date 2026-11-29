package io.github.unlocked;

import io.github.unlocked.compat.McCompat;
import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.mixin.AdvancementToastAccessor;
import io.github.unlocked.popup.Popup;
import io.github.unlocked.popup.PopupManager;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;

/** Called from the per-version mixins. */
public final class UnlockedHooks {
	private UnlockedHooks() {
	}

	/** @return true when the vanilla toast should be dropped because we show our own popup. */
	public static boolean onToast(Toast toast) {
		UnlockedConfig cfg = UnlockedConfig.get();
		if (!cfg.enabled || !(toast instanceof AdvancementToast advancementToast)) {
			return false;
		}
		Popup popup = McCompat.fromAdvancement(((AdvancementToastAccessor) advancementToast).unlocked$getAdvancement());
		if (popup == null) {
			return false;
		}
		PopupManager.push(popup);
		return cfg.replaceVanillaToasts;
	}
}
