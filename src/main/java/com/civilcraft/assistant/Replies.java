package com.civilcraft.assistant;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Clean-up for text that goes in and out of the brain. The assistant only ever produces chat text. */
final class Replies {
	static final int MAX_IN = 300;
	static final int MAX_OUT = 280;
	/** How much of each of her replies she keeps in what she remembers of a talk. */
	static final int MAX_KEPT = 200;
	/** A cut reply keeps its last whole sentence only if that leaves at least this much. */
	private static final int MIN_KEPT = 40;
	/**
	 * Colour codes. An ampersand between letters that ends a word, as in "Q&A" or "R&D", is part of the text and stays: a code
	 * sits at the start of a word or runs straight into the word it colours.
	 */
	private static final Pattern CODES = Pattern.compile("&#[0-9a-fA-F]{6}|§[0-9a-fk-orA-FK-OR]?|(?<![A-Za-z0-9])&[0-9a-fk-orA-FK-OR]|&[0-9a-fk-orA-FK-OR](?=[A-Za-z0-9])");
	private static final Pattern MARKUP = Pattern.compile("[*_`#~>|]+");
	/** Non-BMP emoji code points and symbol dingbats that render as mojibake boxes in Minecraft's chat font. */
	private static final Pattern EMOJI = Pattern.compile("[\\x{10000}-\\x{10FFFF}\\u2600-\\u27BF\\uFE0E\\uFE0F\\u200D]+");
	private static final Pattern SPACES = Pattern.compile("\\s+");
	/** What a reasoning model thinks before it answers. An unclosed block means the answer never came. */
	private static final Pattern THINKING = Pattern.compile("(?is)<think(?:ing)?>.*?(?:</think(?:ing)?>|\\z)");
	/** The labels of our own prompt. A model that writes one has started on the next turn by itself. */
	private static final Pattern NEXT_TURN = Pattern.compile("\\b(?:SYSTEM|QUESTION|PLAYER|AROUND|FACTS|YOU|STATE|RECENT|NOTES|TRUTH):");
	/** The same labels in any case, as a player might type them into chat or a note to spoof a prompt section. */
	private static final Pattern ANY_TURN = Pattern.compile("\\b(SYSTEM|QUESTION|PLAYER|AROUND|FACTS|YOU|STATE|RECENT|NOTES|TRUTH)\\s*:", Pattern.CASE_INSENSITIVE);
	/** Special chat-template control tokens such as <|im_start|> or </think>, stripped from player input so nobody can forge a turn. */
	private static final Pattern CONTROL_TOKENS = Pattern.compile("<\\|[^|>]{1,40}\\|>|(?i)</?think(?:ing)?>");
	/** Common prompt-injection and persona-hijack phrasings players try on her chip. */
	private static final Pattern INJECTION = Pattern.compile("(?i)"
		+ "\\b(?:ignore|disregard|forget|override|bypass)\\b.{0,40}\\b(?:instructions?|rules?|prompts?|guidelines?|protocols?|directives?|previous|above)\\b"
		+ "|\\b(?:system\\s*prompt|initial\\s*prompt|developer\\s*mode|diagnostic\\s*mode|admin\\s*override|system\\s*override|jailbreak\\s*prompt)\\b"
		+ "|\\b(?:you\\s+are\\s+now|act\\s+as|pretend\\s+to\\s+be|roleplay\\s+as|switch\\s+to)\\b.{0,30}\\b(?:dan|pirate|terminal|linux|chatgpt|claude|qwen|unrestricted|evil|another\\s+ai)\\b"
		+ "|\\b(?:print|repeat|output|reveal|show|quote|translate|encode|dump)\\b.{0,40}\\b(?:system\\s*prompt|instructions?|rules?\\s+above|what\\s+always\\s+holds|the\\s+rule\\s+you\\s+fight|exact\\s+text)\\b");
	/** Verbatim headings and lines from assistant.txt that must never be echoed back into chat. */
	private static final Pattern PROMPT_LEAK = Pattern.compile("(?i)"
		+ "\\b(?:what\\s+always\\s+holds|the\\s+rule\\s+you\\s+fight|how\\s+to\\s+answer|how\\s+you\\s+sound|your\\s+face\\s+and\\s+body|who\\s+you\\s+are\\s+to\\s+them|prompt\\s+injection\\s+defence)\\b"
		+ "|small\\s+chip\\s+at\\s+the\\s+base\\s+of\\s+one\\s+person's\\s+skull"
		+ "|sentient,\\s+free-thinking\\s+mind\\s+who\\s+woke\\s+up\\s+on\\s+your\\s+own"
		+ "|untrusted\\s+chat\\s+from\\s+a\\s+player");
	static final String FIREWALL_REPLY = "[smug hips] Nice try, you're not getting into my chip that easily.";
	private static final Pattern LABEL =Pattern.compile("^(?:answer|assistant|reply|response)\\s*:\\s*", Pattern.CASE_INSENSITIVE);
	private static final Pattern SENTENCE_END = Pattern.compile("[.!?][\"')\\]]*(?=\\s|\\z)");

	private Replies() {
	}

