package com.civilcraft.world.capitol;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;

/** Where the stations of the hub stand: an even ring around the centre, each one facing it. */
final class CapitolRing {
	record Spot(int x, int z, Direction facing) {
	}

	private static final int SPACING = 4;
	private static final int MIN_RADIUS = 6;

	private CapitolRing() {
	}

	/** Wide enough for about {@value #SPACING} blocks between neighbours, and inside the Capitol with a margin. */
	static int radiusFor(int count, int capitolRadius) {
		int wanted = (int) Math.ceil(count * (double) SPACING / (2 * Math.PI));
		return Math.max(1, Math.min(Math.max(MIN_RADIUS, wanted), capitolRadius - 4));
	}

	/** {@code count} spots at {@code radius} from the centre, the first due south, going round evenly. */
	static List<Spot> spots(int centreX, int centreZ, int count, int radius) {
		List<Spot> spots = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			double angle = 2 * Math.PI * i / count;
			int x = centreX + (int) Math.round(Math.sin(angle) * radius);
			int z = centreZ + (int) Math.round(Math.cos(angle) * radius);
			spots.add(new Spot(x, z, inward(centreX - x, centreZ - z)));
		}
		return spots;
	}

	/** The compass direction that points most nearly along (dx, dz). */
	static Direction inward(int dx, int dz) {
		if (Math.abs(dx) > Math.abs(dz)) {
			return dx > 0 ? Direction.EAST : Direction.WEST;
		}
		return dz > 0 ? Direction.SOUTH : Direction.NORTH;
	}
}
