package com.civilcraft.settlement.scan;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Everything one chunk contributed to a settlement's appeal on its last scan. */
public final class ChunkResult {
	public List<Room> rooms = new ArrayList<>();
	/** Animal pens, by the lowest cell inside, so a pen across two chunks is counted once. */
	public List<Long> pens = new ArrayList<>();
	public int roads;
	public int crops;
	public int lit;
	public int columns;
	public boolean bell;
	/** Spaces that were closed but did not count, by {@link Reject} name, so the leader can see why. */
	public Map<String, Integer> rejects = new TreeMap<>();
}
