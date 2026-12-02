package io.github.unlocked.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.github.unlocked.compat.HudEditorScreen;

/** Opens the HUD editor from the Mod Menu "Configure" button. Only loaded when Mod Menu is installed. */
public final class ModMenuEntry implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return HudEditorScreen::new;
	}
}
