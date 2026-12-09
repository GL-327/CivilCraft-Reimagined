package com.civilcraft.assistant;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Filling in her lines: each {@code {word}} takes its value, and {@code {Word}} the same value with a capital. */
final class Lines {
	private Lines() {
	}

	/** The line with its places filled, from pairs of a word and its value: {@code fill(line, "name", "Sam", "boss", "the Colossus")}. */
	static String fill(String line, String... pairs) {
		String out = line;
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			String word = pairs[i];
			String value = pairs[i + 1];
			out = out.replace("{" + capital(word) + "}", capital(value)).replace("{" + word + "}", value);
		}
		return out;
	}

	static String capital(String text) {
		return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
	}

	/** One of the lines for this player, never the one they heard from the same set last time, filled in. Server thread only. */
	static String pick(UUID player, List<String> lines, String... pairs) {
		return fill(lines.get(Worry.fresh(player, lines, lines.size())), pairs);
	}
}
