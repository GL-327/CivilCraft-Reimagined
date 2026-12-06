package com.civilcraft.world.capitol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class CapitolRingTest {
	@Test
	void spotsSitOnTheRingAndFaceTheCentre() {
		List<CapitolRing.Spot> spots = CapitolRing.spots(100, -50, 12, 9);
		assertEquals(12, spots.size());
		for (CapitolRing.Spot spot : spots) {
			double distance = Math.hypot(spot.x() - 100, spot.z() + 50);
			assertEquals(9, distance, 0.8);
			// The facing arrow must point toward the centre, not away or sideways.
			double toward = spot.facing().getStepX() * (100 - spot.x()) + spot.facing().getStepZ() * (-50 - spot.z());
			assertTrue(toward > 0, spot.toString());
		}
	}

	@Test
	void firstSpotIsDueSouthAndNeighboursNeverShareABlock() {
		List<CapitolRing.Spot> spots = CapitolRing.spots(0, 0, 20, CapitolRing.radiusFor(20, 96));
		assertEquals(0, spots.get(0).x());
		assertTrue(spots.get(0).z() > 0);
		assertEquals(Direction.NORTH, spots.get(0).facing());
		Set<Long> seen = new HashSet<>();
		for (CapitolRing.Spot spot : spots) {
			assertTrue(seen.add(BlockPos.asLong(spot.x(), 0, spot.z())), "duplicate " + spot);
		}
	}

	@Test
	void radiusGrowsWithCountButStaysInsideTheCapitol() {
		assertEquals(6, CapitolRing.radiusFor(2, 96));
		assertTrue(CapitolRing.radiusFor(40, 96) > CapitolRing.radiusFor(12, 96));
		assertEquals(36, CapitolRing.radiusFor(500, 40));
		assertEquals(1, CapitolRing.radiusFor(5, 5));
	}

	@Test
	void singleStationAndEmptyKit() {
		assertEquals(1, CapitolRing.spots(0, 0, 1, 6).size());
		assertTrue(CapitolRing.spots(0, 0, 0, 6).isEmpty());
	}

	@Test
	void inwardPicksTheDominantAxis() {
		assertEquals(Direction.EAST, CapitolRing.inward(5, 2));
		assertEquals(Direction.WEST, CapitolRing.inward(-5, 2));
		assertEquals(Direction.SOUTH, CapitolRing.inward(1, 4));
		assertEquals(Direction.NORTH, CapitolRing.inward(1, -4));
		assertEquals(Direction.NORTH, CapitolRing.inward(-3, -3));
	}

	@Test
	void capitolIsACylinderAroundTheCentre() {
		BlockPos centre = new BlockPos(10, 70, 10);
		assertTrue(Capitol.within(centre, 96, new BlockPos(10, -60, 10)));
		assertTrue(Capitol.within(centre, 96, new BlockPos(106, 300, 10)));
		assertFalse(Capitol.within(centre, 96, new BlockPos(107, 70, 10)));
		assertFalse(Capitol.within(centre, 96, new BlockPos(80, 70, 80)));
	}
}
