package io.github.unlocked.compat;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.unlocked.UnlockedCommands;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;

/** Forge client commands: /unlocked and /steam both open the HUD editor; subcommands are the same. */
public final class CommandRegistrar {
	private CommandRegistrar() {
	}

	public static void register() {
		MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> {
			e.getDispatcher().register(tree("unlocked"));
			e.getDispatcher().register(tree("steam"));
		});
	}

	private static Consumer<Component> out(CommandContext<CommandSourceStack> c) {
		return msg -> c.getSource().sendSuccess(() -> msg, false);
	}

	private static LiteralArgumentBuilder<CommandSourceStack> tree(String name) {
		return Commands.literal(name)
			.executes(c -> UnlockedCommands.config(out(c)))
			.then(Commands.literal("config").executes(c -> UnlockedCommands.config(out(c))))
			.then(Commands.literal("test")
				.executes(c -> UnlockedCommands.test(false, out(c)))
				.then(Commands.literal("rare").executes(c -> UnlockedCommands.test(true, out(c)))))
			.then(Commands.literal("demo").executes(c -> UnlockedCommands.demo(out(c))))
			.then(Commands.literal("showcase").executes(c -> UnlockedCommands.showcase(out(c))))
			.then(Commands.literal("reload").executes(c -> UnlockedCommands.reload(out(c))))
			.then(Commands.literal("sound").executes(c -> UnlockedCommands.sound(out(c))));
	}
}
