package com.civilcraft.world.tunnel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.RecordComponent;
import org.junit.jupiter.api.Test;

class DepthTest {
	@Test
	void thereAreExactly124Copies() {
		assertEquals(124, Depth.COUNT);
		assertEquals(Depth.COUNT, Tunnel.DEPTHS);
		assertThrows(IllegalArgumentException.class, () -> Depth.wear(0));
		assertThrows(IllegalArgumentException.class, () -> Depth.wear(125));
	}

	@Test
	void fidelityFallsSmoothlyFromAlmostWholeToAlmostNothing() {
		assertEquals(99, Depth.fidelity(1));
		assertEquals(2, Depth.fidelity(Depth.LAST_OPEN));
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			int step = Depth.fidelity(copy - 1) - Depth.fidelity(copy);
			assertTrue(step >= 0 && step <= 2, "fidelity jumps by " + step + " at copy " + copy);
			double wearStep = Depth.wear(copy) - Depth.wear(copy - 1);
			assertTrue(wearStep > 0 && wearStep < 0.012, "wear jumps by " + wearStep + " at copy " + copy);
		}
	}

	@Test
	void theFirstCopyIsANormalWorldWithSmallFaults() {
		Depth.Faults first = Depth.Faults.at(Depth.wear(1));
		assertEquals(1, first.stretch(), 1e-9);
		assertEquals(0, first.terraceWeight(), 1e-9);
		assertEquals(0, first.repeatChance(), 1e-9);
		assertEquals(0, first.voidChance(), 1e-9);
		assertTrue(first.misalignChance() > 0 && first.misalignChance() < 0.01);
		assertTrue(first.paletteChance() > 0 && first.paletteChance() < 0.02);
		assertTrue(first.biomeSwapChance() > 0 && first.biomeSwapChance() < 0.02);
		assertTrue(first.misalignMax() <= 1.0001);
	}

	@Test
	void everyFaultGrowsWithDepthWithoutSuddenSteps() throws Exception {
		Depth.Faults first = Depth.Faults.at(0), last = Depth.Faults.at(1);
		for (RecordComponent field : Depth.Faults.class.getRecordComponents()) {
			double range = (double) field.getAccessor().invoke(last) - (double) field.getAccessor().invoke(first);
			assertTrue(range > 0, field.getName() + " does not grow");
			for (int copy = 2; copy <= Depth.COUNT; copy++) {
				double before = (double) field.getAccessor().invoke(Depth.Faults.at(Depth.wear(copy - 1)));
				double after = (double) field.getAccessor().invoke(Depth.Faults.at(Depth.wear(copy)));
				assertTrue(after >= before, field.getName() + " falls at copy " + copy);
				assertTrue(after - before <= 0.03 * range, field.getName() + " jumps at copy " + copy);
			}
		}
	}

	@Test
	void theDeepestCopyStillHoldsTogether() {
		Depth.Faults last = Depth.Faults.at(1);
		assertTrue(last.stretch() < 2);
		assertTrue(last.terraceWeight() < 1);
		assertTrue(last.floatChance() + last.sinkChance() < 1);
		assertTrue(last.misalignMax() <= 12);
	}

	@Test
	void groundIsWorseFurtherFromThePointOfEntry() {
		assertTrue(Depth.wear(10, 6_000) > Depth.wear(10, 0));
		assertEquals(1, Depth.wear(Depth.COUNT, 20_000), 1e-9);
		assertTrue(Depth.wear(1, 1_000_000) <= 0.12 + 1e-9);
	}

	@Test
	void mobsClimbGraduallyInLevelAndTier() {
		assertEquals(6, Depth.mobLevel(1), 1e-9);
		assertEquals(70, Depth.mobLevel(Depth.LAST_OPEN), 1e-9);
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			double step = Depth.mobLevel(copy) - Depth.mobLevel(copy - 1);
			assertTrue(step > 0 && step <= 1.5, "level jumps by " + step + " at copy " + copy);
			double before = Depth.wear(copy - 1), after = Depth.wear(copy);
			assertTrue(Depth.tierChance(after) > Depth.tierChance(before));
			assertTrue(Depth.maxTier(after, 10) >= Depth.maxTier(before, 10));
			assertTrue(Depth.sizeSpread(after) > Depth.sizeSpread(before));
		}
		assertEquals(1, Depth.maxTier(0, 10));
		assertEquals(10, Depth.maxTier(1, 10));
	}

	@Test
	void mobsGetStrangerTheDeeperTheyAre() {
		int shallow = 0, deep = 0;
		int samples = 4_000;
		for (int i = 0; i < samples; i++) {
			long hash = Depth.mix(i);
			int first = Depth.traits(hash, 0);
			assertEquals(first, Depth.traits(hash, 0));
			assertEquals(0, first & ~0b111, "only the mildest traits in copy 1");
			shallow += Integer.bitCount(first);
			deep += Integer.bitCount(Depth.traits(hash, 1));
		}
		// Nearly every mob in copy 1 is a little off; the deepest carry several faults each.
		assertTrue(shallow / (double) samples > 0.7 && shallow / (double) samples <= 1.0);
		assertTrue(deep / (double) samples > 3);
	}

	@Test
	void runsStopAtFourCopiesAllTheWayDown() {
		assertEquals(4, Depth.runStops());
		for (int stage = 2; stage <= 4; stage++) {
			assertTrue(Depth.runStop(stage) > Depth.runStop(stage - 1));
		}
		assertEquals(Depth.LAST_OPEN, Depth.runStop(4));
		assertThrows(IllegalArgumentException.class, () -> Depth.runStop(5));
	}

	@Test
	void noiseIsRepeatableAndSmooth() {
		for (int x = 0; x < 200; x += 7) {
			double here = Depth.noise(42, x, 3, 32);
			assertEquals(here, Depth.noise(42, x, 3, 32));
			assertTrue(here >= 0 && here < 1);
			assertTrue(Math.abs(Depth.noise(42, x + 1, 3, 32) - here) < 0.15);
		}
	}
}
