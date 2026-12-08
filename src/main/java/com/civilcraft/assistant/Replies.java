package com.civilcraft.assistant;

import java.util.regex.Pattern;

/** Clean-up for text that goes in and out of the brain. The assistant only ever produces chat text. */
final class Replies {
	static final int MAX_IN = 300;
	static final int MAX_OUT = 400;
	private static final Pattern CODES = Pattern.compile("[§&][0-9a-fk-orA-FK-OR]|[§]");
	private static final Pattern MARKUP = Pattern.compile("[*_`#~>|]+");
	private static final Pattern SPACES = Pattern.compile("\\s+");

	private Replies() {
	}

	static String in(String message) {
		String flat = SPACES.matcher(message).replaceAll(" ").trim();
		return flat.length() > MAX_IN ? flat.substring(0, MAX_IN) : flat;
	}

	/** Text without colour codes, line breaks or runs of spaces. */
	static String strip(String text) {
		return SPACES.matcher(CODES.matcher(text).replaceAll("")).replaceAll(" ").trim();
	}

	static String out(String reply) {
		String text = CODES.matcher(reply).replaceAll("");
		text = MARKUP.matcher(text).replaceAll("");
		text = text.replace("\u2014", ", ").replace("\u2013", ", ");
		text = SPACES.matcher(text).replaceAll(" ").trim();
		return text.length() > MAX_OUT ? text.substring(0, MAX_OUT).trim() : text;
	}
}