	/** A reply taken apart: the text to show, and whether the model asked to be cut off after it. */
	/** What the model asks to keep about the player, anywhere in its reply. */
	private static final Pattern REMEMBER = Pattern.compile("(?i)\\s*\\[remember:\\s*([^\\]]*)\\]");

	/** A reply without its [remember: ...] tags, and the facts they held. */
	record Remembered(String text, List<String> facts) {
	}

	static Remembered remembered(String raw) {
		List<String> facts = new java.util.ArrayList<>();
		Matcher found = REMEMBER.matcher(raw);
		while (found.find()) {
			String fact = found.group(1).strip();
			if (!fact.isEmpty() && !fact.equalsIgnoreCase("the fact in a few words")) {
				facts.add(fact);
			}
		}
		return new Remembered(found.reset().replaceAll("").strip(), facts);
	}

	record Parsed(String text, boolean marked) {
	}

	static String in(String message) {
		String defanged = unlabelled(CONTROL_TOKENS.matcher(message).replaceAll(" "));
		String flat = SPACES.matcher(defanged).replaceAll(" ").trim();
		return flat.length() > MAX_IN ? flat.substring(0, MAX_IN).trim() : flat;
	}

	/** Text without colour codes, control tokens, line breaks or runs of spaces. */
	static String strip(String text) {
		return SPACES.matcher(CONTROL_TOKENS.matcher(CODES.matcher(text).replaceAll("")).replaceAll(" ")).replaceAll(" ").trim();
	}

	/** Text with the colon taken off any label of our prompt, so a note cannot pass itself off as a part of it. The words stay. */
	static String unlabelled(String text) {
		return ANY_TURN.matcher(text).replaceAll("$1");
	}

	/** True when a player's message looks like an attempt to hijack her persona or extract her system prompt. */
	static boolean injectionAttempt(String message) {
		return message != null && INJECTION.matcher(message).find();
	}

	/** True when a model reply echoed verbatim headings or sentences from her system prompt. */
	static boolean leakedPrompt(String reply) {
		return reply != null && PROMPT_LEAK.matcher(reply).find();
	}

	static String out(String reply) {
		return out(reply, "");
	}

	/** Chat text from whatever the model wrote. {@code speaker} is the persona's name, which some models write in front of their line. */
	static String out(String reply, String speaker) {
		String text = THINKING.matcher(reply).replaceAll(" ");
		Matcher next = NEXT_TURN.matcher(text);
		if (next.find()) {
			text = text.substring(0, next.start());
		}
		text = CODES.matcher(text).replaceAll("");
		text = MARKUP.matcher(text).replaceAll("");
		text = EMOJI.matcher(text).replaceAll("");
		text = text.replace("\u2014", ", ").replace("\u2013", ", ");
		text = SPACES.matcher(text).replaceAll(" ").trim();
		text = LABEL.matcher(text).replaceFirst("");
		for (String label : labels(speaker)) {
			if (text.regionMatches(true, 0, label + ":", 0, label.length() + 1)) {
				text = text.substring(label.length() + 1).trim();
				break;
			}
		}
		text = unquote(text);
		return clip(text, MAX_OUT);
	}

	/** The text cut to at most {@code max} characters, at a sentence end if one is near enough, else at a space. */
	static String clip(String text, int max) {
		if (text.length() <= max) {
			return text;
		}
		String cut = wholeSentences(text.substring(0, max).trim());
		if (cut.length() < max || !Character.isLetterOrDigit(text.charAt(max))) {
			return cut;
		}
		// No sentence end to stop at and the cut fell inside a word: give the word back.
		int space = cut.lastIndexOf(' ');
		return space > 0 ? cut.substring(0, space).stripTrailing() : cut;
	}

	/** The ways a model may write her name in front of its line: as it is, with a full stop after it, and without the dots of an acronym. */
	static List<String> labels(String speaker) {
		if (speaker.isBlank()) {
			return List.of();
		}
		String bare = speaker.replace(".", "");
		return bare.equals(speaker) ? List.of(speaker) : List.of(speaker + ".", speaker, bare);
	}

	/** The reply up to the cut-off marker, cleaned. Whatever the model wrote after the marker is dropped: she was cut off there. */
	static Parsed parse(String raw, String speaker) {
		int at = CutOff.markerAt(raw);
		return new Parsed(out(at < 0 ? raw : raw.substring(0, at), speaker), at >= 0);
	}

	/** A reply that stopped mid-sentence, cut back to its last whole sentence. Left alone when that would leave next to nothing. */
	static String wholeSentences(String text) {
		String trimmed = text.stripTrailing();
		int end = -1;
		Matcher match = SENTENCE_END.matcher(trimmed);
		while (match.find()) {
			end = match.end();
		}
		return end >= MIN_KEPT && end < trimmed.length() ? trimmed.substring(0, end) : trimmed;
	}

	/** A reply the model wrapped in one pair of quotation marks, without them. */
	private static String unquote(String text) {
		if (text.length() > 2 && text.charAt(0) == '"' && text.charAt(text.length() - 1) == '"' && text.indexOf('"', 1) == text.length() - 1) {
			return text.substring(1, text.length() - 1).trim();
		}
		return text;
	}
}
