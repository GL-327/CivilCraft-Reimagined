package com.civilcraft.vfx;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Ground lookups that never load or generate a chunk. */
public final class Terrain {
	private Terrain() {
	}

	/**
	 * Highest solid block between {@code refY+up} and {@code refY-down}. Plants, fluids and tree canopy are
	 * skipped so effects land on the dirt under a forest rather than on its leaves. Returns null over water,
	 * air or unloaded chunks. The result is {@code scratch}.
	 */
	static @Nullable BlockPos solid(ServerLevel level, double x, double z, double refY, int up, int down, BlockPos.MutableBlockPos scratch) {
		int top = (int) Math.floor(refY) + up;
		int bottom = (int) Math.floor(refY) - down;
		scratch.set(Math.floor(x), top, Math.floor(z));
		if (!level.isLoaded(scratch)) {
			return null;
		}
		for (int y = top; y >= bottom; y--) {
			scratch.setY(y);
			BlockState state = level.getBlockState(scratch);
			if (state.isAir() || isCanopy(state)) {
				continue;
			}
			if (!state.getFluidState().isEmpty()) {
				return null;
			}
			if (state.getCollisionShape(level, scratch).isEmpty()) {
				continue;
			}
			return scratch;
		}
		return null;
	}

	/** Top surface height of that ground, or water level over water; NaN when there is nothing. */
	public static double surface(ServerLevel level, double x, double z, double refY, int up, int down, BlockPos.MutableBlockPos scratch) {
		int top = (int) Math.floor(refY) + up;
		int bottom = (int) Math.floor(refY) - down;
		scratch.set(Math.floor(x), top, Math.floor(z));
		if (!level.isLoaded(scratch)) {
			return Double.NaN;
		}
		for (int y = top; y >= bottom; y--) {
			scratch.setY(y);
			BlockState state = level.getBlockState(scratch);
			if (state.isAir() || isCanopy(state)) {
				continue;
			}
			if (!state.getFluidState().isEmpty()) {
				return y + state.getFluidState().getHeight(level, scratch);
			}
			var shape = state.getCollisionShape(level, scratch);
			if (shape.isEmpty()) {
				continue;
			}
			return y + shape.max(Direction.Axis.Y);
		}
		return Double.NaN;
	}

	private static boolean isCanopy(BlockState state) {
		return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
	}
}
