package com.civilcraft.skills;

import com.civilcraft.core.Perms;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Arrays;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /skills} and {@code /cca skills set|add <player> <skill> <value>}. */
final class SkillCommands {
	private SkillCommands() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("skills").executes(context -> {
			SkillsMenu.open(context.getSource().getPlayerOrException());
			return 1;
		}));
		dispatcher.register(Commands.literal("cca").then(Commands.literal("skills").requires(Perms.admin())
			.then(Commands.literal("set").then(target(true)))
			.then(Commands.literal("add").then(target(false)))));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, ?> target(boolean setLevel) {
		return Commands.argument("player", EntityArgument.player())
			.then(Commands.argument("skill", StringArgument.word())
				.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(Arrays.stream(Skill.values()).map(skill -> skill.id), builder)))
				.then(Commands.argument("value", DoubleArgument.doubleArg(0)).executes(context ->
					change(context.getSource(), setLevel, EntityArgument.getPlayer(context, "player"),
						StringArgument.getString(context, "skill"), DoubleArgument.getDouble(context, "value")))));
	}

	/** {@code set} moves the skill to a level, {@code add} gives XP. */
	private static int change(CommandSourceStack source, boolean setLevel, ServerPlayer player, String skillId, double value) {
		Skill skill = Skill.byId(skillId);
		if (skill == null) {
			source.sendFailure(Component.literal("Unknown skill '" + skillId + "'. Use one of combat, mining, farming, foraging, fishing, alchemy, enchanting."));
			return 0;
		}
		if (setLevel) {
			Skills.setLevel(player, skill, (int) value);
			source.sendSuccess(() -> Component.literal(player.getPlainTextName() + " is now " + skill.displayName + " level " + Skills.level(player, skill)), true);
		} else {
			Skills.giveXp(player, skill, value);
			source.sendSuccess(() -> Component.literal("Gave " + player.getPlainTextName() + " " + (long) value + " " + skill.displayName + " XP"), true);
		}
		return 1;
	}
}
