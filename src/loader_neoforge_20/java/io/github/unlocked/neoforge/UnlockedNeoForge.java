package io.github.unlocked.neoforge;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.compat.HudEditorScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.ConfigScreenHandler;

/** NeoForge 20.2 - 20.4 entry point. Client only; the mod list "Config" button opens the HUD editor. */
@Mod(UnlockedClient.MOD_ID)
public final class UnlockedNeoForge {
	public UnlockedNeoForge() {
		if (FMLEnvironment.dist != Dist.CLIENT) return;
		UnlockedClient.init();
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
			() -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new HudEditorScreen(parent)));
	}
}
