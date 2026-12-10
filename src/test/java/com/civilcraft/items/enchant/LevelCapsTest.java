package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LevelCapsTest {
	@Test
	void capsFollowTheCost() {
		// Up to 30 the vanilla maximum.
		assertEquals(5, LevelCaps.cap("sharpness", 5, 1));
		assertEquals(5, LevelCaps.cap("sharpness", 5, 30));
		assertEquals(3, LevelCaps.cap("unbreaking", 3, 30));
		// Up to two more by 60.
		assertEquals(6, LevelCaps.cap("sharpness", 5, 45));
		assertEquals(7, LevelCaps.cap("sharpness", 5, 60));
		assertEquals(5, LevelCaps.cap("unbreaking", 3, 60));
		assertEquals(6, LevelCaps.cap("protection", 4, 60));
		// Up to double by 90, and never further.
		assertEquals(10, LevelCaps.cap("sharpness", 5, 90));
		assertEquals(10, LevelCaps.cap("power", 5, 200));
		assertEquals(6, LevelCaps.cap("unbreaking", 3, 90));
		assertEquals(8, LevelCaps.cap("protection", 4, 90));
		assertEquals(4, LevelCaps.cap("knockback", 2, 90));
		assertEquals(8, LevelCaps.cap("efficiency", 5, 75));
		for (int cost = 1; cost <= 90; cost++) {
			int cap = LevelCaps.cap("sharpness", 5, cost);
			assertTrue(cap >= 5 && cap <= 10 && cap >= LevelCaps.cap("sharpness", 5, cost - 1));
		}
	}

	@Test
	void singleLevelEnchantsNeverRise() {
		for (String id : new String[] {"mending", "infinity", "silk_touch", "aqua_affinity", "channeling", "flame", "multishot"}) {
			assertEquals(1, LevelCaps.cap(id, 1, 90));
			assertEquals(1, LevelCaps.cap(id, 1, 60));
		}
	}

	@Test
	void enchantsThatBreakPastALevelStopThere() {
		assertEquals(3, LevelCaps.cap("depth_strider", 3, 90));
		assertEquals(5, LevelCaps.cap("lure", 3, 90));
		assertEquals(4, LevelCaps.cap("quick_charge", 3, 90));
	}

	@Test
	void shelvesReachNinety() {
		assertEquals(14, LevelCaps.power(14, 30));
		assertEquals(15, LevelCaps.power(32, 0));
		assertEquals(30, LevelCaps.power(15, 15));
		assertEquals(45, LevelCaps.power(15, 48));
		// The top slot shows twice the shelf power whatever the rolls, like vanilla at 15 shelves.
		for (int eight = 0; eight < 8; eight++) {
			for (int spread = 0; spread <= 15; spread++) {
				assertEquals(30, LevelCaps.cost(2, 15, eight, spread));
			}
			assertEquals(60, LevelCaps.cost(2, 30, eight, 30));
			assertEquals(90, LevelCaps.cost(2, 45, eight, 0));
			assertEquals(90, LevelCaps.cost(2, 45, eight, 45));
			assertTrue(LevelCaps.cost(0, 45, eight, 45) <= 30);
			assertTrue(LevelCaps.cost(1, 45, eight, 45) < 90);
		}
		// More shelves than the rings hold still stop at 90.
		assertEquals(90, LevelCaps.cost(2, 99, 7, 45));
	}

	@Test
	void raisedLevelsStayBetweenTheRollAndTheCap() {
		assertEquals(3, LevelCaps.raise(3, 10, bound -> 0));
		assertEquals(10, LevelCaps.raise(3, 10, bound -> bound - 1));
		assertEquals(7, LevelCaps.raise(7, 7, bound -> bound - 1));
		assertEquals(7, LevelCaps.raise(7, 5, bound -> bound - 1));
		for (int roll = 0; roll < 8; roll++) {
			int fixed = roll;
			int level = LevelCaps.raise(4, 10, bound -> Math.min(fixed, bound - 1));
			assertTrue(level >= 4 && level <= 10);
		}
	}

	@Test
	void anvilsNeverMakeOrRaiseOverMaxLevels() {
		// Vanilla combining below the maximum.
		assertEquals(2, LevelCaps.anvil(1, 1, 5));
		assertEquals(5, LevelCaps.anvil(4, 4, 5));
		assertEquals(5, LevelCaps.anvil(5, 5, 5));
		assertEquals(4, LevelCaps.anvil(2, 4, 5));
		// A sacrifice or book past the maximum gives no more than the maximum.
		assertEquals(5, LevelCaps.anvil(0, 9, 5));
		assertEquals(5, LevelCaps.anvil(3, 7, 5));
		// The base item keeps its table level: two over-max items never climb, and a lower book never cuts it.
		assertEquals(7, LevelCaps.anvil(7, 7, 5));
		assertEquals(7, LevelCaps.anvil(7, 9, 5));
		assertEquals(7, LevelCaps.anvil(7, 5, 5));
		assertEquals(6, LevelCaps.anvil(6, 0, 3));
	}
}
