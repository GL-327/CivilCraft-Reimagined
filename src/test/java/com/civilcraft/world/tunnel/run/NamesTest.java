package com.civilcraft.world.tunnel.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class NamesTest {
	private static final String NAME = "GatherSworthy12";

	@Test
	void theSameSeedGivesTheSameName() {
		for (int depth = 1; depth <= 4; depth++) {
			assertEquals(Names.name(NAME, depth, 99), Names.name(NAME, depth, 99));
			assertEquals(Names.sign("ORIGIN", depth, 99), Names.sign("ORIGIN", depth, 99));
		}
	}

	@Test
	void aShuffledNameKeepsItsLetters() {
		for (int depth = 1; depth <= 4; depth++) {
			assertEquals(sorted(NAME), sorted(Names.name(NAME, depth, 5)));
			assertEquals(sorted("ORIGIN"), sorted(Names.sign("ORIGIN", depth, 5)));
		}
	}

	@Test
	void fromDepthTwoItIsNeverTheOriginal() {
		for (long seed = 0; seed < 2_000; seed++) {
			for (int depth = 2; depth <= 4; depth++) {
				assertNotEquals(NAME, Names.name(NAME, depth, seed));
				assertNotEquals("Bob", Names.name("Bob", depth, seed));
				assertNotEquals("ORIGIN", Names.sign("ORIGIN", depth, seed));
			}
		}
		assertNotEquals("eee", Names.name("eee", 2, 1));
	}

	@Test
	void everyDepthIsFurtherFromTheOriginalThanTheLast() {
		double[] name = new double[5];
		double[] sign = new double[5];
		int seeds = 400;
		for (long seed = 0; seed < seeds; seed++) {
			for (int depth = 1; depth <= 4; depth++) {
				name[depth] += wrong(NAME, Names.name(NAME, depth, seed)) / (double) seeds;
				sign[depth] += wrong("ORIGIN", Names.sign("ORIGIN", depth, seed)) / (double) seeds;
			}
		}
		for (int depth = 2; depth <= 4; depth++) {
			assertTrue(name[depth] > name[depth - 1], "names at depth " + depth);
			assertTrue(sign[depth] > sign[depth - 1], "signs at depth " + depth);
		}
	}

	@Test
	void theFirstSignIsStillRight() {
		assertEquals("ORIGIN", Names.sign("ORIGIN", 1, 12));
	}

	private static int wrong(String original, String copy) {
		int count = 0;
		for (int i = 0; i < original.length(); i++) {
			if (original.charAt(i) != copy.charAt(i)) {
				count++;
			}
		}
		return count;
	}

	private static String sorted(String text) {
		char[] letters = text.toCharArray();
		Arrays.sort(letters);
		return new String(letters);
	}
}
