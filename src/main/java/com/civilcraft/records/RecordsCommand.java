package com.civilcraft.records;

import com.civilcraft.core.Perms;
import com.civilcraft.core.player.Profiles;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class RecordsCommand {
	private RecordsCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			dispatcher.register(Commands.literal("records").executes(context -> {
				RecordsMenu.open(context.getSource().getPlayerOrException());
				return 1;
			}));
			dispatcher.register(Commands.literal("cca").then(Commands.literal("records").requires(Perms.admin())
				.then(Commands.literal("give")
					.then(Commands.argument("player", EntityArgument.player())
						.then(Commands.argument("id", StringArgument.word())
							.suggests(SuggestionProviders.serverOnly((server, context, builder) -> {
								List<String> ids = new ArrayList<>(List.of("all"));
								Records.catalog().all().forEach(doc -> ids.add(doc.id()));
								return SuggestionContext.suggest(ids, builder);
							}))
							.executes(RecordsCommand::give))))
				.then(Commands.literal("reset")
					.then(Commands.argument("player", EntityArgument.player()).executes(RecordsCommand::reset)))));
		});
	}

	private static int give(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		String id = StringArgument.getString(context, "id");
		List<Doc> docs = id.equals("all") ? Records.catalog().all() : new ArrayList<>();
		if (!id.equals("all")) {
			Doc doc = Records.catalog().get(id);
			if (doc == null) {
				context.getSource().sendFailure(Component.literal("No record called " + id + "."));
				return 0;
			}
			docs.add(doc);
		}
		int given = 0;
		for (Doc doc : docs) {
			if (Records.give(player, doc)) {
				given++;
			}
		}
		int count = given;
		context.getSource().sendSuccess(() -> Component.literal("Gave " + count + " record(s) to " + player.getPlainTextName() + "."), true);
		return given;
	}

	private static int reset(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		RecordData data = Records.data(player);
		data.found.clear();
		data.fired.clear();
		data.deaths = 0;
		data.farTrip = false;
		Profiles.of(player).markDirty();
		context.getSource().sendSuccess(() -> Component.literal("Cleared the records of " + player.getPlainTextName() + "."), true);
		return 1;
	}
}
