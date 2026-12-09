package com.civilcraft.assistant;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The movements a player can ask her for by name with {@code /ai do}: how she does each one and what she says as she does. */
final class Moves {
	/** One movement asked for in this long, or she would be a puppet on a string. */
	static final long GAP_MILLIS = 3_000;

	/** A movement: how she carries herself for it and the little things she says with it. */
	record Move(Direction direction, List<String> lines) {
	}

	/** Every movement by its name, in the order they are offered. */
	static final Map<String, Move> ALL = all();

	private Moves() {
	}

	private static Map<String, Move> all() {
		Map<String, Move> out = new LinkedHashMap<>();
		out.put("twirl", new Move(Direction.of("happy", null, "twirl", "heart", Direction.Place.OUT), List.of("Like this?", "Round I go.", "Once more, with feeling.")));
		out.put("hop", new Move(Direction.of("happy", "cheer", "hop", null, Direction.Place.OUT), List.of("Hup!", "There. Happy now?", "Again? You're easily pleased.")));
		out.put("nod", new Move(Direction.of("smile", null, "nod", null, Direction.Place.OUT), List.of("Mm-hm.", "Yes, yes. I hear you.")));
		out.put("sway", new Move(Direction.of("soft", "clasp", "sway", null, Direction.Place.OUT), List.of("La, la, la.", "Just swaying. Don't stare.")));
		out.put("stretch", new Move(Direction.of("sleepy", "stretch", "stretch", null, Direction.Place.OUT), List.of("Mmh. That's better.", "Ahh. I needed that.")));
		out.put("yawn", new Move(Direction.of("sleepy", "yawn", "yawn", null, Direction.Place.OUT), List.of("Excuse me. That was a big one.", "Mm. Sorry. You made me yawn.")));
		out.put("wander", new Move(Direction.of("smile", null, "wander", null, Direction.Place.OUT), List.of("Just stretching my legs.", "A little walk. I'm not going far.")));
		out.put("cross", new Move(Direction.of("smile", "wave", "cross", null, Direction.Place.OUT), List.of("Over to your other side, then.", "Coming round. Make room.")));
		out.put("home", new Move(Direction.of("smile", null, "home", null, Direction.Place.OUT), List.of("Back to my spot.", "Home again.")));
		return Collections.unmodifiableMap(out);
	}

	/** The movement of this name, or null for one she does not know. */
	static Move of(String name) {
		return name == null ? null : ALL.get(name.strip().toLowerCase(Locale.ROOT));
	}

	/**
	 * What she says instead of a walk that would take her nowhere, or null when it takes her somewhere or is no walk. {@code place}
	 * is where she stands, {@code roam} and {@code cross} how far she may go and whether across the hotbar.
	 */
	static String nowhere(String move, int place, int roam, boolean cross) {
		if (move == null) {
			return null;
		}
		return switch (move) {
			case "home" -> place == 0 ? "I'm already in my spot." : null;
			case "cross" -> !cross ? "I'd better stay on this side of the hotbar." : Stage.across(place, roam, true) == place ? "There's no room over there." : null;
			case "wander" -> Stage.wanderAway(place, roam, cross, 0) == place ? "I'll stay right here, if it's all the same to you." : null;
			default -> null;
		};
	}

	/** The names, for a player who asked for something else. */
	static String names() {
		return Surroundings.listed(List.copyOf(ALL.keySet()));
	}
}
