package com.civilcraft.world.tunnel.run;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.slayer.Kit;
import com.civilcraft.world.tunnel.Copies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The guard at the edge of a band for the transit device. It is the keeper a run meets at the same stop, the copy of the
 * challenger left standing where the band ends, so it hits as hard as a run's keeper does at that depth.
 */
public final class EdgeGuard {
	private static final double DISTANCE = 12;

	private EdgeGuard() {
	}

	/**
	 * Wakes the guard of {@code band} (1 to 4) in front of {@code challenger} and starts the fight. Returns null when the ground
	 * in front of them is part of a run's copy, where nothing can be raised.
	 */
	public static @Nullable BossFight raise(ServerPlayer challenger, int band) {
		ServerLevel level = challenger.level();
		Vec3 ahead = Kit.flat(challenger.getLookAngle());
		if (ahead.lengthSqr() < 1.0E-4) {
			ahead = new Vec3(0, 0, 1);
		}
		ahead = ahead.normalize();
		Vec3 centre = Kit.ground(level, challenger.getX() + ahead.x * DISTANCE, challenger.getZ() + ahead.z * DISTANCE, challenger.getY());
		if (Copies.inPlot(level, net.minecraft.core.BlockPos.containing(centre))) {
			return null;
		}
		Doubles.Look look = Doubles.look(challenger);
		Keeper keeper = new Keeper(level, centre, band, look, Names.name(look.name(), band, challenger.getUUID().getLeastSignificantBits() ^ band));
		keeper.start();
		return keeper;
	}
}
