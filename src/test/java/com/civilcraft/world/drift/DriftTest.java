package com.civilcraft.world.drift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.RecordComponent;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class DriftTest {
	private static final long SEED = 8_675_309L;
	private static final int SEA = 63, FLOOR = -56, CEILING = 312;

	@Test
	void fullFidelityLeavesEveryColumnAlone() {
		Drift drift = new Drift(SEED);
		SplittableRandom random = new SplittableRandom(1);
		for (double fidelity : new double[] {100, 99, 97.5, Drift.UNTOUCHED}) {
			assertTrue(Drift.Strength.at(fidelity).none());
			for (int i = 0; i < 20_000; i++) {
				int x = random.nextInt(-200_000, 200_000), z = random.nextInt(-200_000, 200_000);
				int surface = random.nextInt(-60, 310);
				assertEquals(surface, drift.target(fidelity, x, z, surface, SEA, FLOOR, CEILING), "column " + x + ", " + z);
				assertFalse(drift.hole(fidelity, x, z));
				assertNull(drift.slab((px, pz) -> fidelity, x, z));
				assertEquals(0, drift.misalign(fidelity, x >> 4, z >> 4));
				assertNull(drift.strip(fidelity, x >> 4, z >> 4));
			}
		}
	}

	@Test
	void everyFaultIsZeroAtFullFidelityAndNeverWeakensAsItFalls() throws ReflectiveOperationException {
		RecordComponent[] parts = Drift.Strength.class.getRecordComponents();
		Drift.Strength top = Drift.Strength.at(100);
		for (RecordComponent part : parts) {
			assertEquals(0.0, (double) part.getAccessor().invoke(top), part.getName());
		}
		Drift.Strength last = top;
		for (double fidelity = 100; fidelity >= 0; fidelity -= 0.25) {
			Drift.Strength now = Drift.Strength.at(fidelity);
			for (RecordComponent part : parts) {
				double before = (double) part.getAccessor().invoke(last), after = (double) part.getAccessor().invoke(now);
				assertTrue(after >= before, part.getName() + " fell from " + before + " to " + after + " at fidelity " + fidelity);
			}
			last = now;
		}
	}

	@Test
	void lowFidelityChangesTheGroundAndTheLowestTearsIt() {
		Drift drift = new Drift(SEED);
		int moved = 0, strips = 0, slabs = 0, holes = 0;
		for (int x = 0; x < 4096; x += 7) {
			for (int z = 0; z < 4096; z += 13) {
				if (Math.abs(drift.target(25, x, z, 80, SEA, FLOOR, CEILING) - 80) >= 4) {
					moved++;
				}
				if (drift.slab((px, pz) -> 25, x, z) != null) {
					slabs++;
				}
				if (drift.hole(3, x, z)) {
					holes++;
				}
			}
		}
		for (int cx = 0; cx < 64; cx++) {
			for (int cz = 0; cz < 64; cz++) {
				if (drift.strip(25, cx, cz) != null) {
					strips++;
				}
			}
		}
		assertTrue(moved > 1000, "only " + moved + " columns moved at fidelity 25");
		assertTrue(slabs > 0 && strips > 0 && holes > 0, slabs + " slabs, " + strips + " strips, " + holes + " holes");
	}

	@Test
	void reliefGrowsAsFidelityFalls() {
		Drift drift = new Drift(SEED);
		double previous = 0;
		for (double fidelity : new double[] {90, 75, 50, 25, 0}) {
			double spread = 0;
			for (int x = 0; x < 8192; x += 37) {
				spread += Math.abs(drift.target(fidelity, x, 512, 100, SEA, FLOOR, CEILING) - 100);
			}
			assertTrue(spread > previous, "fidelity " + fidelity + " moved less than the fidelity above it");
			previous = spread;
		}
	}

	@Test
	void neighboursDoNotTearAtGentleFidelity() {
		Drift drift = new Drift(SEED);
		for (int z = 0; z < 2000; z += 50) {
			double before = drift.target(90, 0, z, 70, SEA, FLOOR, CEILING);
			for (int x = 1; x < 2000; x++) {
				double now = drift.target(90, x, z, 70, SEA, FLOOR, CEILING);
				assertTrue(Math.abs(now - before) < 3, "a step of " + (now - before) + " at " + x + ", " + z);
				before = now;
			}
		}
	}

	@Test
	void sameEveryTime() {
		Drift a = new Drift(SEED), b = new Drift(SEED);
		for (int x = -500; x < 500; x += 3) {
			assertEquals(a.target(30, x, x * 7, 90, SEA, FLOOR, CEILING), b.target(30, x, x * 7, 90, SEA, FLOOR, CEILING));
			assertEquals(a.slab((px, pz) -> 30, x, -x), b.slab((px, pz) -> 30, x, -x));
		}
	}

	@Test
	void heightsStayInsideTheWorld() {
		Drift drift = new Drift(SEED);
		for (int x = 0; x < 20_000; x += 11) {
			double t = drift.target(0, x, -x, 300, SEA, FLOOR, CEILING);
			assertTrue(t <= CEILING && t >= FLOOR, "height " + t);
			t = drift.target(0, x, x, -50, SEA, FLOOR, CEILING);
			assertTrue(t <= CEILING && t >= FLOOR, "height " + t);
		}
	}

	@Test
	void biomePatchesOnlyAtLowFidelityAndMoreTheLowerItIs() {
		assertEquals(0, DriftBiomes.chance(100));
		assertEquals(0, DriftBiomes.chance(DriftBiomes.FIRST));
		double last = 0;
		int reach = 0;
		for (double fidelity = 100; fidelity >= 0; fidelity -= 0.5) {
			assertTrue(DriftBiomes.chance(fidelity) >= last);
			assertTrue(DriftBiomes.reach(fidelity) >= reach);
			last = DriftBiomes.chance(fidelity);
			reach = DriftBiomes.reach(fidelity);
		}
		assertEquals(DriftBiomes.NAMES.size(), DriftBiomes.reach(0));
		int found = 0;
		for (int x = 0; x < 6000; x += 16) {
			for (int z = 0; z < 6000; z += 16) {
				assertEquals(-1, DriftBiomes.pick(SEED, x, z, (px, pz) -> 100));
				if (DriftBiomes.pick(SEED, x, z, (px, pz) -> 5) >= 0) {
					found++;
				}
			}
		}
		assertTrue(found > 0, "no patch at fidelity 5");
	}
}
