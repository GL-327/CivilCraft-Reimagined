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

	static final int BUDGET = 1_600;
	static final int TITLE_WORD = 3;
	static final int TITLE_PHRASE = 6;
	static final int TEXT_WORD = 1;
	private static final Set<String> STOP = Set.of("the", "a", "an", "and", "or", "of", "to", "in", "on", "at", "is", "are", "was", "it", "i", "me", "my",
		"you", "your", "do", "does", "did", "how", "what", "who", "where", "when", "why", "which", "can", "get", "for", "with", "this", "that", "there",
		"about", "tell", "know", "be", "have", "has", "from", "as", "so", "if", "not", "no", "yes", "please", "cara", "drius");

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

	/** Points for one fact: title words count most, a whole title in the question counts more, text words count a little. */
	static int score(Fact fact, Set<String> question, String questionLower) {
		int score = 0;
		Set<String> title = words(fact.title());
		for (String word : title) {
			if (question.contains(word)) {
				score += TITLE_WORD;
			}
		}
		if (title.size() > 1 && questionLower.contains(fact.title().toLowerCase(Locale.ROOT))) {
			score += TITLE_PHRASE;
		}
		for (String word : words(fact.text())) {
			if (question.contains(word)) {
				score += TEXT_WORD;
			}
		}
		return score;
	}

	/** The best facts for the question, best first, as "Title: text" lines, up to the budget in characters. Nothing for a question with no overlap. */
	static String pick(List<Fact> index, String question, int budget) {
		Set<String> asked = words(question);
		if (asked.isEmpty()) {
			return "";
		}
		String lower = question.toLowerCase(Locale.ROOT);
		record Scored(Fact fact, int score) {
		}
		List<Scored> scored = new ArrayList<>();
		for (Fact fact : index) {
			int score = score(fact, asked, lower);
			if (score > 0) {
				scored.add(new Scored(fact, score));
			}
		}
		scored.sort(Comparator.comparingInt((Scored s) -> s.score).reversed());
		StringBuilder out = new StringBuilder();
		for (Scored s : scored) {
			String line = s.fact.title() + ": " + s.fact.text();
			if (out.length() + line.length() + 1 > budget) {
				if (out.isEmpty()) {
					out.append(line, 0, budget);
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
