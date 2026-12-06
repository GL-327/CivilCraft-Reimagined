package com.civilcraft.skills;

import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;

/** Small text helpers for the skill menus. */
final class SkillText {
	private static final int WIDTH = 38;

	private SkillText() {
	}

	/** Splits text into lore lines, each starting with {@code prefix} (a colour code). */
	static List<String> wrap(String prefix, String text) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (!line.isEmpty() && line.length() + 1 + word.length() > WIDTH) {
				lines.add(prefix + line);
				line.setLength(0);
			}
			line.append(line.isEmpty() ? "" : " ").append(word);
		}
		if (!line.isEmpty()) {
			lines.add(prefix + line);
		}
		return lines;
	}

	static String bar(double fraction, int width, String full, String empty) {
		int filled = (int) Math.round(Math.clamp(fraction, 0, 1) * width);
		return full + "|".repeat(filled) + empty + "|".repeat(width - filled);
	}

	static String colour(Stat stat) {
		return String.format("&#%06x", stat.color());
	}

	/** "+3 Defense" with the stat's own colour; fractions round down as the stats themselves do. */
	static String statLine(Stat stat, double value) {
		return colour(stat) + "+" + stat.format(Math.floor(value + 1e-9)) + " " + stat.displayName();
	}
}
