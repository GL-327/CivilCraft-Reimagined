package com.civilcraft.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BudgetTest {
	private int used;

	private void fill(int n) {
		SceneVfx.elementsChanged(n);
		used += n;
	}

	@AfterEach
	void release() {
		SceneVfx.elementsChanged(-used);
	}

	@Test
	void damageNumbersAreDroppedFirstThenCosmeticsAndEssentialsLast() {
		assertTrue(SceneVfx.admits(SceneVfx.Kind.NUMBER, 1));

		fill(SceneVfx.ELEMENT_BUDGET / 2);
		assertFalse(SceneVfx.admits(SceneVfx.Kind.NUMBER, 1));
		assertTrue(SceneVfx.admits(SceneVfx.Kind.COSMETIC, 100));

		fill(SceneVfx.ELEMENT_BUDGET / 2);
		assertFalse(SceneVfx.admits(SceneVfx.Kind.COSMETIC, 1));
		assertTrue(SceneVfx.admits(SceneVfx.Kind.ESSENTIAL, 100));

		fill(SceneVfx.ELEMENT_BUDGET);
		assertFalse(SceneVfx.admits(SceneVfx.Kind.ESSENTIAL, 1));
	}

	@Test
	void liveElementsTracksChanges() {
		int before = SceneVfx.liveElements();
		fill(7);
		assertEquals(before + 7, SceneVfx.liveElements());
	}
}
