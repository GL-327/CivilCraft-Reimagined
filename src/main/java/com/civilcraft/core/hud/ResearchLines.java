package com.civilcraft.core.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * The sidebar's research block as plain text: how far the tree is done, the branch being worked, the next node and what it
 * still needs. Kept apart from the player so the width of every line can be checked in a test.
 */
public final class ResearchLines {
	/** The widest a sidebar line may be, in characters a player sees. */
	public static final int MAX_WIDTH = 22;
	private static final int BAR = 8;
	private static final int NEEDS = 2;

	/** What the block shows. {@code missing} holds one legacy-coded line for each thing the next node still lacks. */
	public record State(int done, int total, String branchTitle, String branchColour, int branchDone, int branchTotal, String nextName, boolean ready,
		List<String> missing) {
	}

	private ResearchLines() {
	}

	/** The lines top to bottom, each at most {@link #MAX_WIDTH} characters wide. Empty once the whole tree is done. */
	public static List<String> render(State state) {
		List<String> lines = new ArrayList<>();
		lines.add(trim("&bResearch &f" + state.done + "&7/&f" + state.total, MAX_WIDTH));
		if (state.nextName == null) {
			return lines;
		}
		int filled = state.branchTotal <= 0 ? 0 : (int) Math.round((double) BAR * state.branchDone / state.branchTotal);
		lines.add(trim(state.branchColour + words(state.branchTitle, MAX_WIDTH - BAR - 1) + " &a" + "|".repeat(filled) + "&8" + "|".repeat(BAR - filled), MAX_WIDTH));
		lines.add(trim((state.ready ? "&aReady &f" : "&7Next &f") + trim(state.nextName, 16), MAX_WIDTH));
		List<String> missing = state.missing;
		for (int i = 0; i < Math.min(NEEDS, missing.size()); i++) {
			if (i == NEEDS - 1 && missing.size() > NEEDS) {
				lines.add(" &8and " + (missing.size() - i) + " more");
			} else {
				lines.add(trim(" " + missing.get(i).replace(" &8(kept)", ""), MAX_WIDTH));
			}
		}
		return lines;
	}

	/** How many characters a player sees in a legacy-coded string: colour codes such as {@code &a} and {@code &#rrggbb} take no room. */
	public static int visible(String text) {
		int count = 0;
		int i = 0;
		while (i < text.length()) {
			int code = codeLength(text, i);
			i += code > 0 ? code : 1;
			count += code > 0 ? 0 : 1;
		}
		return count;
	}

	/** As many whole words of a plain title as fit, and only a title whose first word is too long is cut inside it. */
	static String words(String title, int max) {
		if (title.length() <= max) {
			return title;
		}
		int end = title.lastIndexOf(' ', max);
		return end > 0 ? title.substring(0, end) : trim(title, max);
	}

	/** Cuts a legacy-coded string to at most {@code max} visible characters, ending in a dot when something was cut. */
	public static String trim(String text, int max) {
		if (visible(text) <= max) {
			return text;
		}
		StringBuilder out = new StringBuilder();
		int shown = 0;
		int i = 0;
		while (i < text.length() && shown < max - 1) {
			int code = codeLength(text, i);
			if (code > 0) {
				out.append(text, i, i + code);
				i += code;
			} else {
				out.append(text.charAt(i));
				shown++;
				i++;
			}
		}
		return out.toString().stripTrailing() + ".";
	}

	/** The length of the colour code starting at {@code index}, or 0 when none does. */
	private static int codeLength(String text, int index) {
		if (text.charAt(index) != '&' || index + 1 >= text.length()) {
			return 0;
		}
		if (text.charAt(index + 1) == '#' && index + 8 <= text.length() && text.substring(index + 2, index + 8).matches("[0-9a-fA-F]{6}")) {
			return 8;
		}
		return "0123456789abcdefklmnor".indexOf(Character.toLowerCase(text.charAt(index + 1))) >= 0 ? 2 : 0;
	}
}
