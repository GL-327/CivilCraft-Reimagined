package com.civilcraft.world.ore;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Which blocks of one chunk are void ore, saved with the chunk. A block is a plain vanilla block to a client, so the chunk keeps a
 * note of the ones that are really an element. Each entry packs a position inside the chunk with the ore's number.
 */
public final class OreMarks {
	public static final Codec<OreMarks> CODEC = Codec.INT.listOf().xmap(OreMarks::new, OreMarks::entries);

	private static final int Y_OFFSET = 4096;
	private static final int POS_BITS = 24;
	private static final int POS_MASK = (1 << POS_BITS) - 1;

	private final Int2IntOpenHashMap marks = new Int2IntOpenHashMap();

	public OreMarks() {
		marks.defaultReturnValue(-1);
	}

	private OreMarks(List<Integer> entries) {
		this();
		for (int entry : entries) {
			marks.put(entry & POS_MASK, (entry >>> POS_BITS) - 1);
		}
	}

	/** World coordinates are fine: only the spot inside the chunk is kept. */
	public static int pack(int x, int y, int z) {
		return ((y + Y_OFFSET) << 8) | ((x & 15) << 4) | (z & 15);
	}

	private synchronized List<Integer> entries() {
		List<Integer> out = new ArrayList<>(marks.size());
		for (Int2IntMap.Entry entry : marks.int2IntEntrySet()) {
			out.add(((entry.getIntValue() + 1) << POS_BITS) | entry.getIntKey());
		}
		return out;
	}

	/** The ore at a spot, or null. */
	public synchronized @Nullable VoidOre get(int x, int y, int z) {
		int ordinal = marks.get(pack(x, y, z));
		return ordinal < 0 ? null : VoidOre.values()[ordinal];
	}

	public synchronized void put(int x, int y, int z, VoidOre ore) {
		marks.put(pack(x, y, z), ore.ordinal());
	}

	public synchronized void remove(int x, int y, int z) {
		marks.remove(pack(x, y, z));
	}

	public synchronized boolean isEmpty() {
		return marks.isEmpty();
	}

	public synchronized int size() {
		return marks.size();
	}
}
