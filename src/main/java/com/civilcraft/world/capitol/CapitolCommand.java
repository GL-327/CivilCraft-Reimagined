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

/** {@code /cca capitol set}, {@code build} and {@code kit}. */
final class CapitolCommand {
	private CapitolCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("capitol").requires(Perms.admin())
				.then(Commands.literal("set").executes(c -> set(c.getSource())))
				.then(Commands.literal("build").executes(c -> buildDesigned(c.getSource()))
					.then(Commands.literal("classic").executes(c -> buildClassic(c.getSource()))))
				.then(Commands.literal("kit").executes(c -> kit(c.getSource()))))));
	}

	/** The designed site: laid a few thousand blocks a tick, so this answers at once and again when it is done. */
	private static int buildDesigned(CommandSourceStack source) throws CommandSyntaxException {
		if (CapitolBuild.busy()) {
			throw new SimpleCommandExceptionType(Component.literal("The Capitol is already being built.")).create();
		}
		ServerLevel level = source.getServer().overworld();
		BlockPos centre = Capitol.center();
		try {
			CapitolBuild.start(level, centre, () -> source.sendSuccess(() -> Component.literal("The Capitol site at "
				+ centre.toShortString() + " is built. Its stations are in place and the spawn is on the roundel in the forecourt."), true));
		} catch (IllegalStateException e) {
			throw new SimpleCommandExceptionType(Component.literal(e.getMessage())).create();
		}
		source.sendSuccess(() -> Component.literal("Building the Capitol site around " + centre.toShortString()
			+ ". The ground is levelled first and the buildings follow, a little each tick. The stations go in last."), true);
		return 1;
	}

	/** The old rotunda with four wings, drawn in code. */
	private static int buildClassic(CommandSourceStack source) {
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

	/** How far from its ring position the kit will look for ground a station can stand on. */
	private static final int NUDGE = 3;

	/**
	 * Places the stations that are missing. On a designed Capitol each one goes to its anchor in the site. Any type without an
	 * anchor and every type on a Capitol that is not designed goes on a ring about the centre. It never builds anything.
	 */
	private static int kit(CommandSourceStack source) {
		ServerLevel level = source.getServer().overworld();
		List<StationType> types = StationTypes.all().stream().filter(type -> !type.settlementsMayPlace()).toList();
		BlockPos centre = Capitol.center();
		boolean designed = Capitol.isDesigned();
		CapitolSite.Layout layout = designed ? CapitolBuild.layout() : null;
		int placed = 0;
		List<StationType> loose = new ArrayList<>();
		for (StationType type : types) {
			if (Stations.nearest(level, centre, type, Capitol.radius()) != null) {
				continue;
			}
			CapitolSite.Spot spot = layout == null ? null : layout.spotFor(type.id());
			if (spot == null) {
				loose.add(type);
				continue;
			}
			Direction facing = Direction.byName(spot.facing());
			BlockPos at = Capitol.siteBlock(spot.x(), spot.y(), spot.z());
			if (Stations.at(level, at) == null && Stations.place(type, level, at, facing == null ? Direction.NORTH : facing, null) != null) {
				placed++;
			} else {
				loose.add(type);
			}
		}
		List<CapitolRing.Spot> spots = CapitolRing.spots(centre.getX(), centre.getZ(), loose.size(),
			CapitolRing.radiusFor(loose.size(), Capitol.radius()));
		List<String> skipped = new ArrayList<>();
		for (int i = 0; i < loose.size(); i++) {
			StationType type = loose.get(i);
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
