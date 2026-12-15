package com.civilcraft.world.tunnel;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The small built things that stand all over copy 101. That world had a big bang of its own and nothing in it ever went
 * wrong, so somebody had the time to build for the look of it: pavilions, fountains, arches in blossom, spires of crystal and
 * gardens laid out in rings. About one chunk in five has one, set in the middle of the chunk so it never reaches a chunk that
 * is not made yet, and only on dry ground level enough to stand it on. Which one, and where, comes from the seed.
 */
final class HeavenBuilds {
	/** The share of chunks that get a build. */
	private static final double CHANCE = 0.2;
	/** How far the ground under a build may rise or fall across it. */
	private static final int LEVEL = 3;
	private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.ALLIUM,
		Blocks.PINK_TULIP, Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY};

	private HeavenBuilds() {
	}

	static void decorate(WorldGenLevel level, ChunkAccess chunk, long seed) {
		ChunkPos pos = chunk.getPos();
		long roll = Depth.hash(seed, pos.x(), pos.z(), 101);
		if (Depth.unit(roll) >= CHANCE) {
			return;
		}
		int x = pos.getMinBlockX() + 8;
		int z = pos.getMinBlockZ() + 8;
		int low = Integer.MAX_VALUE;
		int high = Integer.MIN_VALUE;
		for (int dx = -4; dx <= 4; dx += 4) {
			for (int dz = -4; dz <= 4; dz += 4) {
				int y = ground(level, x + dx, z + dz);
				if (y == Integer.MIN_VALUE) {
					return;
				}
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		if (high - low > LEVEL) {
			return;
		}
		// The floor goes at the highest corner, on a footing, so no part of it is dug into a slope.
		Site site = new Site(level, x, high + 1, z, roll);
		site.footing(4, low);
		switch ((int) (Depth.unit(Depth.mix(roll)) * 5)) {
			case 0 -> pavilion(site);
			case 1 -> fountain(site);
			case 2 -> arch(site);
			case 3 -> spire(site);
			default -> garden(site);
		}
	}

	/** The row of the highest block of real ground in a column, or the lowest number there is when the column is under water. */
	private static int ground(WorldGenLevel level, int x, int z) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
		while (pos.getY() > level.getMinY() + 1) {
			BlockState state = level.getBlockState(pos);
			if (!state.getFluidState().isEmpty()) {
				return Integer.MIN_VALUE;
			}
			// A whole block that is not part of a tree: grass, flowers and snow lying on the ground are looked through.
			if (state.isCollisionShapeFullBlock(level, pos) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
				return pos.getY();
			}
			pos.move(0, -1, 0);
		}
		return Integer.MIN_VALUE;
	}

	/** Where a build stands: its middle at floor level. Blocks are set by how far they are from that. */
	private record Site(WorldGenLevel level, int x, int y, int z, long roll) {
		void set(int dx, int dy, int dz, BlockState state) {
			level.setBlock(new BlockPos(x + dx, y + dy, z + dz), state, 2);
		}

		void set(int dx, int dy, int dz, Block block) {
			set(dx, dy, dz, block.defaultBlockState());
		}

		/** A square of ground out to {@code reach}: filled up to the floor from the lowest corner and cleared above it. */
		void footing(int reach, int lowest) {
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					for (int below = lowest - 1; below < y - 1; below++) {
						level.setBlock(new BlockPos(x + dx, below, z + dz), Blocks.DIRT.defaultBlockState(), 2);
					}
					set(dx, -1, dz, Blocks.GRASS_BLOCK);
					for (int dy = 0; dy <= 9; dy++) {
						set(dx, dy, dz, Blocks.AIR);
					}
				}
			}
		}

		Block flower(int dx, int dz) {
			return FLOWERS[(int) Math.floorMod(Depth.hash(roll, dx, dz, 7), (long) FLOWERS.length)];
		}
	}

	/** White pillars at four corners under a roof of pink glass that steps in to a light. */
	private static void pavilion(Site site) {
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				site.set(dx, -1, dz, Math.abs(dx) == 3 || Math.abs(dz) == 3 ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.SMOOTH_QUARTZ);
				site.set(dx, 4, dz, Math.abs(dx) == 3 || Math.abs(dz) == 3 ? Blocks.CHERRY_SLAB : Blocks.CHERRY_PLANKS);
			}
		}
		for (int corner = 0; corner < 4; corner++) {
			int dx = corner < 2 ? -3 : 3;
			int dz = corner % 2 == 0 ? -3 : 3;
			for (int dy = 0; dy <= 3; dy++) {
				site.set(dx, dy, dz, Blocks.QUARTZ_PILLAR);
			}
		}
		for (int step = 1; step <= 2; step++) {
			for (int dx = -3 + step; dx <= 3 - step; dx++) {
				for (int dz = -3 + step; dz <= 3 - step; dz++) {
					site.set(dx, 4 + step, dz, Blocks.STAINED_GLASS.pink());
				}
			}
		}
		site.set(0, 7, 0, Blocks.SEA_LANTERN);
		site.set(0, 0, 0, Blocks.CHISELED_QUARTZ_BLOCK);
		site.set(0, 1, 0, site.flower(0, 0));
	}

	/** A round basin of still water with a lit pillar in the middle and flowers at its rim. */
	private static void fountain(Site site) {
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				int far = Math.max(Math.abs(dx), Math.abs(dz));
				boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
				if (corner) {
					site.set(dx, 0, dz, site.flower(dx, dz));
				} else if (far == 3) {
					site.set(dx, -1, dz, Blocks.POLISHED_DIORITE);
					site.set(dx, 0, dz, Blocks.QUARTZ_SLAB);
				} else {
					site.set(dx, -2, dz, Blocks.POLISHED_DIORITE);
					site.set(dx, -1, dz, Blocks.WATER);
				}
			}
		}
		for (int dy = -1; dy <= 2; dy++) {
			site.set(0, dy, 0, Blocks.QUARTZ_PILLAR);
		}
		site.set(0, 3, 0, Blocks.SEA_LANTERN);
		site.set(0, 4, 0, Blocks.QUARTZ_SLAB);
	}

	/** Two trunks with blossom carried over between them and a lantern hung at the top of the curve. */
	private static void arch(Site site) {
		BlockState cherry = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		BlockState azalea = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		for (int side = -3; side <= 3; side += 6) {
			for (int dy = 0; dy <= 3; dy++) {
				site.set(side, dy, 0, Blocks.CHERRY_LOG);
			}
			for (int dz = -1; dz <= 1; dz++) {
				site.set(side, 4, dz, cherry);
				site.set(side, 0, dz == 0 ? 2 : dz * 2, site.flower(side, dz));
			}
		}
		for (int dx = -3; dx <= 3; dx++) {
			int rise = Math.abs(dx) >= 3 ? 4 : Math.abs(dx) == 2 ? 5 : 6;
			for (int dz = -1; dz <= 1; dz++) {
				site.set(dx, rise, dz, (dx + dz) % 2 == 0 ? cherry : azalea);
			}
			site.set(dx, -1, 0, Blocks.SMOOTH_QUARTZ);
		}
		site.set(0, 5, 0, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
	}

	/** A needle of amethyst on a white foot, lit at the tip, with four short ones round it. */
	private static void spire(Site site) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				site.set(dx, -1, dz, Blocks.CALCITE);
				site.set(dx, 0, dz, Blocks.CALCITE);
			}
		}
		int height = 6 + (int) Math.floorMod(site.roll() >>> 8, 4L);
		for (int dy = 1; dy <= height; dy++) {
			site.set(0, dy, 0, Blocks.AMETHYST_BLOCK);
		}
		site.set(0, height + 1, 0, Blocks.SEA_LANTERN);
		site.set(0, height + 2, 0, Blocks.END_ROD);
		for (int corner = 0; corner < 4; corner++) {
			int dx = corner < 2 ? -3 : 3;
			int dz = corner % 2 == 0 ? -3 : 3;
			site.set(dx, -1, dz, Blocks.CALCITE);
			site.set(dx, 0, dz, Blocks.AMETHYST_BLOCK);
			site.set(dx, 1, dz, Blocks.AMETHYST_BLOCK);
			site.set(dx, 2, dz, Blocks.END_ROD);
		}
	}

	/** Two rings of flowers round a bowl of water on a post, with a lit fence post at each corner. */
	private static void garden(Site site) {
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				int ring = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
				if (ring == 2 || ring == 4) {
					site.set(dx, 0, dz, site.flower(dx, dz));
				} else if (ring == 3) {
					site.set(dx, -1, dz, Blocks.SMOOTH_QUARTZ);
				}
			}
		}
		site.set(0, 0, 0, Blocks.CHERRY_FENCE);
		site.set(0, 1, 0, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL));
		for (int corner = 0; corner < 4; corner++) {
			int dx = corner < 2 ? -4 : 4;
			int dz = corner % 2 == 0 ? -4 : 4;
			site.set(dx, 0, dz, Blocks.CHERRY_FENCE);
			site.set(dx, 1, dz, Blocks.LANTERN);
		}
	}
}
