package com.civilcraft.items.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class CuriosTest {
	@Test
	void onlyTieredMobsCarryOne() {
		assertNull(Curios.forTier(3, 0.5));
		assertEquals(0, Curios.chance(3));
		assertEquals(0.01, Curios.chance(4), 1e-9);
		assertEquals(0.04, Curios.chance(10), 1e-9);
		assertEquals(Curios.chance(10), Curios.chance(40), 1e-9);
	}

	@Test
	void theFurtherOutTheStrangerTheFind() {
		// Tier 4 only ever gives the two plainest.
		assertEquals("seedless_apple", Curios.forTier(4, 0.0));
		assertEquals("almost_bread", Curios.forTier(4, 0.999));
		// Tier 10 can give anything, and the strangest only on the very best rolls.
		assertEquals("seedless_apple", Curios.forTier(10, 0.0));
		assertEquals("faceless_portrait", Curios.forTier(10, 0.999));
		assertEquals("seedless_apple", Curios.forTier(10, 0.2));
		// Each tier reaches further down the list than the one before.
		assertEquals("twice_fletched_arrow", Curios.forTier(5, 0.999));
		assertEquals("quiet_bell", Curios.forTier(7, 0.999));
		for (int tier = 4; tier <= 30; tier++) {
			for (double roll = 0; roll < 1; roll += 0.01) {
				assertTrue(Curios.is(Curios.forTier(tier, roll)));
			}
		}
		assertEquals(Curios.IDS.size(), new HashSet<>(Curios.IDS).size());
		assertFalse(Curios.is("feral_essence"));
	}
}
