package com.civilcraft.world.miscopy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mobs.Danger;
import java.util.List;
import org.junit.jupiter.api.Test;

class MiscopyRulesTest {
	@Test
	void sizeRangeWidensAsFidelityFalls() {
		assertEquals(1.0, MiscopyRules.scale(100, 0.6, 1), 1e-9);
		assertEquals(1.288, MiscopyRules.scale(52, 0.6, 1), 1e-9);
		assertEquals(0.712, MiscopyRules.scale(52, 0.6, -1), 1e-9);
		assertEquals(1.0, MiscopyRules.scale(52, 0.6, 0), 1e-9);
		assertEquals(1.414, MiscopyRules.scale(31, 0.6, 5), 1e-9);
	}

	@Test
	void watcherChanceIsWrongnessTimesFactor() {
		assertEquals(0, MiscopyRules.watcherChance(100, 0.15));
		assertEquals(0.072, MiscopyRules.watcherChance(52, 0.15), 1e-9);
		assertEquals(0.1035, MiscopyRules.watcherChance(31, 0.15), 1e-9);
	}

	@Test
	void floatersAreDeterministic() {
		for (int i = -20; i < 20; i++) {
			assertEquals(MiscopyRules.floater(i, 7 - i, 31, 0.25), MiscopyRules.floater(i, 7 - i, 31, 0.25));
		}
	}

	@Test
	void noFloatersAtFullFidelity() {
		for (int x = -100; x < 100; x++) {
			for (int z = -100; z < 100; z++) {
				assertNull(MiscopyRules.floater(x, z, 100, 0.25));
			}
		}
	}

	@Test
	void floaterDensityFollowsFidelity() {
		for (int fidelity : new int[] {96, 74, 52, 31}) {
			int hits = 0;
			int total = 200 * 200;
			for (int x = 0; x < 200; x++) {
				for (int z = 0; z < 200; z++) {
					if (MiscopyRules.floater(x, z, fidelity, 0.25) != null) {
						hits++;
					}
				}
			}
			double expected = (100 - fidelity) / 100.0 * 0.25;
			assertEquals(expected, hits / (double) total, 0.012, "fidelity " + fidelity);
		}
	}

	@Test
	void floatersStayInsideTheirLimits() {
		for (int x = 0; x < 300; x++) {
			for (int z = 0; z < 300; z++) {
				MiscopyRules.Floater f = MiscopyRules.floater(x, z, 0, 0.25);
				if (f == null) {
					continue;
				}
				assertTrue(f.localX() >= 0 && f.localX() < 16 && f.localZ() >= 0 && f.localZ() < 16);
				assertTrue(f.lift() >= 3 && f.lift() <= 9);
				assertTrue(f.pieces().size() >= 1 && f.pieces().size() <= 3);
				assertTrue(Math.abs(f.tiltX()) <= 6 && Math.abs(f.tiltZ()) <= 6);
			}
		}
	}

	@Test
	void thirtyTwoPegsAtTheRightDistances() {
		List<MiscopyRules.Peg> pegs = MiscopyRules.pegs(100, -50);
		assertEquals(32, pegs.size());
		for (MiscopyRules.Peg peg : pegs) {
			double actual = Math.hypot(peg.x() - 100, peg.z() + 50);
			assertEquals(peg.distance(), actual, 1.0);
			assertEquals(Danger.fidelity(peg.distance()), peg.fidelity());
		}
		MiscopyRules.Peg north = pegs.getFirst();
		assertEquals("N", north.compass());
		assertEquals(100, north.x());
		assertEquals(-450, north.z());
		assertEquals("&8400 m  FIDELITY 96", north.labelBottom());
		assertEquals("&7MFLUX SURVEY", north.labelTop());
		assertNotNull(pegs.get(31));
		assertEquals(6_000, pegs.get(31).distance());
	}

	@Test
	void sunriseRisesFallsAndRisesAgain() {
		long start = 23_100;
		int duration = 240;
		assertEquals(start, MiscopyRules.sunriseClock(start, duration, 0));
		assertEquals(start + duration, MiscopyRules.sunriseClock(start, duration, duration));
		long peak = MiscopyRules.sunriseClock(start, duration, 72);
		long trough = MiscopyRules.sunriseClock(start, duration, 132);
		assertTrue(peak > start + 1_000);
		assertTrue(trough < start - 700);
		assertTrue(MiscopyRules.sunriseClock(start, duration, 200) > trough);
	}

	@Test
	void dawnWindowIsOnePerDay() {
		assertTrue(MiscopyRules.isDawn(23_100));
		assertTrue(MiscopyRules.isDawn(24_000 * 5 + 23_100));
		assertTrue(!MiscopyRules.isDawn(6_000));
		assertTrue(!MiscopyRules.isDawn(23_160));
	}
}
