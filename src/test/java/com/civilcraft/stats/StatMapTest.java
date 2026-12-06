package com.civilcraft.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatMapTest {
	@Test
	void missingStatsReadAsZero() {
		StatMap map = new StatMap();
		assertTrue(map.isEmpty());
		assertEquals(0, map.get(Stat.STRENGTH));
	}

	@Test
	void ofTakesPairs() {
		StatMap map = StatMap.of(Stat.STRENGTH, 20, Stat.CRIT_CHANCE, 2.5);
		assertEquals(20, map.get(Stat.STRENGTH));
		assertEquals(2.5, map.get(Stat.CRIT_CHANCE));
		assertFalse(map.isEmpty());
		assertThrows(IllegalArgumentException.class, () -> StatMap.of(Stat.STRENGTH));
	}

	@Test
	void addAddsAndAddAllMerges() {
		StatMap a = StatMap.of(Stat.STRENGTH, 10, Stat.DEFENSE, 5);
		a.add(Stat.STRENGTH, 5);
		a.addAll(StatMap.of(Stat.DEFENSE, 7, Stat.HEALTH, 100));
		assertEquals(15, a.get(Stat.STRENGTH));
		assertEquals(12, a.get(Stat.DEFENSE));
		assertEquals(100, a.get(Stat.HEALTH));
	}

	@Test
	void scaleMultipliesEverything() {
		StatMap map = StatMap.of(Stat.STRENGTH, 10, Stat.DEFENSE, 20).scale(1.5);
		assertEquals(15, map.get(Stat.STRENGTH));
		assertEquals(30, map.get(Stat.DEFENSE));
	}

	@Test
	void copyIsIndependent() {
		StatMap original = StatMap.of(Stat.STRENGTH, 10);
		StatMap copy = original.copy();
		copy.add(Stat.STRENGTH, 5);
		assertEquals(10, original.get(Stat.STRENGTH));
		assertEquals(15, copy.get(Stat.STRENGTH));
	}

	@Test
	void forEachSkipsZeroesInEnumOrder() {
		StatMap map = StatMap.of(Stat.DEFENSE, 4, Stat.HEALTH, 100, Stat.STRENGTH, 0);
		List<Stat> seen = new ArrayList<>();
		map.forEach((stat, value) -> seen.add(stat));
		assertEquals(List.of(Stat.HEALTH, Stat.DEFENSE), seen);
	}

	@Test
	void baseValuesMatchTheDesign() {
		assertEquals(100, Stat.HEALTH.base());
		assertEquals(30, Stat.CRIT_CHANCE.base());
		assertEquals(50, Stat.CRIT_DAMAGE.base());
		assertEquals(100, Stat.SPEED.base());
		assertEquals(0, Stat.DAMAGE.base());
		assertEquals("45%", Stat.CRIT_CHANCE.format(45));
		assertEquals("1,200", Stat.HEALTH.format(1200));
	}
}
