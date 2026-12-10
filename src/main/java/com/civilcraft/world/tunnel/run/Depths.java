package com.civilcraft.world.tunnel.run;

import com.civilcraft.world.tunnel.Depth;

/** What each step of a run is worth and how hard it hits, by step (1 to 4). Step n is built in copy {@link Depth#runStop}. */
final class Depths {
	private static final double[] MULTIPLIER = {1, 1.7, 2.8, 4.5};
	/** Level and tier of the bad copies. Depth 1 matches Ring II, depth 4 is past the Frontier's strongest roll. */
	private static final int[] MOB_LEVEL = {18, 32, 46, 62};
	private static final int[] MOB_TIER = {2, 4, 6, 8};

	private Depths() {
	}

	static int fidelity(int depth) {
		return Depth.fidelity(Depth.runStop(depth));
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
		if (depth < 1 || depth > MULTIPLIER.length) {
			throw new IllegalArgumentException("There is no copy at depth " + depth);
		}
		return depth - 1;
	}
}
