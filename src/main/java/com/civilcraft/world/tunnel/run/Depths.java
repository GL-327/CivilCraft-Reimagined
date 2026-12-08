package com.civilcraft.world.tunnel.run;

/** What each copy is worth and how hard it hits, by depth (1 to 4). */
final class Depths {
	private static final int[] FIDELITY = {61, 38, 19, 4};
	private static final double[] MULTIPLIER = {1, 1.7, 2.8, 4.5};
	/** Level and tier of the bad copies. Depth 1 matches Ring II, depth 4 is past the Frontier's strongest roll. */
	private static final int[] MOB_LEVEL = {18, 32, 46, 62};
	private static final int[] MOB_TIER = {2, 4, 6, 8};

	private Depths() {
	}

	static int fidelity(int depth) {
		return FIDELITY[index(depth)];
	}

	/** What kills and the keeper add to the case are multiplied by this. */
	static double multiplier(int depth) {
		return MULTIPLIER[index(depth)];
	}

	static int mobLevel(int depth) {
		return MOB_LEVEL[index(depth)];
	}

	static int mobTier(int depth) {
		return MOB_TIER[index(depth)];
	}

	private static int index(int depth) {
		if (depth < 1 || depth > FIDELITY.length) {
			throw new IllegalArgumentException("There is no copy at depth " + depth);
		}
		return depth - 1;
	}
}
