package com.civilcraft.world.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.settlement.scan.Claim;
import java.util.List;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EventSitesTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static double distance(EventSites.Spot spot, int spawnX, int spawnZ) {
		return Math.hypot(spot.x() - spawnX, spot.z() - spawnZ);
	}

	@Test
	void bossBandsAreTheRingsOfTheCatalog() {
		assertEquals(1_500, EventSites.Band.RING_II.min());
		assertEquals(3_000, EventSites.Band.RING_II.max());
		assertEquals(1_500, EventSites.Band.RING_II_III.min());
		assertEquals(6_000, EventSites.Band.RING_II_III.max());
		assertEquals(3_000, EventSites.Band.RING_III.min());
		assertEquals(6_000, EventSites.Band.RING_III.max());
		assertEquals(400, EventSites.Band.RING_I.min());
		assertEquals(1_500, EventSites.Band.RING_I.max());
		assertEquals(6_000, EventSites.Band.RING_IV.min());
		assertEquals("stone_colossus", WorldBosses.ALL.get(0).id());
		assertEquals(EventSites.Band.RING_II, WorldBosses.ALL.get(0).band());
		assertEquals(EventSites.Band.RING_II_III, WorldBosses.ALL.get(1).band());
		assertTrue(WorldBosses.ALL.get(1).high());
		assertEquals(EventSites.Band.RING_III, WorldBosses.ALL.get(2).band());
	}

	@Test
	void everyPickedSpotLiesInsideTheRingAroundSpawn() {
		Random random = new Random(7);
		for (int i = 0; i < 500; i++) {
			EventSites.Spot spot = EventSites.pick(random, 120, -300, EventSites.Band.RING_III, 1, s -> true);
			assertNotNull(spot);
			double distance = distance(spot, 120, -300);
			assertTrue(distance >= 2_999 && distance <= 6_001, "distance " + distance);
		}
	}

	@Test
	void pickingIsUniformOverTheAreaNotTheRadius() {
		Random random = new Random(11);
		int outerHalf = 0;
		int total = 4_000;
		double middle = Math.sqrt((1_500.0 * 1_500 + 3_000.0 * 3_000) / 2);
		for (int i = 0; i < total; i++) {
			EventSites.Spot spot = EventSites.pick(random, 0, 0, EventSites.Band.RING_II, 1, s -> true);
			if (distance(spot, 0, 0) > middle) {
				outerHalf++;
			}
		}
		assertTrue(Math.abs(outerHalf / (double) total - 0.5) < 0.05);
	}

	@Test
	void aSpotNearAClaimIsRefusedAndTheSearchMovesOn() {
		List<Claim> claims = List.of(new Claim(2_000, 0, 150), new Claim(-2_000, 0, 150));
		assertFalse(EventSites.clearOfClaims(new EventSites.Spot(2_000 + 150 + 199, 0), claims, 200));
		assertTrue(EventSites.clearOfClaims(new EventSites.Spot(2_000 + 150 + 201, 0), claims, 200));
		assertFalse(EventSites.clearOfClaims(new EventSites.Spot(2_000, 100), claims, 200));
		Random random = new Random(3);
		for (int i = 0; i < 200; i++) {
			EventSites.Spot spot = EventSites.pick(random, 0, 0, EventSites.Band.RING_II, 100, s -> EventSites.clearOfClaims(s, claims, 200));
			assertNotNull(spot);
			assertTrue(EventSites.clearOfClaims(spot, claims, 200));
		}
	}

	@Test
	void anImpossibleRuleGivesUpInsteadOfLooping() {
		assertNull(EventSites.pick(new Random(1), 0, 0, EventSites.Band.RING_II, 25, s -> false));
	}

	@Test
	void compassPointsTheRightWayWithNorthAsMinusZ() {
		assertEquals("north", EventSites.compass(0, -100));
		assertEquals("east", EventSites.compass(100, 0));
		assertEquals("south", EventSites.compass(0, 100));
		assertEquals("west", EventSites.compass(-100, 0));
		assertEquals("north-east", EventSites.compass(100, -100));
		assertEquals("south-west", EventSites.compass(-100, 100));
	}
}
