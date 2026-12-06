package com.civilcraft.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.gather.PlacedMarks.Change;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

/** Plays the lifetime of a block through the same transitions the chunk hook applies. */
class PlacedMarksTest {
	/** One position of a chunk and what happens to it, the way PlacedBlocks.changed drives PlacedMarks. */
	private static void change(PlacedMarks marks, boolean wasTracked, boolean isTracked, boolean fromPiston) {
		boolean marked = marks.has(5, 12, -3);
		switch (PlacedMarks.onChange(marked, wasTracked, isTracked, fromPiston)) {
			case SET -> marks.add(5, 12, -3);
			case CLEAR -> marks.remove(5, 12, -3);
			case KEEP -> {
			}
		}
	}

	@Test
	void aPlacedBlockStaysMarkedUntilItIsBroken() {
		PlacedMarks marks = new PlacedMarks();
		marks.add(5, 12, -3);
		assertTrue(marks.has(5, 12, -3));

		// Broken: the position becomes air.
		change(marks, true, false, false);

		assertFalse(marks.has(5, 12, -3));
		assertTrue(marks.isEmpty());
	}

	@Test
	void strippingAMarkedLogDoesNotLaunderIt() {
		PlacedMarks marks = new PlacedMarks();
		marks.add(5, 12, -3);
		change(marks, true, true, false);
		assertTrue(marks.has(5, 12, -3));
	}

	@Test
	void aMarkedBlockReplacedByAnythingElseLosesItsMark() {
		PlacedMarks marks = new PlacedMarks();
		marks.add(5, 12, -3);
		change(marks, true, false, false);
		assertFalse(marks.has(5, 12, -3));
	}

	@Test
	void aBlockAPistonJustLandedIsMarkedEvenIfItWasNatural() {
		PlacedMarks marks = new PlacedMarks();
		change(marks, false, true, true);
		assertTrue(marks.has(5, 12, -3));
		// What the piston lands that is not farmable stays unmarked.
		PlacedMarks other = new PlacedMarks();
		change(other, false, false, true);
		assertTrue(other.isEmpty());
	}

	@Test
	void unmarkedBlocksAreLeftAlone() {
		assertEquals(Change.KEEP, PlacedMarks.onChange(false, true, false, false));
		assertEquals(Change.KEEP, PlacedMarks.onChange(false, false, true, false));
	}

	@Test
	void positionsInTheChunkDoNotCollide() {
		PlacedMarks marks = new PlacedMarks();
		marks.add(0, -64, 0);
		marks.add(15, 319, 15);
		marks.add(16, 0, 0);
		assertEquals(3, marks.size());
		assertTrue(marks.has(32, 0, 16), "only the position inside the chunk counts");
		assertFalse(marks.has(1, 0, 0));
		marks.remove(15, 319, 15);
		assertEquals(2, marks.size());
	}

	@Test
	void marksSurviveTheChunkBeingSaved() {
		PlacedMarks marks = new PlacedMarks();
		marks.add(3, 70, 4);
		marks.add(15, -20, 0);

		var json = PlacedMarks.CODEC.encodeStart(JsonOps.INSTANCE, marks).getOrThrow();
		PlacedMarks loaded = PlacedMarks.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();

		assertEquals(2, loaded.size());
		assertTrue(loaded.has(3, 70, 4));
		assertTrue(loaded.has(15, -20, 0));
	}
}
