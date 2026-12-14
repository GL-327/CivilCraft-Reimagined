package com.civilcraft.world.drift;

import com.civilcraft.core.config.Config;
import com.civilcraft.mobs.Danger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/**
 * The server world drifts too. Far from the Capitol fidelity falls, and newly made ground out there carries the same faults
 * as a copy of that fidelity. Only chunks being made for the first time pass through here: the hooks sit in the steps that
 * build a chunk, which never run again for a chunk already saved.
 */
public final class MainDrift {
	/** Fidelity is worked out on a grid this many blocks wide and blended between, so it has no steps in it. */
	static final int GRID = 64;
	/** The world's own seed is mixed with this, so the faults do not line up with anything else made from the seed. */
	private static final long SALT = 0x5ca9_d81f_7e3bL;

	private MainDrift() {
	}

	/** True for the server world's overworld with its normal generator and the setting on. */
	public static boolean applies(ServerLevel level) {
		return Config.get().mainWorldDrift && level.dimension() == Level.OVERWORLD
			&& level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator;
	}

	/** Called once the noise, surface and caves of a new chunk are in, before its heightmaps are worked out. */
	public static void terrain(ServerLevel level, WorldGenRegion region, ChunkAccess chunk) {
		if (!applies(level)) {
			return;
		}
		Drift.Field field = field(level);
		if (untouched(field, chunk.getPos())) {
			return;
		}
		int sea = level.getChunkSource().getGenerator().getSeaLevel();
		DriftChunk.apply(chunk, new Drift(seed(level)), field, sea, Shelter.weights(region, chunk.getPos(), sea));
	}

	/** Called once a new chunk has its biomes, before its ground is made. */
	public static void biomes(ServerLevel level, ChunkAccess chunk) {
		if (!applies(level)) {
			return;
		}
		Drift.Field field = field(level);
		// Patches only start well below the faults' own start, so the same early check holds for both.
		if (untouched(field, chunk.getPos())) {
			return;
		}
		DriftBiomes.paint(chunk, seed(level), field, level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes());
	}

	static long seed(ServerLevel level) {
		return level.getSeed() ^ SALT;
	}

	/** True when every column a chunk's faults could read is at full strength, which is most of the land near the Capitol. */
	private static boolean untouched(Drift.Field field, ChunkPos pos) {
		int reach = Drift.SLAB_REACH + Drift.SLAB_CELL;
		for (int x = pos.getMinBlockX() - reach; x <= pos.getMaxBlockX() + reach + GRID; x += GRID) {
			for (int z = pos.getMinBlockZ() - reach; z <= pos.getMaxBlockZ() + reach + GRID; z += GRID) {
				if (field.at(x, z) < Drift.UNTOUCHED) {
					return false;
				}
			}
		}
		return true;
	}

	/** Fidelity across the server world, blended over a grid so neighbouring columns never step. */
	public static Drift.Field field(ServerLevel level) {
		BlockPos spawn = level.getRespawnData().globalPos().pos();
		double border = Danger.borderRadius(level);
		int sx = spawn.getX(), sz = spawn.getZ();
		return (x, z) -> {
			int gx = Math.floorDiv(x, GRID), gz = Math.floorDiv(z, GRID);
			double tx = (x - gx * GRID) / (double) GRID, tz = (z - gz * GRID) / (double) GRID;
			double a = knot(gx, gz, sx, sz, border), b = knot(gx + 1, gz, sx, sz, border);
			double c = knot(gx, gz + 1, sx, sz, border), d = knot(gx + 1, gz + 1, sx, sz, border);
			double top = a + (b - a) * tx;
			return top + (c + (d - c) * tx - top) * tz;
		};
	}

	private static double knot(int gx, int gz, int sx, int sz, double border) {
		double dx = (double) gx * GRID - sx, dz = (double) gz * GRID - sz;
		double distance = Math.sqrt(dx * dx + dz * dz);
		return Danger.ring(distance).index() == 0 ? 100 : Danger.fidelity(distance, border);
	}
}
