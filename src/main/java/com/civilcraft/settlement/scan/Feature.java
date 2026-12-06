package com.civilcraft.settlement.scan;

/** The things a room is scored for, besides its walls. */
public enum Feature {
	NONE,
	BED,
	WORKSTATION,
	CONTAINER,
	DECORATION,
	/** A growing crop, which makes the farmland below it count. */
	CROP
}
