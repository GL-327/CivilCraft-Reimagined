package com.civilcraft.gather;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.Arrays;

/**
 * The blocks of one chunk that a player (or a piston) put there, as packed chunk-local positions. Only blocks that
 * could be farmed for XP are ever marked, so a chunk holds a handful of entries at most.
 */
public final class PlacedMarks {
	public enum Change {
		KEEP, CLEAR, SET
	}

	public static final Codec<PlacedMarks> CODEC = Codec.INT.listOf().xmap(PlacedMarks::new, marks -> Arrays.stream(marks.packed.toIntArray()).boxed().toList());

	private static final int Y_OFFSET = 4096;

	private final IntOpenHashSet packed = new IntOpenHashSet();

	public PlacedMarks() {
	}

	private PlacedMarks(Iterable<Integer> entries) {
		for (int entry : entries) {
			packed.add(entry);
		}
	}

	/** World coordinates are fine: only the position inside the chunk is kept. */
	public static int pack(int x, int y, int z) {
		return ((y + Y_OFFSET) << 8) | ((x & 15) << 4) | (z & 15);
	}

	public boolean has(int x, int y, int z) {
		return packed.contains(pack(x, y, z));
	}

	public void add(int x, int y, int z) {
		packed.add(pack(x, y, z));
	}

	public void remove(int x, int y, int z) {
		packed.remove(pack(x, y, z));
	}

	public boolean isEmpty() {
		return packed.isEmpty();
	}

	public int size() {
		return packed.size();
	}

	/**
	 * What a change of the block at a position does to its mark. A marked block that turns into another farmable block
	 * (a log being stripped) stays marked, so stripping is no way to launder it. Anything else wipes the mark. A block
	 * a piston has just finished moving is always marked, whoever put it there first.
	 */
	public static Change onChange(boolean marked, boolean wasTracked, boolean isTracked, boolean fromMovingPiston) {
		if (fromMovingPiston && isTracked) {
			return Change.SET;
		}
		if (marked && !(wasTracked && isTracked)) {
			return Change.CLEAR;
		}
		return Change.KEEP;
	}
}
