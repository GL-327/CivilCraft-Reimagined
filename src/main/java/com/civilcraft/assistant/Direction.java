package com.civilcraft.assistant;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What she does with a line besides saying it: her face, her arms, a movement, a sign over her head, and whether she steps out or
 * goes back in. The model writes it as one tag in front of its reply, such as {@code [happy wave out]}; a line that comes without
 * one gets a guess from its words. Any part may be missing, and then she carries on as she was.
 */
public record Direction(String face, String arms, String move, String sign, Place place) {
	/** Where she is: beside the player in person, or in the sidebar. */
	public enum Place {
		OUT, IN
	}

	/** A reply with its tags taken out, and what the tags said. */
	record Parsed(String text, Direction direction) {
	}

	public static final Direction NONE = new Direction(null, null, null, null, null);

	private static final Pattern TAG = Pattern.compile("\\[([^\\[\\]]{1,60})\\]");
	private static final Pattern CUT = Pattern.compile("\\s*cut\\s*", Pattern.CASE_INSENSITIVE);
	private static final Pattern WORDS = Pattern.compile("[^a-z]+");

	/** The words she understands. The value is what the word turns into, in the form "kind:name". */
	private static final Map<String, String> WORDS_KNOWN = Map.ofEntries(
		face("smile"), face("happy"), face("laugh"), face("soft"), face("smug"), face("worried"), face("sad"), face("surprised"),
		face("shy"), face("wink"), face("think"), face("serious"), face("sleepy"),
		alias("smiling", "face:smile"), alias("smiles", "face:smile"), alias("grin", "face:laugh"), alias("giggle", "face:laugh"),
		alias("laughing", "face:laugh"), alias("laughs", "face:laugh"), alias("chuckle", "face:laugh"), alias("chuckles", "face:laugh"),
		alias("excited", "face:happy"), alias("joy", "face:happy"),
		alias("warm", "face:soft"), alias("calm", "face:soft"), alias("gentle", "face:soft"), alias("love", "face:soft"),
		alias("teasing", "face:smug"), alias("tease", "face:smug"), alias("smirk", "face:smug"), alias("smirks", "face:smug"), alias("smirking", "face:smug"), alias("playful", "face:smug"),
		alias("worry", "face:worried"), alias("concerned", "face:worried"),
		alias("pout", "face:sad"), alias("sigh", "face:sad"), alias("sighs", "face:sad"), alias("shock", "face:surprised"),
		alias("blush", "face:shy"), alias("blushing", "face:shy"), alias("flustered", "face:shy"),
		alias("winking", "face:wink"), alias("thinking", "face:think"), alias("thoughtful", "face:think"), alias("curious", "face:think"), alias("stern", "face:serious"),
		arms("wave"), arms("chest"), arms("hips"), arms("cheek"), arms("cheer"), arms("clasp"), arms("side"),
		arms("rain"), arms("cold"), arms("heat"), arms("guard"),
		alias("chin", "arms:think"), alias("waving", "arms:wave"), alias("waves", "arms:wave"),
		alias("umbrella", "arms:rain"), alias("shiver", "arms:cold"), alias("fan", "arms:heat"),
		alias("defend", "arms:guard"), alias("fists", "arms:guard"),
		move("hop"), move("nod"), move("shake"), move("sway"), move("bounce"), move("twirl"), move("turn"),
		move("wander"), move("cross"), move("home"), alias("walk", "move:wander"), alias("stroll", "move:wander"),
		alias("spin", "move:twirl"), alias("spins", "move:twirl"), alias("twirls", "move:twirl"), alias("turns", "move:turn"),
		alias("jump", "move:hop"), alias("nodding", "move:nod"), alias("nods", "move:nod"),
		sign("heart"), sign("sweat"), sign("question"), sign("exclaim"), sign("dots"),
		alias("out", "place:out"), alias("in", "place:in"));

	private static Map.Entry<String, String> face(String word) {
		return Map.entry(word, "face:" + word);
	}

	private static Map.Entry<String, String> arms(String word) {
		return Map.entry(word, "arms:" + word);
	}

