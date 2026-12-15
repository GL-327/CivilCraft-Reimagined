package com.civilcraft.world.copies.land;

import net.minecraft.world.level.block.state.BlockState;

/**
 * A land that starts as the original world's. It can read the original's height anywhere, and says in {@link #reshape} where
 * the ground should end up instead.
 */
public abstract class Echo extends Land {
	/** The last few thousand heights each thread asked for. Asking the original for one is slow. */
	private static final int CACHE = 1 << 12;
	private static final BlockState AIR = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
	protected final Ground original;
	private final ThreadLocal<long[][]> cache = ThreadLocal.withInitial(() -> new long[][] {new long[CACHE], new long[CACHE]});

	protected Echo(long seed, Ground original) {
		super(seed);
		this.original = original;
	}

	/** Where the original's ground ends at a spot. */
	protected final int base(int x, int z) {
		long key = ((long) x << 32 | z & 0xFFFFFFFFL) ^ 0x5555555555555555L;
		long[][] kept = cache.get();
		int slot = (int) (Noise.mix(key) & CACHE - 1);
		if (kept[0][slot] != key) {
			kept[0][slot] = key;
			kept[1][slot] = original.height(x, z);
		}
		return (int) kept[1][slot];
	}

	/**
	 * The same, blended from every fourth column. Reading one column of the original costs about as much as reading sixteen that
	 * way, so a land that is not built on the original's own chunk should ask this and never {@link #base} for each column.
	 */
	protected final int smooth(int x, int z) {
		int x0 = Math.floorDiv(x, 4) * 4, z0 = Math.floorDiv(z, 4) * 4;
		double tx = (x - x0) / 4.0, tz = (z - z0) / 4.0;
		double near = Noise.mix(base(x0, z0), base(x0 + 4, z0), tx), far = Noise.mix(base(x0, z0 + 4), base(x0 + 4, z0 + 4), tx);
		return (int) Math.round(Noise.mix(near, far, tz));
	}

	/** Hollows the column out with winding caves, from near the bottom to a few blocks under the ground. */
	protected final void caves(Column c, int top, double share) {
		double low = 0;
		for (int y = c.minY + 6; y < top - 6; y++) {
			if ((y - c.minY - 6) % 4 == 0) {
				low = Math.abs(Noise.at(seed ^ 71, c.x, y, c.z, 46)) + Math.abs(Noise.at(seed ^ 72, c.x, y * 1.6, c.z, 52));
			}
			if (low < share) {
				c.set(y, AIR);
			}
		}
	}

	/** Where the ground ends in this copy, given where it ended in the original. */
	protected abstract int reshape(int x, int z, int base);

	@Override
	public int surface(int x, int z) {
		return reshape(x, z, base(x, z));
	}

	@Override
	public boolean echo() {
		return true;
	}

	/**
	 * Moves the top of the column from {@code from} to {@code to}: the skin of the ground keeps its thickness and the rock under
	 * it is stretched or cut. Water is laid to {@code sea} where the new ground is under it.
	 */
	protected static void move(Column c, int from, int to, int sea, BlockState rock, BlockState water) {
		if (from == to || from <= c.minY + 8) {
			return;
		}
		int skin = 5;
		BlockState[] top = new BlockState[skin];
		for (int i = 0; i < skin; i++) {
			top[i] = c.get(from - i);
		}
		if (to > from) {
			c.fill(from - skin + 1, to - skin, rock);
		}
		c.fill(to + 1, c.maxY, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		for (int i = 0; i < skin; i++) {
			c.set(to - i, top[i].isAir() || !top[i].getFluidState().isEmpty() ? rock : top[i]);
		}
		c.fill(to + 1, sea, water);
	}
}
