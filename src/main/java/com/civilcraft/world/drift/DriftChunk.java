package com.civilcraft.world.drift;

import com.civilcraft.world.tunnel.Terrain;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Lays {@link Drift} over the columns of one freshly built chunk, after the ground, its surface and its caves are in and
 * before anything grows or is built on it. Heightmaps are left for the caller to work out again.
 */
public final class DriftChunk {
	/** Grass, dirt and sand on top keep this thickness however far a hill is stretched. */
	static final int SKIN = 4;
	/** Ground this far under the lower of the old and new surface never moves. */
	static final int KEEP = 24;

	public static final Terrain.Kinds<BlockState> KINDS = new Terrain.Kinds<>() {
		private final BlockState air = Blocks.AIR.defaultBlockState();
		private final BlockState water = Blocks.WATER.defaultBlockState();

		@Override
		public boolean solid(BlockState block) {
			return !block.isAir() && block.getFluidState().isEmpty();
		}

		@Override
		public boolean water(BlockState block) {
			return block.is(Blocks.WATER);
		}

		@Override
		public BlockState air() {
			return air;
		}

		@Override
		public BlockState water() {
			return water;
		}
	};

	private DriftChunk() {
	}

	/**
	 * Applies the faults. {@code shelter} holds a weight per column from {@link Shelter#weights}, or null where no building
	 * is near; a sheltered column is treated as having higher fidelity, and the faults that tear are left out near buildings.
	 * Returns whether anything changed.
	 */
	public static boolean apply(ChunkAccess chunk, Drift drift, Drift.Field field, int sea, double[] shelter) {
		ChunkPos pos = chunk.getPos();
		int minY = chunk.getMinY();
		int height = chunk.getHeight();
		LevelChunkSection[] sections = chunk.getSections();
		int misalign = shelter == null ? drift.misalign(field.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ()), pos.x(), pos.z()) : 0;
		BlockState[] column = new BlockState[height];
		BlockState[] before = new BlockState[height];
		boolean changed = false;
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int x = pos.getMinBlockX() + lx, z = pos.getMinBlockZ() + lz;
				double weight = shelter == null ? 1 : shelter[lz * 16 + lx];
				double fidelity = 100 - (100 - field.at(x, z)) * weight;
				if (Drift.Strength.at(fidelity).none()) {
					continue;
				}
				read(sections, lx, lz, column);
				System.arraycopy(column, 0, before, 0, height);
				if (weight >= 1 && drift.hole(fidelity, x, z)) {
					Terrain.clear(column, KINDS);
				} else {
					shape(column, drift, field, fidelity, weight, x, z, minY, sea, misalign, chunk);
				}
				changed |= write(sections, lx, lz, column, before);
			}
		}
		Drift.Strip strip = shelter == null ? drift.strip(field.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ()), pos.x(), pos.z()) : null;
		if (strip != null) {
			repeat(sections, strip, height);
			changed = true;
		}
		return changed;
	}

	private static void shape(BlockState[] column, Drift drift, Drift.Field field, double fidelity, double weight, int x, int z, int minY,
		int sea, int misalign, ChunkAccess chunk) {
		int height = column.length;
		int surface = Terrain.surface(column, KINDS);
		if (surface < 0) {
			return;
		}
		boolean wet = surface + 1 < height && KINDS.water(column[surface + 1]);
		double target = drift.target(fidelity, x, z, surface + minY, sea, minY + 8, minY + height - 8) + misalign;
		int to = Math.clamp((int) Math.round(target) - minY, 4, height - 12);
		// A dry hollow pushed under sea level fills with water, so a deepened valley reads as a lake.
		wet |= to + minY < sea;
		if (to != surface) {
			Terrain.reshapeUnderSkin(column, surface, to, Math.min(surface, to) - KEEP, SKIN, sea - minY, wet, KINDS);
		}
		BlockState ground = DriftBiomes.ground(chunk.getBiome(x, Math.max(to + minY, DriftBiomes.LOWEST), z));
		if (ground != null) {
			for (int y = Math.max(1, to - DriftBiomes.PLACEHOLDER_DEPTH); y <= to; y++) {
				if (KINDS.solid(column[y]) && !column[y].is(Blocks.BEDROCK)) {
					column[y] = ground;
				}
			}
		}
		if (weight >= 1) {
			Drift.Slab slab = drift.slab(field, x, z);
			if (slab != null) {
				Terrain.lift(column, Terrain.surface(column, KINDS), slab.thickness(), slab.lift(), KINDS);
			}
		}
	}

	/** The strip is laid over the columns just past it, the full height of the chunk. */
	private static void repeat(LevelChunkSection[] sections, Drift.Strip strip, int height) {
		BlockState[] source = new BlockState[height];
		BlockState[] target = new BlockState[height];
		for (int i = 0; i < strip.width(); i++) {
			for (int along = 0; along < 16; along++) {
				int from = strip.from() - strip.width() + i, to = strip.from() + i;
				int sx = strip.alongX() ? from : along, sz = strip.alongX() ? along : from;
				int tx = strip.alongX() ? to : along, tz = strip.alongX() ? along : to;
				read(sections, sx, sz, source);
				read(sections, tx, tz, target);
				write(sections, tx, tz, source, target);
			}
		}
	}

	static void read(LevelChunkSection[] sections, int x, int z, BlockState[] column) {
		for (int y = 0; y < column.length; y++) {
			column[y] = sections[y >> 4].getBlockState(x, y & 15, z);
		}
	}

	static boolean write(LevelChunkSection[] sections, int x, int z, BlockState[] column, BlockState[] before) {
		boolean changed = false;
		for (int y = 0; y < column.length; y++) {
			if (column[y] != before[y]) {
				sections[y >> 4].setBlockState(x, y & 15, z, column[y], false);
				changed = true;
			}
		}
		return changed;
	}
}
