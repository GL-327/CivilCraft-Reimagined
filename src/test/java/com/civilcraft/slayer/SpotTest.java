package com.civilcraft.slayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class SpotTest {
	/** A flat floor at y=63 (solid up to and including y=62) with optional ceiling, water and a column filter. */
	private static class World implements Spot.Voxels {
		int floorTop = 63;
		int ceiling = Integer.MAX_VALUE;
		int waterBelow = Integer.MAX_VALUE;

		@Override
		public boolean solid(int x, int y, int z) {
			return y < floorTop && !fluid(x, y, z) || y >= ceiling;
		}

		@Override
		public boolean fluid(int x, int y, int z) {
			return y < floorTop && y >= waterBelow;
		}
	}

	@Test
	void standingOnOpenGroundUsesTheSpotUnderThePlayer() {
		BlockPos spot = Spot.find(new World(), 10, 63, -4);
		assertEquals(new BlockPos(10, 63, -4), spot);
	}

	@Test
	void aLowCaveCeilingLeavesNoSpot() {
		World cave = new World();
		cave.ceiling = 63 + 4;
		assertNull(Spot.find(cave, 0, 63, 0));
	}

	@Test
	void waterIsNeverASpot() {
		World lake = new World();
		lake.waterBelow = 60;
		assertNull(Spot.find(lake, 0, 63, 0));
	}

	@Test
	void aClearingNearbyIsFoundWhenTheSpotUnderThePlayerIsRoofed() {
		World world = new World() {
			@Override
			public boolean solid(int x, int y, int z) {
				// A 7-block roof overhead everywhere except a clearing a few blocks east.
				boolean roofed = x < 5 && y >= 66;
				return super.solid(x, y, z) || roofed;
			}
		};
		BlockPos spot = Spot.find(world, 0, 63, 0);
		assertNotNull(spot);
		assertTrue(spot.getX() >= 5, "spot " + spot);
		assertTrue(spot.distSqr(new BlockPos(0, 63, 0)) <= 12 * 12);
	}

	@Test
	void aGentleSlopeIsAcceptedAndASteepOneIsNot() {
		World gentle = new World() {
			@Override
			public boolean solid(int x, int y, int z) {
				return y < 63 + Math.floorDiv(x, 4) && !fluid(x, y, z);
			}
		};
		assertNotNull(Spot.find(gentle, 0, 63, 0));
		World cliffs = new World() {
			@Override
			public boolean solid(int x, int y, int z) {
				return y < 63 + 6 * Math.floorMod(x, 2);
			}
		};
		assertNull(Spot.find(cliffs, 0, 63, 0));
	}
}
