package com.civilcraft.world.station;

import com.civilcraft.core.Perms;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** {@code /cca station place <type>}, {@code remove}, {@code list}. */
final class StationCommand {
	private static final double REMOVE_RANGE = 6;
	private static final int LIST_LIMIT = 40;

	private StationCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("station").requires(Perms.admin())
				.then(Commands.literal("place")
					.then(Commands.argument("type", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, c, builder) -> SuggestionContext.suggest(StationTypes.all().stream().map(StationType::id), builder)))
						.executes(c -> place(c.getSource(), StringArgument.getString(c, "type")))))
				.then(Commands.literal("remove").executes(c -> remove(c.getSource())))
				.then(Commands.literal("list").executes(c -> list(c.getSource()))))));
	}

	private static int place(CommandSourceStack source, String id) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		StationType type = StationTypes.get(id);
		if (type == null) {
			throw failure("Unknown station type. Try: " + String.join(", ", StationTypes.all().stream().map(StationType::id).toList()));
		}
		ServerLevel level = player.level();
		BlockPos pos = target(player);
		if (!level.getBlockState(pos).canBeReplaced()) {
			throw failure("No room there.");
		}
		// Facing the player, like a lectern or a shopkeeper greeting whoever placed it.
		if (Stations.place(type, level, pos, player.getDirection().getOpposite(), null) == null) {
			throw failure("There is already a station there.");
		}
		source.sendSuccess(() -> Component.literal("Placed " + type.id() + " at " + pos.toShortString()), true);
		return 1;
	}

	private static int remove(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		Station station = Stations.nearest(player.level(), player.blockPosition(), null, REMOVE_RANGE);
		if (station == null) {
			throw failure("No station within " + (int) REMOVE_RANGE + " blocks.");
		}
		Stations.pickUp(player, station);
		source.sendSuccess(() -> Component.literal("Removed " + station.type + " at " + station.pos.toShortString()), true);
		return 1;
	}

	private static int list(CommandSourceStack source) {
		List<Station> stations = Stations.all().stream()
			.sorted(Comparator.comparing((Station s) -> s.type).thenComparing(s -> s.pos.asLong()))
			.toList();
		source.sendSuccess(() -> Component.literal(stations.size() + " stations"), false);
		for (Station station : stations.stream().limit(LIST_LIMIT).toList()) {
			String known = station.type() == null ? " (type no longer registered)" : "";
			source.sendSuccess(() -> Component.literal(station.type + " " + station.pos.toShortString() + " " + station.dimension.identifier() + known), false);
		}
		return stations.size();
	}

	/** The free block next to the one the admin looks at, or their own feet when they look at nothing close. */
	private static BlockPos target(ServerPlayer player) {
		HitResult hit = player.pick(8, 1f, false);
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			return block.getBlockPos().relative(block.getDirection());
		}
		return player.blockPosition();
	}

	private static CommandSyntaxException failure(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}
}
