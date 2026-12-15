package com.civilcraft.world.copies;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Finds somewhere a player can be set down: room for the body, dry solid ground under it, nothing that burns or pricks, not
 * in the void and not inside a run's standing copy. Every trip the device makes goes through here.
 */
public final class Landing {
	private static final int STEP = 2;

	private Landing() {
	}

	/** Whether a player standing with their feet in {@code feet} would be safe. */
	public static boolean safe(ServerLevel level, BlockPos feet) {
		if (!level.isLoaded(feet)) {
			return false;
		}
		BlockState at = level.getBlockState(feet), head = level.getBlockState(feet.above()), under = level.getBlockState(feet.below());
		boolean hazard = at.is(Blocks.FIRE) || at.is(Blocks.SOUL_FIRE) || at.is(Blocks.CACTUS) || at.is(Blocks.SWEET_BERRY_BUSH)
			|| at.is(Blocks.POWDER_SNOW) || at.is(Blocks.COBWEB) || under.is(Blocks.MAGMA_BLOCK) || under.is(Blocks.CAMPFIRE)
			|| under.is(Blocks.SOUL_CAMPFIRE) || under.is(Blocks.CACTUS);
		boolean wet = !at.getFluidState().isEmpty() || !head.getFluidState().isEmpty() || !under.getFluidState().isEmpty();
		return Footing.ok(at.getCollisionShape(level, feet).isEmpty(), head.getCollisionShape(level, feet.above()).isEmpty(),
			under.isFaceSturdy(level, feet.below(), Direction.UP), wet, hazard, feet.getY(), level.getMinY(), level.getMaxY());
	}

	/** The surface at a column, with its chunk loaded first: an unloaded chunk reports the bottom of the world. */
	public static BlockPos surface(ServerLevel level, int x, int z) {
		level.getChunk(x >> 4, z >> 4);
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}

	/**
	 * The nearest safe spot to a column, searching outward in rings of {@code radius} blocks at most. {@code allowed} can rule
	 * out a spot for a reason the world does not show, such as a claim.
	 */
	public static @Nullable BlockPos near(ServerLevel level, int x, int z, int radius, Predicate<BlockPos> allowed) {
		for (int r = 0; r <= radius; r += STEP) {
			for (int dx = -r; dx <= r; dx += STEP) {
				for (int dz = -r; dz <= r; dz += STEP) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					BlockPos pos = surface(level, x + dx, z + dz);
					if (safe(level, pos) && allowed.test(pos)) {
						return pos;
					}
				}
			}
		}
		return null;
	}

	/** The saved spot itself if it still holds a player, otherwise the nearest safe one. */
	public static @Nullable BlockPos around(ServerLevel level, BlockPos spot, int radius, Predicate<BlockPos> allowed) {
		level.getChunk(spot.getX() >> 4, spot.getZ() >> 4);
		if (safe(level, spot) && allowed.test(spot)) {
			return spot;
		}
		return near(level, spot.getX(), spot.getZ(), radius, allowed);
	}
}
