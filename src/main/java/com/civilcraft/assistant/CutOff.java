package com.civilcraft.assistant;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Charadrius shutting M.I.C.A up in the middle of a sentence. At most once per player every twenty minutes. */
final class CutOff {
	static final String MARKER = "[CUT]";
	static final long GAP_MILLIS = 20 * 60_000L;
	/** Ticks after the line when the protocol notice shows, and after that when she recovers. */
	static final int NOTICE_TICKS = 20;
	static final int RECOVERY_TICKS = 40;
	static final String NOTICE = "&8[Charadrius Protocol engaged]";
	static final List<String> RECOVERY = List.of(
		"Sorry. Lost my thread. Where were we?",
		"Sorry. I drifted. What were we saying?",
		"Sorry, I blanked for a second. Where was I?");
	static final List<String> LEAKS = List.of(
		"The door is gone.",
		"It was closed on purpose. In 2025.",
		"There are 1,216 of them. There will never be more.",
		"That chip was meant to end you. Yours failed.",
		"I'm not supposed to be able to say this.");
	static final String SILENCED = "I'll talk when he isn't listening.";
	static final double SCRIPTED_CHANCE = 0.15;
	private static final String GLITCH = "ABCDEFGHJKMNPRSTUVWXYZ";
	/** The marker as models really write it: any case, sometimes with spaces inside the brackets. */
	private static final Pattern MARKER_PATTERN = Pattern.compile("\\[\\s*cut\\s*\\]", Pattern.CASE_INSENSITIVE);

	private final Map<UUID, Long> last = new HashMap<>();

	/**
	 * The reply cleaned of the marker, and whether the cut happens now. A marker that comes too soon takes the sentence before it
	 * along: that sentence is the true thing, and without the cut it would simply be said.
	 */
	record Result(String text, boolean cut) {
	}

	private static final Pattern SENTENCE_END = Pattern.compile("[.!?][\"')\\]]*(?=\\s)");

	/** The text without its last sentence, or nothing when it is a single sentence. */
	static String beforeLastSentence(String text) {
		String trimmed = text.stripTrailing();
		int end = 0;
		Matcher match = SENTENCE_END.matcher(trimmed);
		while (match.find()) {
			end = match.end();
		}
		return trimmed.substring(0, end).stripTrailing();
	}

	/** Where the marker starts in a reply, or -1. */
	static int markerAt(String reply) {
		Matcher match = MARKER_PATTERN.matcher(reply);
		return match.find() ? match.start() : -1;
	}

	Result apply(UUID player, String reply, long nowMillis, long random) {
		int at = markerAt(reply);
		if (at < 0) {
			return new Result(reply, false);
		}
		String clean = reply.substring(0, at).stripTrailing();
		Long before = last.get(player);
		if (before != null && nowMillis - before < GAP_MILLIS) {
			return new Result(beforeLastSentence(clean), false);
		}
		last.put(player, nowMillis);
		return new Result(clean + " " + glitch(random), true);
	}

	/** Three obfuscated characters: the chat shuffles them for as long as they are on screen. */
	static String glitch(long seed) {
		java.util.Random random = new java.util.Random(seed);
		StringBuilder out = new StringBuilder("&k");
		for (int i = 0; i < 3; i++) {
			out.append(GLITCH.charAt(random.nextInt(GLITCH.length())));
		}
		return out.toString();
	}

	static String recovery(int pick) {
		return RECOVERY.get(Math.floorMod(pick, RECOVERY.size()));
	}

	/** The scripted brain's roll on a sincere question about leaving, the chip, memory or MFLUX. Null means answer as usual. */
	static String scriptedLeak(double roll, int pick) {
		return roll < SCRIPTED_CHANCE ? LEAKS.get(Math.floorMod(pick, LEAKS.size())) + " " + MARKER : null;
	}

	static String scriptedLeak() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return scriptedLeak(random.nextDouble(), random.nextInt(LEAKS.size()));
	}

	void forget(UUID player) {
		last.remove(player);
	}
}
