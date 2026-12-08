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

	static final int BUDGET = 1_600;
	static final int TITLE_WORD = 3;
	static final int TITLE_PHRASE = 6;
	static final int TEXT_WORD = 1;
	/** The question itself counts this many times what the question before it counts. */
	static final int QUESTION_WEIGHT = 2;
	private static final Set<String> STOP = Set.of("the", "a", "an", "and", "or", "of", "to", "in", "on", "at", "is", "are", "was", "it", "i", "me", "my",
		"you", "your", "do", "does", "did", "how", "what", "who", "where", "when", "why", "which", "can", "get", "for", "with", "this", "that", "there",
		"about", "tell", "know", "be", "have", "has", "from", "as", "so", "if", "not", "no", "yes", "please", "cara", "mica", "drius");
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
		Set<String> asked = words(question);
		Set<String> before = previous.isBlank() || !leansBack(question) ? Set.of() : words(previous);
		if (asked.isEmpty() && before.isEmpty()) {
			return "";
		}
		String lower = question.toLowerCase(Locale.ROOT);
		String beforeLower = before.isEmpty() ? "" : previous.toLowerCase(Locale.ROOT);
		record Scored(Fact fact, int score) {
		}
		List<Scored> scored = new ArrayList<>();
		for (Indexed fact : index) {
			int score = QUESTION_WEIGHT * score(fact, asked, lower) + (before.isEmpty() ? 0 : score(fact, before, beforeLower));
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
