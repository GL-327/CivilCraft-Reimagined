package com.civilcraft.world.capitol;

import com.civilcraft.core.Perms;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** {@code /cca capitol set} and {@code /cca capitol kit}. */
final class CapitolCommand {
	private CapitolCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("capitol").requires(Perms.admin())
				.then(Commands.literal("set").executes(c -> set(c.getSource())))
				.then(Commands.literal("build").executes(c -> build(c.getSource())))
				.then(Commands.literal("kit").executes(c -> kit(c.getSource()))))));
	}

	private static int build(CommandSourceStack source) {
		ServerLevel level = source.getServer().overworld();
		BlockPos centre = Capitol.center();
		int placed = CapitolBuilder.build(level, centre);
		Capitol.markBuilt();
		source.sendSuccess(() -> Component.literal("Built biome-adaptive Capitol Hall at " + centre.toShortString()
			+ " and placed " + placed + " NPCs & stations inside!"), true);
		return 1;
	}

	private static int set(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		if (player.level().dimension() != Level.OVERWORLD) {
			throw new SimpleCommandExceptionType(Component.literal("The Capitol belongs in the overworld.")).create();
		}
		Capitol.setCenter(player.level(), player.blockPosition(), player.getYRot());
		source.sendSuccess(() -> Component.literal("The Capitol is now centred here, radius " + Capitol.radius() + ", and this is the world spawn."), true);
		return 1;
	}

	/** Builds the Capitol Hall if not yet built, then places any remaining admin stations. */
	/** How far from its ring position the kit will look for ground a station can stand on. */
	private static final int NUDGE = 3;

	private static int kit(CommandSourceStack source) {
		ServerLevel level = source.getServer().overworld();
		if (!Capitol.isBuilt()) {
			int builtPlaced = CapitolBuilder.build(level, Capitol.center());
			Capitol.markBuilt();
			source.sendSuccess(() -> Component.literal("Built biome-adaptive Capitol Hall and placed " + builtPlaced + " stations inside."), true);
		}
		List<StationType> types = StationTypes.all().stream().filter(type -> !type.settlementsMayPlace()).toList();
		BlockPos centre = Capitol.center();
		List<CapitolRing.Spot> spots = CapitolRing.spots(centre.getX(), centre.getZ(), types.size(),
			CapitolRing.radiusFor(types.size(), Capitol.radius()));
		int placed = 0;
		List<String> skipped = new ArrayList<>();
		for (int i = 0; i < types.size(); i++) {
			StationType type = types.get(i);
			if (Stations.nearest(level, centre, type, Capitol.radius()) != null) {
				continue;
			}
			CapitolRing.Spot spot = spots.get(i);
			BlockPos at = standable(level, spot, type);
			if (at != null && Stations.place(type, level, at, spot.facing(), null) != null) {
				placed++;
			} else {
				skipped.add(type.id());
			}
		}
		int count = placed;
		source.sendSuccess(() -> Component.literal("Placed " + count + " stations" + (skipped.isEmpty() ? "." : ", no standing room for " + String.join(", ", skipped) + ".")), true);
		return placed;
	}

	/**
	 * The spot on the ground at the ring position if a station fits there. When a tree, a wall or water is in the way
	 * it is the nearest spot within {@value #NUDGE} blocks where one fits and no other station stands, else null.
	 */
	private static @Nullable BlockPos standable(ServerLevel level, CapitolRing.Spot spot, StationType type) {
		BlockPos best = null;
		int bestDistance = Integer.MAX_VALUE;
		for (int dx = -NUDGE; dx <= NUDGE; dx++) {
			for (int dz = -NUDGE; dz <= NUDGE; dz++) {
				int distance = dx * dx + dz * dz;
				if (distance >= bestDistance) {
					continue;
				}
				BlockPos at = standableAt(level, spot.x() + dx, spot.z() + dz, type);
				if (at != null && (distance == 0 || clearOfStations(level, at))) {
					best = at;
					bestDistance = distance;
				}
			}
		}
		return best;
	}

	private static boolean clearOfStations(ServerLevel level, BlockPos at) {
		for (Station station : Stations.all()) {
			if (station.dimension == level.dimension() && Math.abs(station.pos.getX() - at.getX()) < 2
				&& Math.abs(station.pos.getZ() - at.getZ()) < 2 && Math.abs(station.pos.getY() - at.getY()) < 3) {
				return false;
			}
		}
		return true;
	}

	private static @Nullable BlockPos standableAt(ServerLevel level, int x, int z, StationType type) {
		BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		BlockPos below = pos.below();
		if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) || !level.getFluidState(below).isEmpty()) {
			return null;
		}
		if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()) {
			return null;
		}
		for (int up = 1; up <= (type.isNpc() ? 2 : 1); up++) {
			BlockPos space = pos.above(up);
			if (!level.getBlockState(space).getCollisionShape(level, space).isEmpty() || !level.getFluidState(space).isEmpty()) {
				return null;
			}
		}
		return pos;
	}
}
