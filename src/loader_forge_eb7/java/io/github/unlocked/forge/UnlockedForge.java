package io.github.unlocked.forge;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.compat.HudEditorScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge 56+ entry point. Client only; the mod list "Config" button opens the HUD editor. */
@Mod(UnlockedClient.MOD_ID)
public final class UnlockedForge {
	public UnlockedForge() {
		if (FMLEnvironment.dist != Dist.CLIENT) return;
		UnlockedClient.init();
		MinecraftForge.registerConfigScreen(parent -> new HudEditorScreen(parent));
	}
}
