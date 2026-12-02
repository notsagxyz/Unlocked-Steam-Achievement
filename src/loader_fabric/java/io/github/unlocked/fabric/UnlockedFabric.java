package io.github.unlocked.fabric;

import io.github.unlocked.UnlockedClient;
import net.fabricmc.api.ClientModInitializer;

public final class UnlockedFabric implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		UnlockedClient.init();
	}
}
