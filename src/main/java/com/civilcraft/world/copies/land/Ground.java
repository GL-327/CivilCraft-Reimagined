package com.civilcraft.world.copies.land;

/** The original world's ground, as a copy can read it. */
public interface Ground {
	/** The top solid block at a spot, water and plants aside. */
	int height(int x, int z);

	/** Lays the original's rock and water at {@code (x, z)} into {@code into}, wherever that column stands. There is no soil on it. */
	void column(int x, int z, Column into);
}
