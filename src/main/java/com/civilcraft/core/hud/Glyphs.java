package com.civilcraft.core.hud;

/**
 * How wide the client draws a line of text in the default font, in GUI pixels. The server cannot ask, so this knows the widths of
 * the ASCII letters and guesses the rest. It is exact for numbers, which is what changes from one moment to the next.
 */
public final class Glyphs {
	private static final int USUAL = 6;
	/** Symbols outside ASCII come from the fallback font. This is a guess, and the same guess every time. */
	private static final int OTHER = 8;
	private static final String TWO = "!,.:;'|i";
	private static final String THREE = "`l";
	private static final String FOUR = " \"()*I[]t{}";
	private static final String FIVE = "<>fk";
	private static final String SEVEN = "@~";

	private Glyphs() {
	}

	public static int width(String text) {
		int width = 0;
		for (int i = 0; i < text.length(); i++) {
			width += width(text.charAt(i));
		}
		return width;
	}

	static int width(char letter) {
		int own = HudFont.width(letter);
		if (own != -1) {
			return own;
		}
		if (letter > '~') {
			return OTHER;
		}
		if (TWO.indexOf(letter) >= 0) {
			return 2;
		}
		if (THREE.indexOf(letter) >= 0) {
			return 3;
		}
		if (FOUR.indexOf(letter) >= 0) {
			return 4;
		}
		if (FIVE.indexOf(letter) >= 0) {
			return 5;
		}
		return SEVEN.indexOf(letter) >= 0 ? 7 : USUAL;
	}
}
