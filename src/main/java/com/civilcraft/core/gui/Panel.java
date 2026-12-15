package com.civilcraft.core.gui;

import com.civilcraft.core.Ids;
import com.civilcraft.core.text.Txt;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

/**
 * The art behind a menu. A chest menu is a vanilla window, so its look is one glyph of the civilcraft:gui font put
 * in the window's title and moved left until it covers the window. {@code tools/gui.py} draws the glyphs and the code
 * points here are kept in step with it.
 */
public final class Panel {
	/** White, or the font tints the art with the colour of the text. */
	private static final Style FONT = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("gui"))).withColor(0xFFFFFF)
		.withBold(false).withItalic(false);
	/** The hub, which fills the whole window. */
	public static final char HUB = (char) 0xE920;
	/** The crafting grid: five rows where only the grid, the result and one button are slots. */
	public static final char CRAFT = (char) 0xE921;
	/** The front page of the research tree, which fills the whole window: the trunk, a door for each branch, a row of tools and a bar. */
	public static final char RESEARCH = (char) 0xE922;
	/** One research node over the whole window: where it sits on its branch, what it asks for, its button and what it opens. */
	public static final char RESEARCH_NODE = (char) 0xE923;
	/** Research complete over the whole window: a banner, the node and everything it opened. */
	public static final char RESEARCH_DONE = (char) 0xE924;
	/** One set of armour over the whole window: the armour down a stand, its weapons, its tools and what it is made of. */
	public static final char RESEARCH_SET = (char) 0xE926;
	/** The most nodes a branch page has track for. */
	public static final int BRANCH_ROOM = 12;
	private static final int WIDTH = 176;

	/** The branch page drawn for a branch of this many nodes, so its track ends at its last node. */
	public static char branch(int nodes) {
		return (char) (0xE930 + Math.clamp(nodes, 1, BRANCH_ROOM));
	}
	/**
	 * What a research node opens over the whole window: this many rows of sets from the top, each with its stand on the left, then
	 * a row of headings and columns of loose items under them. Nine or more is a page that is sets all the way down.
	 */
	public static char unlocks(int setRows) {
		return (char) (0xE940 + Math.clamp(setRows, 0, 9));
	}

	/** How far in the game starts a window's title. */
	private static final int TITLE_X = 8;
	/** Most a heading can hold before it runs off the band at the top of a panel. */
	public static final int HEADING = 28;
	private static final char RIGHT = (char) 0xF210;
	private static final char LEFT = (char) 0xF220;
	private static final int BITS = 10;

	private Panel() {
	}

	/** A menu whose top and bottom rows are tool bars. */
	public static char framed(int rows) {
		return (char) (0xE900 + rows);
	}

	/** A menu that is slots from top to bottom. */
	public static char plain(int rows) {
		return (char) (0xE910 + rows);
	}

	/**
	 * A window title that draws the panel and then says {@code text}. The pen steps back to the window's edge, draws
	 * the glyph and steps back again to where a title starts. A glyph is followed by one blank column.
	 */
	public static Component title(char glyph, String text) {
		return Component.empty()
			.append(Component.literal(space(-TITLE_X) + glyph + space(TITLE_X - WIDTH - 1)).withStyle(FONT))
			.append(Txt.of(readable(clip(text))));
	}

	/** Cuts a title that would run off the band, such as one with a long player or settlement name in it. Colour codes do not count. */
	static String clip(String text) {
		StringBuilder out = new StringBuilder();
		int seen = 0;
		int room = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '&' && i + 1 < text.length()) {
				int length = text.charAt(i + 1) == '#' && i + 7 < text.length() ? 8 : 2;
				out.append(text, i, i + length);
				i += length - 1;
				continue;
			}
			if (++seen > HEADING) {
				out.setLength(room);
				return out.append('.').toString();
			}
			out.append(c);
			if (seen == HEADING - 1) {
				room = out.length();
			}
		}
		return out.toString();
	}

	/** Titles were written for the pale vanilla window. On a dark panel the dark codes turn pale. */
	static String readable(String text) {
		return "&f" + text.replace("&8", "&7").replace("&0", "&7");
	}

	private static String space(int pixels) {
		StringBuilder out = new StringBuilder();
		int size = Math.min(Math.abs(pixels), (1 << BITS) - 1);
		for (int bit = 0; bit < BITS; bit++) {
			if ((size & 1 << bit) != 0) {
				out.append((char) ((pixels > 0 ? RIGHT : LEFT) + bit));
			}
		}
		return out.toString();
	}
}
