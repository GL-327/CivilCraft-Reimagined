package com.civilcraft.core.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Text for the admin menus. Nothing here touches the game. */
final class Words {
	// Has no width in the game's font. Placed after an ampersand, it stops the next letter being read as a colour code.
	private static final String BREAK = "\u200c";

	private Words() {
	}

	/** Text that came from a command or a player, made safe for a menu: an ampersand in it stays an ampersand. */
	static String plain(String text) {
		return text.replace("&", "&" + BREAK);
	}

	/** "settier" becomes "Settier". */
	static String title(String word) {
		return word.isEmpty() ? word : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
	}

	/** The end of a text that is too long, with dots where the start was cut off. */
	static String tail(String text, int max) {
		return text.length() <= max ? text : "..." + text.substring(text.length() - max + 3);
	}

	/** Breaks text at its spaces into lines of at most {@code width} characters. A word longer than a line is cut. */
	static List<String> wrap(String text, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String rest = word;
			if (!line.isEmpty() && line.length() + 1 + rest.length() > width) {
				lines.add(line.toString());
				line.setLength(0);
			}
			while (rest.length() > width) {
				lines.add(rest.substring(0, width));
				rest = rest.substring(width);
			}
			if (!line.isEmpty()) {
				line.append(' ');
			}
			line.append(rest);
		}
		if (!line.isEmpty() || lines.isEmpty()) {
			lines.add(line.toString());
		}
		return lines;
	}
}
