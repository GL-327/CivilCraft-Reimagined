package com.civilcraft.world.tunnel.run;

import java.util.SplittableRandom;

/**
 * Letters that did not come through in order. Each depth applies more of the same run of swaps, so a name is further
 * from the original at every step and the same seed always gives the same word.
 */
final class Names {
	private static final int[] NAME_SWAPS = {1, 3, 7, 16};
	private static final int[] SIGN_SWAPS = {0, 1, 3, 8};

	private Names() {
	}

	/** A contractor's name as a bad copy of it carries it. From depth 2 it is never the original. */
	static String name(String original, int depth, long seed) {
		return shuffle(original, NAME_SWAPS[depth - 1], depth >= 2, seed);
	}

	/** The word on a sign: right at depth 1, then worse. */
	static String sign(String word, int depth, long seed) {
		return shuffle(word, SIGN_SWAPS[depth - 1], depth >= 2, seed);
	}

	private static String shuffle(String text, int swaps, boolean mustDiffer, long seed) {
		char[] letters = text.toCharArray();
		if (letters.length < 2) {
			return text;
		}
		SplittableRandom random = new SplittableRandom(seed ^ text.hashCode() * 0x9E3779B97F4A7C15L);
		for (int i = 0; i < swaps; i++) {
			swap(letters, random.nextInt(letters.length), random.nextInt(letters.length));
		}
		String result = new String(letters);
		if (mustDiffer && result.equals(text)) {
			for (int i = 1; i < letters.length; i++) {
				if (letters[i] != letters[0]) {
					swap(letters, 0, i);
					return new String(letters);
				}
			}
			// Every letter is the same: change the last one instead.
			letters[letters.length - 1] = letters[0] == 'e' ? 'a' : 'e';
			return new String(letters);
		}
		return result;
	}

	private static void swap(char[] letters, int a, int b) {
		char held = letters[a];
		letters[a] = letters[b];
		letters[b] = held;
	}
}
