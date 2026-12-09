package com.civilcraft.core.admin;

import java.util.ArrayList;
import java.util.List;

/** What a command did: the line that ran, whether it went through and what it said back. */
record Outcome(String line, boolean ok, List<String> said) {
	/** Longer lines are broken, so the box under the cursor stays narrow. */
	private static final int WIDTH = 46;
	/** How many lines of the reply are shown. The whole reply is in chat. */
	private static final int LINES = 8;

	/** The lore of the result icon: the command, then the first lines of what came back. */
	List<String> lore() {
		List<String> lore = new ArrayList<>();
		for (String part : Words.wrap("/" + line, WIDTH)) {
			lore.add("&8" + Words.plain(part));
		}
		lore.add("");
		List<String> reply = new ArrayList<>();
		for (String message : said) {
			for (String row : message.split("\n")) {
				reply.addAll(Words.wrap(row, WIDTH));
			}
		}
		if (reply.isEmpty()) {
			lore.add(ok ? "&7It ran and said nothing here. Look in chat." : "&cIt did not go through. Look in chat.");
		}
		for (String row : reply.subList(0, Math.min(reply.size(), LINES))) {
			lore.add((ok ? "&f" : "&c") + Words.plain(row));
		}
		if (reply.size() > LINES) {
			lore.add("&8" + (reply.size() - LINES) + " more in chat");
		}
		return lore;
	}
}
