package com.civilcraft.settlement.scan;

/** What a block does to a room. Walls are what a room is made of; everything open can be part of its inside. */
public enum Kind {
	AIR,
	/** Passable but not empty: carpets, torches, plants, beds. */
	OPEN,
	/** Fences and wall posts: nobody walks through, but they are no wall of a room either. */
	FENCE,
	FLUID,
	SOLID,
	/** Doors, trapdoors and fence gates: a wall that can be walked through. */
	PASSAGE,
	/** A chunk that is not loaded. Never read as a wall or as air. */
	UNKNOWN;

	public boolean isOpen() {
		return this == AIR || this == OPEN || this == FENCE || this == FLUID;
	}

	public boolean isWall() {
		return this == SOLID || this == PASSAGE;
	}
}
