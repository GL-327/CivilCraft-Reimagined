package com.civilcraft.assistant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Picking the facts that fit a question. Pure: no game state, so it can be tested. */
final class Facts {
	/** One plain-text fact. The title is the name players would say; the text is the fact itself. */
	record Fact(String title, String text) {
	}

	/** A fact with its words worked out once, so a question costs a few set lookups and not a pass over every text. */
	record Indexed(Fact fact, Set<String> title, Set<String> text, String titleLower) {
		static Indexed of(Fact fact) {
			return new Indexed(fact, Set.copyOf(words(fact.title())), Set.copyOf(words(fact.text())), fact.title().toLowerCase(Locale.ROOT));
		}
	}

	static final int BUDGET = 900;
	static final int TITLE_WORD = 3;
	static final int TITLE_PHRASE = 6;
	static final int TEXT_WORD = 1;
	/** A fact whose title is not hit needs this many of the question's words in its text to count. */
	static final int TEXT_WORDS_NEEDED = 2;
	/** The question itself counts this many times what the question before it counts. */
	static final int QUESTION_WEIGHT = 2;
	/** What is in the hand counts like the question when the question points at it. */
	static final int HELD_WEIGHT = 2;
	/** Words that only ever make a message about the two of them, never about the server. */
	private static final Set<String> SOCIAL = Set.of("hi", "hey", "hello", "bye", "goodbye", "good", "night", "morning", "evening", "love", "miss",
		"hug", "kiss", "cuddle", "hold", "hand", "thank", "thanks", "sorry", "cute", "sweet", "beautiful", "pretty", "missed", "sleep", "well", "too",
		"much", "always", "forever", "here", "stay", "glad", "happy", "sad", "lonely", "okay", "ok", "fine", "nice", "lovely", "dear", "honey", "darling",
		"babe", "really", "very", "so", "just", "want", "need", "we", "us", "our", "together", "with", "feel", "feeling", "am", "im", "ll", "re", "ve", "s");
	private static final Set<String> STOP = Set.of("the", "a", "an", "and", "or", "of", "to", "in", "on", "at", "is", "are", "was", "it", "i", "me", "my",
		"you", "your", "do", "does", "did", "how", "what", "who", "where", "when", "why", "which", "can", "get", "for", "with", "this", "that", "there",
		"about", "tell", "know", "be", "have", "has", "from", "as", "so", "if", "not", "no", "yes", "please", "cara", "mica", "drius");
	private static final Set<String> ASKING = Set.of("what", "how", "where", "which", "why", "when", "who");
	/** Words that point at the thing in the hand. */
	private static final Set<String> HAND = Set.of("it", "its", "this", "these", "holding", "held", "hand", "item");
	/** Words that point back at what was just talked about. */
	private static final Set<String> BACK = Set.of("it", "its", "that", "this", "those", "these", "them", "they", "one", "ones", "there", "more", "else",
		"again", "also", "then");

	private Facts() {
	}

