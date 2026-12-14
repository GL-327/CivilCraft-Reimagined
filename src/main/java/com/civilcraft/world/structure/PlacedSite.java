package com.civilcraft.world.structure;

import java.util.ArrayList;
import java.util.List;

/**
 * One structure standing in the world, as it is kept in {@code structure_sites.json}. {@code x} and {@code z} are the
 * lowest corner of the footprint and {@code y} is the ground course. Everything in the saved volume before the
 * structure went up is in {@code palette} and {@code runs} (pairs of palette index and run length, layer by layer,
 * row by row), so the site can be put back exactly.
 */
public final class PlacedSite {
	public String id = "";
	public String spec = "";
	public String dimension = "";
	public int x;
	public int y;
	public int z;
	public int rotation;
	public int width;
	public int depth;
	public int minY;
	public int maxY;
	/** Game time of the level when it was placed. */
	public long placedTick;
	/** Set when someone first opens one of its containers. */
	public boolean opened;
	/** Set once its guards have been made, the first time a player came near. See {@code Guards}. */
	public boolean guarded;
	public List<String> palette = new ArrayList<>();
	public List<Integer> runs = new ArrayList<>();
	/** Packed block positions of the chests and barrels it made. */
	public List<Long> containers = new ArrayList<>();
	/** Ids of the armour stands it made. */
	public List<String> stands = new ArrayList<>();

	public double centreX() {
		return x + width / 2.0;
	}

	public double centreZ() {
		return z + depth / 2.0;
	}
}