	private static Map.Entry<String, String> move(String word) {
		return Map.entry(word, "move:" + word);
	}

	private static Map.Entry<String, String> sign(String word) {
		return Map.entry(word, "sign:" + word);
	}

	private static Map.Entry<String, String> alias(String word, String means) {
		return Map.entry(word, means);
	}

	public static Direction of(String face, String arms, String move, String sign, Place place) {
		return new Direction(face, arms, move, sign, place);
	}

	/** The same direction as the model would write it, with a space after it, or nothing when there is none. */
	String tag() {
		StringBuilder out = new StringBuilder();
		for (String word : new String[] {face, arms, move, sign, place == null ? null : place.name().toLowerCase(Locale.ROOT)}) {
			if (word != null) {
				out.append(out.isEmpty() ? "[" : " ").append(word);
			}
		}
		return out.isEmpty() ? "" : out.append("] ").toString();
	}

	boolean empty() {
		return face == null && arms == null && move == null && sign == null && place == null;
	}

	/** This direction, with whatever it leaves open taken from the other. */
	Direction or(Direction other) {
		return new Direction(face != null ? face : other.face, arms != null ? arms : other.arms, move != null ? move : other.move,
			sign != null ? sign : other.sign, place != null ? place : other.place);
	}

	private Direction with(String kind, String name) {
		return switch (kind) {
			case "face" -> face != null ? this : new Direction(name, arms, move, sign, place);
			case "arms" -> arms != null ? this : new Direction(face, name, move, sign, place);
			case "move" -> move != null ? this : new Direction(face, arms, name, sign, place);
			case "sign" -> sign != null ? this : new Direction(face, arms, move, name, place);
			default -> place != null ? this : new Direction(face, arms, move, sign, name.equals("out") ? Place.OUT : Place.IN);
		};
	}

	/**
	 * Takes the tags out of a reply and reads them. The cut-off marker is not a tag and stays. A tag at the very start goes even if
	 * none of its words mean anything, because that is where the model puts its stage directions and the player must never see them.
	 */
	static Parsed parse(String reply) {
		Direction direction = NONE;
		StringBuilder text = new StringBuilder();
		Matcher tag = TAG.matcher(reply);
		int from = 0;
		while (tag.find()) {
			if (CUT.matcher(tag.group(1)).matches()) {
				continue;
			}
			Direction read = direction;
			boolean understood = false;
			for (String word : WORDS.split(tag.group(1).toLowerCase(Locale.ROOT))) {
				String means = WORDS_KNOWN.get(word);
				if (means != null) {
					understood = true;
					int colon = means.indexOf(':');
					read = read.with(means.substring(0, colon), means.substring(colon + 1));
				}
			}
			boolean leading = reply.substring(0, tag.start()).isBlank();
			if (!understood && !leading) {
				continue;
			}
			direction = read;
			text.append(reply, from, tag.start());
			from = tag.end();
			if (!text.isEmpty() && text.charAt(text.length() - 1) == ' ' && from < reply.length() && reply.charAt(from) == ' ') {
				from++;
			}
		}
		text.append(reply, from, reply.length());
		return new Parsed(text.toString().strip(), direction);
	}

	/** What a line most likely wants when nobody said: for the scripted answers and for the things she says by herself. */
	static Direction guess(String text) {
		String lower = text.toLowerCase(Locale.ROOT);
		if (text.equals("...")) {
			return of("sleepy", "side", null, "dots", null);
		}
		if (lower.contains("hurt") || lower.contains("careful") || lower.contains("too close") || lower.contains("i don't like")) {
			return of("worried", "chest", null, "sweat", Place.OUT);
		}
		if (lower.contains("sorry")) {
			return of("sad", "clasp", null, null, null);
		}
		if (lower.contains("you're awake") || lower.contains("there you are")) {
			return of("happy", "wave", "hop", "heart", Place.OUT);
		}
		if (lower.startsWith("ooh") || text.contains("!")) {
			return of("happy", "cheer", "hop", null, null);
		}
		if (text.endsWith("?")) {
			return of("smile", "cheek", null, "question", null);
		}
		return of("smile", null, null, null, null);
	}
}
