package com.civilcraft.world.copies.land;

import com.civilcraft.world.copies.Blk;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ground of one copy. A land is asked for one column at a time and must answer from position and seed alone, so a chunk can
 * be made in any order and a structure can ask how high the ground is before that ground exists.
 */
public abstract class Land {
	protected final long seed;

	protected Land(long seed) {
		this.seed = seed;
	}

	/** The height of the top solid block of open ground. Structures stand on this. */
	public abstract int surface(int x, int z);

	/** Which of the copy's biomes a spot is in, as an index into its list, or -1 to keep the original world's biome there. */
	public abstract int biome(int x, int z);

	/** Lays the column. For a land of its own it starts empty; for an {@link Echo} it starts as the original world's. */
	public abstract void column(Column c);

	/** Trees, spires and whatever else stands on the ground, once the chunk and its neighbours have ground. */
	public void dress(Dresser d) {
	}

	/** Whether the ground starts as the original world's, with its caves and water, and is changed from there. */
	public boolean echo() {
		return false;
	}

	/** Whether the original's trees, grass and ores are grown on it as well. */
	public boolean original() {
		return echo();
	}

	public int seaLevel() {
		return 63;
	}

	protected static BlockState b(String id) {
		return Blk.of(id);
	}
}
