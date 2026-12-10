package com.civilcraft.world.tunnel;

/**
 * How worn one copy is at a spot. A copy is strongest at its point of entry, so the ground right around the tunnel holds
 * together better and the far edges are a little worse than the copy's own number. The seed is the world's own, the same
 * in every copy, so a fault that appears in one copy is still there in every copy below it.
 */
record Wear(int copy, long seed, int entryX, int entryZ) {
	double copyWear() {
		return Depth.wear(copy);
	}

	double at(int x, int z) {
		double distance = Math.sqrt((double) (x - entryX) * (x - entryX) + (double) (z - entryZ) * (z - entryZ));
		return Depth.wear(copy, distance) * (0.4 + 0.6 * Depth.smoothstep(8, 80, distance));
	}
}
