package com.civilcraft.items.ability.deepcopy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DeepCopyMathTest {
	@Test
	void theSecondCutHitsHarderWhereTheFirstLanded() {
		assertEquals(3, DoubledEdge.second(false));
		assertEquals(4.5, DoubledEdge.second(true));
	}

	@Test
	void theDroppedStripHasEdges() {
		assertTrue(GappedCleaver.onStrip(GappedCleaver.START + 1, 0));
		assertTrue(GappedCleaver.onStrip(GappedCleaver.START + 1, -GappedCleaver.HALF_WIDTH));
		assertFalse(GappedCleaver.onStrip(GappedCleaver.START - 0.1, 0));
		assertFalse(GappedCleaver.onStrip(GappedCleaver.START + GappedCleaver.LENGTH + 0.1, 0));
		assertFalse(GappedCleaver.onStrip(GappedCleaver.START + 3, GappedCleaver.HALF_WIDTH + 0.1));
	}

	@Test
	void aRewoundEnemyNeverKeepsWhatItHealed() {
		assertEquals(40f, RollbackShiv.rewound(40f, 90f));
		assertEquals(25f, RollbackShiv.rewound(40f, 25f));
	}

	@Test
	void eachRerunIsWeakerThanTheOneBefore() {
		assertTrue(RerunStaff.FIRST > RerunStaff.replay(0));
		assertTrue(RerunStaff.replay(0) > RerunStaff.replay(1));
		assertTrue(RerunStaff.replay(1) > RerunStaff.replay(2));
		assertEquals(RerunStaff.replay(2), RerunStaff.replay(9));
	}

	@Test
	void heldPositionNeedsAThirdOfYourHealthInOneHit() {
		assertFalse(DeepRelics.isBig(5, 20));
		assertTrue(DeepRelics.isBig(6, 20));
	}
}
