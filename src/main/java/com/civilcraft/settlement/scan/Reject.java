package com.civilcraft.settlement.scan;

/** Why a closed space did not count as a room. Each one answers a specific way of faking appeal. */
public enum Reject {
	TOO_SMALL("under 12 blocks of space"),
	CRAMPED("no floor to stand on, or too small a floor"),
	NO_DOOR("no door, trapdoor or gate"),
	DARK("too dark at its centre"),
	MONOTONE("one block makes up over half the walls"),
	CHEAP_SHELL("walls mostly of dirt, sand or leaves"),
	UNREACHABLE("no way in on foot"),
	FLOATING("nothing on the ground leads to it"),
	EDGE("walls outside the claim");

	public final String reason;

	Reject(String reason) {
		this.reason = reason;
	}
}
