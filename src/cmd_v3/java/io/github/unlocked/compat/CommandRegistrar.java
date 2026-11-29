package io.github.unlocked.compat;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.unlocked.UnlockedCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/** Fabric API for 26.x: ClientCommands. /unlocked and /steam both open the HUD editor; subcommands are the same. */
public final class CommandRegistrar {
	private CommandRegistrar() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
			dispatcher.register(tree("unlocked"));
			dispatcher.register(tree("steam"));
		});
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> tree(String name) {
		return ClientCommands.literal(name)
			.executes(c -> UnlockedCommands.config(c.getSource()::sendFeedback))
			.then(ClientCommands.literal("config")
				.executes(c -> UnlockedCommands.config(c.getSource()::sendFeedback)))
			.then(ClientCommands.literal("test")
				.executes(c -> UnlockedCommands.test(false, c.getSource()::sendFeedback))
				.then(ClientCommands.literal("rare")
					.executes(c -> UnlockedCommands.test(true, c.getSource()::sendFeedback))))
			.then(ClientCommands.literal("demo")
				.executes(c -> UnlockedCommands.demo(c.getSource()::sendFeedback)))
			.then(ClientCommands.literal("showcase")
				.executes(c -> UnlockedCommands.showcase(c.getSource()::sendFeedback)))
			.then(ClientCommands.literal("reload")
				.executes(c -> UnlockedCommands.reload(c.getSource()::sendFeedback)))
			.then(ClientCommands.literal("sound")
				.executes(c -> UnlockedCommands.sound(c.getSource()::sendFeedback)));
	}
}
