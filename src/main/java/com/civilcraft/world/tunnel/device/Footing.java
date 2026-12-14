package com.civilcraft.world.tunnel.device;

/** Whether a spot is somewhere a player can be set down. Kept apart from the world so the rule can be tested. */
public final class Footing {
	private Footing() {
	}

	/**
	 * A spot is fine when the feet and head have room, the block under it is solid and dry, nothing there burns or pricks and
	 * it is well inside the height of the world.
	 */
	public static boolean ok(boolean feetClear, boolean headClear, boolean groundSolid, boolean wet, boolean hazard, int y, int minY, int maxY) {
		return feetClear && headClear && groundSolid && !wet && !hazard && y > minY + 1 && y < maxY - 4;
	}
}
