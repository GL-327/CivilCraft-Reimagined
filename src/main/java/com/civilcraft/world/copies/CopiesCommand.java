package com.civilcraft.world.copies;

import com.civilcraft.core.Perms;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /cca copy}: go to one, open or close it to yourself, jump to its boss's place or a structure, start the boss, mend its
 * way down and set how much it has noticed you.
 */
final class CopiesCommand {
	private CopiesCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca").then(
			Commands.literal("copy").requires(Perms.admin())
				.then(on("go", (player, copy) -> Trips.enter(player, copy)))
				.then(on("open", (player, copy) -> say(player, CopyLog.open(player, copy) ? copy.title() + " is open to you." : "It was open already.")))
				.then(on("close", (player, copy) -> {
					CopyLog.close(player, copy);
					say(player, copy.title() + " is closed to you.");
				}))
				.then(on("boss", (player, copy) -> {
					if (Copies.of(player.level()) != copy) {
						Trips.enter(player, copy);
					}
					CopyState.world(copy).bossDown = 0;
					CopySites.Placed place = CopyWorlds.sites(copy).bossPlace();
					if (place == null) {
						say(player, "Nothing holds this one.");
						return;
					}
					stand(player, CopyWorlds.level(copy), place.zone("boss").offset(0, 1, 0));
				}))
				.then(on("repair", (player, copy) -> {
					CopyState.world(copy).downRepaired = true;
					CopyState.changed();
					Gates.redraw(new Gates.Gate(Gates.Kind.DOWN, copy, null));
					say(player, "The way down out of " + copy.title() + " is mended.");
				}))
				.then(Commands.literal("openall").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					Copies.all().forEach(copy -> CopyLog.open(player, copy));
					say(player, "Every copy is open to you.");
					return 1;
				}))
				.then(Commands.literal("site").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					Copy copy = Copies.of(player.level());
					if (copy == null) {
						say(player, "You are not in a copy.");
						return 0;
					}
					CopySites.Placed next = CopyWorlds.sites(copy).near(player.getBlockX(), player.getBlockZ(), 900).stream()
						.filter(placed -> Math.hypot(placed.middleX() - player.getX(), placed.middleZ() - player.getZ()) > 60)
						.min(java.util.Comparator.comparingDouble(placed -> Math.hypot(placed.middleX() - player.getX(), placed.middleZ() - player.getZ()))).orElse(null);
					if (next == null) {
						say(player, "Nothing stands within 900 blocks.");
						return 0;
					}
					stand(player, (ServerLevel) player.level(), new BlockPos(next.middleX(), next.y() + next.spec().sizeY(), next.middleZ()));
					say(player, next.name() + " at " + next.middleX() + " " + next.y() + " " + next.middleZ());
					return 1;
				}))
				.then(Commands.literal("tunnel").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					BlockPos at = Gates.firstTunnel();
					ServerLevel level = c.getSource().getServer().overworld();
					stand(player, level, Landing.surface(level, at.getX() + 6, at.getZ() + 6));
					return 1;
				}))
				.then(Commands.literal("home").executes(c -> {
					Trips.home(c.getSource().getPlayerOrException());
					return 1;
				}))
				.then(Commands.literal("hunt").executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					Copy copy = Copies.of(player.level());
					if (copy != null) {
						Notice.hunt(player, (ServerLevel) player.level(), copy, 1);
					}
					return 1;
				}))
				.then(Commands.literal("notice").then(Commands.argument("level", IntegerArgument.integer(0, 100)).executes(c -> {
					Notice.set(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "level"));
					return 1;
				})))
				.then(Commands.literal("list").executes(c -> {
					for (Copy copy : Copies.all()) {
						c.getSource().sendSystemMessage(Txt.of("&f" + copy.title() + " &7fidelity " + copy.fidelity + "%, level " + copy.mobLevel() + (CopyWorlds.isOpen(copy) ? " &aloaded" : "")));
					}
					return Copies.all().size();
				})))));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> on(String verb, BiConsumer<ServerPlayer, Copy> action) {
		return Commands.literal(verb).then(Commands.argument("number", StringArgument.string())
			.suggests(SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(Copies.all().stream().map(copy -> copy.number).toList(), builder)))
			.executes(c -> run(c, action)));
	}

	private static int run(CommandContext<CommandSourceStack> context, BiConsumer<ServerPlayer, Copy> action) throws CommandSyntaxException {
		Copy copy = Copies.byNumber(StringArgument.getString(context, "number"));
		if (copy == null) {
			context.getSource().sendFailure(Component.literal("There is no way into that one. /cca copy list shows the ones there are."));
			return 0;
		}
		action.accept(context.getSource().getPlayerOrException(), copy);
		return 1;
	}

	private static void stand(ServerPlayer player, ServerLevel level, BlockPos at) {
		level.getChunk(at.getX() >> 4, at.getZ() >> 4);
		player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), player.getYRot(), player.getXRot(), true);
		player.resetFallDistance();
	}

	private static void say(ServerPlayer player, String line) {
		Txt.send(player, "&7" + line);
	}
}
