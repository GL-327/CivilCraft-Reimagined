package com.civilcraft.slayer.understudy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TraitsTest {
	@Test
	void stayingFarLearnsTheLungeOnce() {
		Traits traits = new Traits();
		for (int i = 0; i < Traits.FAR_TICKS - 1; i++) {
			assertFalse(traits.distance(Traits.FAR + 1));
		}
		assertTrue(traits.distance(Traits.FAR + 1));
		assertTrue(traits.lunge());
		assertFalse(traits.distance(Traits.FAR + 1));
	}

	@Test
	void comingCloseUnlearnsProgressTwiceAsFastAsItBuilt() {
		Traits traits = new Traits();
		for (int i = 0; i < 200; i++) {
			traits.distance(30);
		}
		for (int i = 0; i < 100; i++) {
			traits.distance(3);
		}
		for (int i = 0; i < 99; i++) {
			assertFalse(traits.distance(30));
		}
		assertFalse(traits.lunge());
	}

	@Test
	void stayingInTheAirLearnsTheSlam() {
		Traits traits = new Traits();
		for (int i = 0; i < Traits.AIR_TICKS - 1; i++) {
			assertFalse(traits.feet(true));
		}
		assertTrue(traits.feet(true));
		assertTrue(traits.slam());
	}

	@Test
	void shortHopsDoNotTeachTheSlam() {
		Traits traits = new Traits();
		for (int i = 0; i < 200; i++) {
			traits.feet(true);
			traits.feet(false);
			traits.feet(false);
			assertFalse(traits.slam());
		}
	}

	@Test
	void heavyHealingInsideTheWindowLearnsWound() {
		Traits traits = new Traits();
		assertFalse(traits.healed(0, 0.2));
		assertFalse(traits.healed(60, 0.2));
		assertTrue(traits.healed(120, 0.2));
		assertTrue(traits.wound());
	}

	@Test
	void healingSpreadOverTooLongDoesNotCount() {
		Traits traits = new Traits();
		for (int tick = 0; tick < 3_000; tick += 150) {
			assertFalse(traits.healed(tick, 0.2));
		}
		assertFalse(traits.wound());
	}

	@Test
	void absorbedHitsRaiseTrueDamageEverySixthHitUpToFourRanks() {
		Traits traits = new Traits();
		int ranks = 0;
		for (int i = 0; i < 100; i++) {
			if (traits.hit(1_000, 100)) {
				ranks++;
			}
		}
		assertEquals(Traits.MAX_TRUE_RANK, ranks);
		assertEquals(Traits.MAX_TRUE_RANK, traits.trueRank());
		assertEquals(0.08, traits.trueShare(), 1e-9);
	}

	@Test
	void hitsThatGetThroughDoNotCount() {
		Traits traits = new Traits();
		for (int i = 0; i < 50; i++) {
			assertFalse(traits.hit(1_000, 300));
		}
		assertEquals(0, traits.trueRank());
	}

	@Test
	void theLimitOfAbsorbedIsAQuarter() {
		Traits traits = new Traits();
		for (int i = 0; i < 5; i++) {
			traits.hit(1_000, 250);
		}
		assertTrue(traits.hit(1_000, 250));
	}
}
