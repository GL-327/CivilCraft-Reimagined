package com.civilcraft.world.ore;

/** The plain arithmetic of where the ores are and what they give. No world, so tests can run it. */
public final class OreRules {
	private OreRules() {
	}

	/**
	 * How much of its full vein count an ore gets at a fidelity, from 1 down to its near share. It never rises as fidelity rises:
	 * the faithful land near the Capitol is the poorest and the worn copies are the richest.
	 */
	public static double share(VoidOre ore, double fidelity) {
		if (fidelity <= ore.fullBelow) {
			return 1;
		}
		if (fidelity >= ore.goneAbove) {
			return ore.nearShare;
		}
		double t = (fidelity - ore.fullBelow) / (ore.goneAbove - ore.fullBelow);
		return 1 + (ore.nearShare - 1) * t;
	}

	/** Veins to try in one chunk. {@code roll} is a random number from 0 to 1 that decides the fraction. */
	public static int veins(VoidOre ore, double fidelity, double roll) {
		double expected = ore.veins * share(ore, fidelity);
		int whole = (int) expected;
		return roll < expected - whole ? whole + 1 : whole;
	}

	/** The lowest and highest block an ore may sit at in a world that goes from {@code worldMin} to {@code worldMax}. */
	public static int[] band(VoidOre ore, int worldMin, int worldMax) {
		return new int[] {Math.max(ore.minY, worldMin + 1), Math.min(ore.maxY, worldMax - 2)};
	}

	/** How many pieces one block gives. {@code roll} is from 0 to 1. */
	public static int drop(VoidOre ore, double roll) {
		return ore.dropMin + (int) Math.floor(roll * (ore.dropMax - ore.dropMin + 1));
	}

	/** Whether a tool of this tier can cut an ore that needs {@code needed}. */
	public static boolean canCut(int toolTier, int needed) {
		return toolTier >= needed;
	}
}
