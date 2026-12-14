package com.civilcraft.world.tunnel.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.tunnel.Depth;
import org.junit.jupiter.api.Test;

class PressureTest {
	@Test
	void copyOneIsTheBase() {
		assertEquals(1.0, Pressure.damageFactor(1), 1.0E-9);
		assertEquals(1.0, Pressure.healthFactor(1), 1.0E-9);
		assertEquals("Mobs here hit at the base rate", Pressure.hitsLine(1));
	}

	@Test
	void damageHealthAndNamedMobsNeverFallWithDepth() {
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			assertTrue(Pressure.damageFactor(copy) >= Pressure.damageFactor(copy - 1), "damage at " + copy);
			assertTrue(Pressure.healthFactor(copy) >= Pressure.healthFactor(copy - 1), "health at " + copy);
			assertTrue(Pressure.namedChance(copy) >= Pressure.namedChance(copy - 1), "named at " + copy);
			assertTrue(Pressure.level(copy) >= Pressure.level(copy - 1), "level at " + copy);
		}
	}

	@Test
	void noCopyIsAStepAboveTheOneBefore() {
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			double step = Pressure.damageFactor(copy) / Pressure.damageFactor(copy - 1);
			assertTrue(step < 1.35, "damage jumps " + step + " at copy " + copy);
			double health = Pressure.healthFactor(copy) / Pressure.healthFactor(copy - 1);
			assertTrue(health < 1.2, "health jumps " + health + " at copy " + copy);
		}
	}

	@Test
	void theDeepestCopiesHitFarHarderThanTheFirst() {
		assertTrue(Pressure.damageFactor(100) > Pressure.damageFactor(25));
		assertTrue(Pressure.damageFactor(100) > Pressure.damageFactor(50));
		assertTrue(Pressure.namedChance(100) > 2 * Pressure.namedChance(1));
		assertTrue(Pressure.namedChance(100) <= 1);
	}

	@Test
	void numbersReadAsPlainText() {
		assertEquals("2.4", Pressure.times(2.4));
		assertEquals("13", Pressure.times(12.6));
		assertEquals("1", Pressure.times(1.02));
		String line = Pressure.hitsLine(40);
		assertTrue(line.startsWith("Mobs here hit ") && line.endsWith(" times harder"), line);
		assertFalse(Pressure.namedLine(50).isBlank());
	}
}
