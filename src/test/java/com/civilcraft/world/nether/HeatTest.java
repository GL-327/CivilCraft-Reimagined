package com.civilcraft.world.nether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeatTest {
	private static final double EPS = 1e-9;

	@Test
	void theOpenWastesTakeAFewMinutesToReachTheTop() {
		double gain = Heat.gain(Nether.Zone.WASTES, false, false, false, false, 0);
		assertEquals(Heat.BASE, gain, EPS);
		double seconds = Heat.MAX / gain;
		assertTrue(seconds > 180 && seconds < 360, "seconds to the top: " + seconds);
	}

	@Test
	void basaltLavaAndFireAllMakeItWorse() {
		double wastes = Heat.gain(Nether.Zone.WASTES, false, false, false, false, 0);
		assertTrue(Heat.gain(Nether.Zone.DELTAS, false, false, false, false, 0) > wastes);
		assertTrue(Heat.gain(Nether.Zone.VALLEY, false, false, false, false, 0) < wastes);
		assertEquals(wastes + Heat.BY_LAVA, Heat.gain(Nether.Zone.WASTES, true, false, false, false, 0), EPS);
		assertEquals(wastes + Heat.BURNING, Heat.gain(Nether.Zone.WASTES, false, true, false, false, 0), EPS);
	}

	@Test
	void fireResistanceAFlaskAndGearEachTakeTheirShare() {
		double wastes = Heat.gain(Nether.Zone.WASTES, false, false, false, false, 0);
		assertEquals(wastes / 2, Heat.gain(Nether.Zone.WASTES, false, false, true, false, 0), EPS);
		assertEquals(wastes / 4, Heat.gain(Nether.Zone.WASTES, false, false, true, true, 0), EPS);
		assertEquals(wastes * 0.6, Heat.gain(Nether.Zone.WASTES, false, false, false, false, 0.4), EPS);
		assertEquals(0, Heat.gain(Nether.Zone.DELTAS, true, true, false, false, 1), EPS);
		assertEquals(0, Heat.gain(Nether.Zone.DELTAS, true, true, false, false, 3), EPS);
	}
}