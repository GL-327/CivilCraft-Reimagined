package com.civilcraft.settlement.scan;

/** Block positions and chunk keys packed into longs, so the scanner needs no Minecraft types. */
public final class Cells {
	private Cells() {
	}

	public static long pack(int x, int y, int z) {
		return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | ((y + 2048) & 0xFFF);
	}

	public static int x(long packed) {
		return (int) (packed >> 38);
	}

	public static int z(long packed) {
		return (int) (packed << 26 >> 38);
	}

	public static int y(long packed) {
		return (int) (packed & 0xFFF) - 2048;
	}

	public static long chunk(int chunkX, int chunkZ) {
		return (chunkX & 0xFFFFFFFFL) | ((long) chunkZ << 32);
	}

	public static int chunkX(long chunk) {
		return (int) chunk;
	}

	public static int chunkZ(long chunk) {
		return (int) (chunk >> 32);
	}
}
