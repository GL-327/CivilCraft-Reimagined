package com.civilcraft.core.text;

import java.util.ArrayList;
import java.util.List;

/** Word wrapping for text with {@code &} colour codes. Codes take no width and the active colour carries onto the next line. */
public final class Wrap {
	/** The one line width for every description and tooltip body, in characters that show. Colour codes take none. */
	public static final int WIDTH = 40;

	private Wrap() {
	}

	public static List<String> lines(String text, int width) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		int visible = 0;
		String carry = "";
		for (String word : text.split(" ")) {
			int length = visibleLength(word);
			if (visible > 0 && visible + 1 + length > width) {
				lines.add(line.toString());
				line = new StringBuilder(carry);
				visible = 0;
			}
			if (visible > 0) {
				line.append(' ');
				visible++;
			}
			line.append(word);
			visible += length;
			carry = activeAfter(word, carry);
		}
		if (visible > 0 || lines.isEmpty()) {
			lines.add(line.toString());
		}
		return lines;
	}

	public static List<String> lines(String text) {
		return lines(text, WIDTH);
	}

	public static int visibleLength(String text) {
		int length = 0;
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == '&' && i + 1 < text.length()) {
				if (text.charAt(i + 1) == '#' && i + 8 <= text.length() && isHex(text, i + 2)) {
					i += 7;
					continue;
				}
				if ("0123456789abcdefklmnor".indexOf(Character.toLowerCase(text.charAt(i + 1))) >= 0) {
					i++;
					continue;
				}
			}
			length++;
		}
		return length;
	}

	/** The codes that are still in effect at the end of the word, so a wrapped line can start with them again. */
	private static String activeAfter(String word, String before) {
		String active = before;
		for (int i = 0; i < word.length(); i++) {
			if (word.charAt(i) != '&' || i + 1 >= word.length()) {
				continue;
			}
			char code = Character.toLowerCase(word.charAt(i + 1));
			if (code == '#' && i + 8 <= word.length() && isHex(word, i + 2)) {
				active = word.substring(i, i + 8);
				i += 7;
			} else if ("0123456789abcdefr".indexOf(code) >= 0) {
				active = code == 'r' ? "" : "&" + code;
				i++;
			} else if ("klmno".indexOf(code) >= 0) {
				active += "&" + code;
				i++;
			}
		}
		return active;
	}

	private static boolean isHex(String text, int start) {
		for (int i = start; i < start + 6; i++) {
			if (Character.digit(text.charAt(i), 16) < 0) {
				return false;
			}
		}
		return true;
	}
}
