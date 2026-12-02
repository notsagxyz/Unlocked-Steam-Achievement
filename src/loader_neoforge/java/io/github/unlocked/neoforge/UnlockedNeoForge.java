package io.github.unlocked.neoforge;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.compat.HudEditorScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** NeoForge entry point (client only). The "Config" button in the mod list opens the HUD editor. */
@Mod(value = UnlockedClient.MOD_ID, dist = Dist.CLIENT)
public final class UnlockedNeoForge {
	public UnlockedNeoForge(ModContainer container) {
		UnlockedClient.init();
		container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new HudEditorScreen(parent));
	}
}
