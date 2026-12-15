package com.civilcraft.world.copies.land;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** One column of blocks being made. Heights are world heights; anything outside the world is ignored. */
public final class Column {
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	final BlockState[] blocks;
	public final int minY;
	public final int maxY;
	public int x;
	public int z;

	Column(int minY, int height) {
		this.minY = minY;
		this.maxY = minY + height - 1;
		this.blocks = new BlockState[height];
	}

	public void set(int y, BlockState state) {
		if (y >= minY && y <= maxY) {
			blocks[y - minY] = java.util.Objects.requireNonNull(state, "a block");
		}
	}

	/** Both ends included. Does nothing when {@code from} is above {@code to}. */
	public void fill(int from, int to, BlockState state) {
		for (int y = Math.max(minY, from); y <= Math.min(maxY, to); y++) {
			blocks[y - minY] = state;
		}
	}

	public BlockState get(int y) {
		return y >= minY && y <= maxY ? blocks[y - minY] : AIR;
	}

	public boolean solid(int y) {
		BlockState state = get(y);
		return !state.isAir() && state.getFluidState().isEmpty();
	}

	public void clear() {
		java.util.Arrays.fill(blocks, AIR);
	}

	/** The highest block that is neither air nor water, or one below the world when there is none. */
	public int top() {
		for (int y = maxY; y >= minY; y--) {
			if (solid(y)) {
				return y;
			}
		}
		return minY - 1;
	}
}
