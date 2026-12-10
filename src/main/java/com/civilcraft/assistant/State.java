package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The STATE line: what she knows of her player beyond the moment, from what the mod already keeps. Pure, so it can be tested. */
final class State {
	private static final long SECOND = 1_000;
	private static final long MINUTE = 60 * SECOND;
	private static final long HOUR = 60 * MINUTE;
	private static final long DAY = 24 * HOUR;
	/** A gap shorter than this is not worth calling being away. */
	static final long AWAY_WORTH = 10 * MINUTE;

	private State() {
	}

	/**
	 * Skill and slayer levels above nothing, the bank, the last death and what did it, how long they were away before this visit and
	 * how long she last slept. A time of 0 or less means it never happened or is not known.
	 */
	static String line(Map<String, Integer> skills, Map<String, Integer> slayers, long bank, long diedAgo, String killer, long away, long slept) {
		List<String> parts = new ArrayList<>();
		String levels = levels(skills);
		parts.add(levels.isEmpty() ? "no skill levels yet" : "skills " + levels);
		String slayer = levels(slayers);
		if (!slayer.isEmpty()) {
			parts.add("bounty " + slayer);
		}
		parts.add("bank " + bank + " coins");
		if (diedAgo > 0) {
			parts.add("last died " + ago(diedAgo) + " ago" + (killer.isBlank() ? "" : " to " + killer));
		}
		if (away >= AWAY_WORTH) {
			parts.add("away " + ago(away) + " before this visit");
		}
		if (slept > 0) {
			parts.add("you last slept " + ago(slept));
		}
		return String.join("; ", parts);
	}

	private static String levels(Map<String, Integer> levels) {
		List<String> out = new ArrayList<>();
		levels.forEach((name, level) -> {
			if (level > 0) {
				out.add(name + " " + level);
			}
		});
		return String.join(", ", out);
	}

	/** A length of time the way she would say it: "20 seconds", "1 minute", "3 hours", "2 days". */
	static String ago(long millis) {
		long count;
		String unit;
		if (millis < MINUTE) {
			count = Math.max(1, millis / SECOND);
			unit = "second";
		} else if (millis < HOUR) {
			count = millis / MINUTE;
			unit = "minute";
		} else if (millis < 2 * DAY) {
			count = millis / HOUR;
			unit = "hour";
		} else {
			count = millis / DAY;
			unit = "day";
		}
		return count + " " + unit + (count == 1 ? "" : "s");
	}

	/** What killed them, as she would name it: the creature, or the way they died, "fall" or "drown" made plain. */
	static String cause(String creature, String damage) {
		if (!creature.isBlank()) {
			return Surroundings.counted(Surroundings.plain(creature), 1);
		}
		String plain = damage.replaceAll("([a-z])([A-Z])", "$1 $2").replace('.', ' ').replace('_', ' ').toLowerCase(java.util.Locale.ROOT).strip();
		return switch (plain) {
			case "" -> "";
			case "fall" -> "a fall";
			case "drown" -> "drowning";
			case "in fire", "on fire" -> "fire";
			case "starve" -> "hunger";
			case "out of world" -> "the void";
			default -> plain;
		};
	}
}