	/** Lower case words of a text, without filler and with a trailing s trimmed so "slayers" meets "slayer". */
	static Set<String> words(String text) {
		Set<String> out = new HashSet<>();
		for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
			if (raw.length() < 2 || STOP.contains(raw)) {
				continue;
			}
			out.add(stem(raw));
		}
		return out;
	}

	private static String stem(String word) {
		return word.length() > 3 && word.endsWith("s") && !word.endsWith("ss") ? word.substring(0, word.length() - 1) : word;
	}

	static List<Indexed> index(List<Fact> facts) {
		List<Indexed> out = new ArrayList<>(facts.size());
		for (Fact fact : facts) {
			out.add(Indexed.of(fact));
		}
		return List.copyOf(out);
	}

	/** True for a question that only makes sense after the one before: "how much does it cost", "and tier 2". */
	static boolean leansBack(String question) {
		for (String raw : question.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
			if (BACK.contains(raw)) {
				return true;
			}
		}
		return words(question).size() <= 1;
	}

	/** True for a message that is only about the two of them: "hold my hand", "good night", "I love you". No fact helps with those. */
	static boolean social(String message) {
		boolean any = false;
		for (String raw : message.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
			if (ASKING.contains(raw)) {
				// "what is in my hand" asks about a thing, however soft its words.
				return false;
			}
			if (raw.isEmpty() || STOP.contains(raw)) {
				continue;
			}
			if (!SOCIAL.contains(raw)) {
				return false;
			}
			any = true;
		}
		return any;
	}

	/** The message without the assistant's own name, so calling her by it does not pull in facts about her. */
	static String without(String message, String name) {
		String out = message;
		for (String label : Replies.labels(name)) {
			out = out.replaceAll("(?i)(?<![a-z0-9])" + java.util.regex.Pattern.quote(label) + "(?![a-z0-9])", " ");
		}
		return out;
	}

	/** True when the fact's title is hit, or enough of its text is, for it to be about what was asked. */
	static boolean relevant(Indexed fact, Set<String> question, String questionLower) {
		int text = 0;
		for (String word : question) {
			if (fact.title.contains(word)) {
				return true;
			}
			if (fact.text.contains(word)) {
				text++;
			}
		}
		return text >= TEXT_WORDS_NEEDED || fact.title.size() > 1 && questionLower.contains(fact.titleLower);
	}

	/** Points for one fact: title words count most, a whole title in the question counts more, text words count a little. */
	static int score(Indexed fact, Set<String> question, String questionLower) {
		int score = 0;
		for (String word : question) {
			if (fact.title.contains(word)) {
				score += TITLE_WORD;
			}
			if (fact.text.contains(word)) {
				score += TEXT_WORD;
			}
		}
		if (fact.title.size() > 1 && questionLower.contains(fact.titleLower)) {
			score += TITLE_PHRASE;
		}
		return score;
	}

	static String pick(List<Fact> facts, String question, int budget) {
		return pick(index(facts), question, "", budget);
	}

	/**
	 * The best facts for the question, best first, as "Title: text" lines, up to the budget in characters. Nothing for a question with no
	 * overlap. {@code previous} is the question before this one: a follow-up that leans on it also draws on its facts, at a lower weight.
	 */
	static String pick(List<Indexed> index, String question, String previous, int budget) {
		return pick(index, question, previous, "", budget);
	}

	/** True when the question points at what is in the hand: "what does this do", "is it any good". */
	static boolean pointsAtHand(String question) {
		for (String raw : question.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
			if (HAND.contains(raw)) {
				return true;
			}
		}
		return words(question).isEmpty();
	}

	/**
	 * The same, with {@code held} the name of what is in the player's hand. It weighs as much as the question when the question
	 * points at it, so "what does this do" is about the hand and not about what was asked before. A plainly social message gets nothing.
	 */
	static String pick(List<Indexed> index, String question, String previous, String held, int budget) {
		if (social(question)) {
			return "";
		}
		Set<String> asked = words(question);
		Set<String> before = previous.isBlank() || !leansBack(question) ? Set.of() : words(previous);
		Set<String> hand = held.isBlank() || !pointsAtHand(question) ? Set.of() : words(held);
		if (asked.isEmpty() && before.isEmpty() && hand.isEmpty()) {
			return "";
		}
		String lower = question.toLowerCase(Locale.ROOT);
		String beforeLower = before.isEmpty() ? "" : previous.toLowerCase(Locale.ROOT);
		String handLower = hand.isEmpty() ? "" : held.toLowerCase(Locale.ROOT);
		record Scored(Fact fact, int score) {
		}
		List<Scored> scored = new ArrayList<>();
		for (Indexed fact : index) {
			boolean counts = relevant(fact, asked, lower) || !before.isEmpty() && relevant(fact, before, beforeLower)
				|| !hand.isEmpty() && relevant(fact, hand, handLower);
			if (!counts) {
				continue;
			}
			int score = QUESTION_WEIGHT * score(fact, asked, lower) + (before.isEmpty() ? 0 : score(fact, before, beforeLower))
				+ (hand.isEmpty() ? 0 : HELD_WEIGHT * score(fact, hand, handLower));
			if (score > 0) {
				scored.add(new Scored(fact.fact, score));
			}
		}
		scored.sort(Comparator.comparingInt((Scored s) -> s.score).reversed());
		StringBuilder out = new StringBuilder();
		for (Scored s : scored) {
			String line = s.fact.title() + ": " + s.fact.text();
			if (out.length() + line.length() + 1 > budget) {
				if (out.isEmpty()) {
					out.append(line, 0, Math.min(line.length(), budget));
				}
				if (budget - out.length() < 120) {
					break;
				}
				continue;
			}
			if (!out.isEmpty()) {
				out.append('\n');
			}
			out.append(line);
		}
		return out.toString();
	}
}
