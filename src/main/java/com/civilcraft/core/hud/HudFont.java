package com.civilcraft.core.hud;

import com.civilcraft.core.Ids;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * The civilcraft:hud font that {@code tools/hud.py} writes: the vanilla letters moved down onto the row where the hearts were,
 * the stat icons and blank advances for placing text. The code points here are kept in step with that script.
 */
public final class HudFont {
	public static final Style STYLE = Style.EMPTY.withFont(new FontDescription.Resource(Ids.of("hud"))).withBold(false).withItalic(false);

	static final char HEALTH = (char) 0xF200;
	static final char DEFENSE = (char) 0xF201;
	static final char MANA = (char) 0xF202;
	static final char FOOD = (char) 0xF203;
	static final char OVERHEAL = (char) 0xF204;
	private static final char LAST_ICON = OVERHEAL;
	/** Every icon is 8 wide and a glyph is followed by one blank column. */
	static final int ICON_WIDTH = 9;

	private static final char RIGHT = (char) 0xF210;
	private static final char LEFT = (char) 0xF220;
	private static final int BITS = 10;

	private HudFont() {
	}

	/** Blank advances that move the pen by this many pixels, either way. Up to 1023 at a time. */
	static String space(int pixels) {
		StringBuilder out = new StringBuilder();
		int size = Math.min(Math.abs(pixels), (1 << BITS) - 1);
		for (int bit = 0; bit < BITS; bit++) {
			if ((size & 1 << bit) != 0) {
				out.append((char) ((pixels > 0 ? RIGHT : LEFT) + bit));
			}
		}
		return out.toString();
	}

	/** Text in the hud font, in a colour. Icons should be drawn in white so their own colours show. */
	static MutableComponent text(String text, int rgb) {
		return Component.literal(text).withStyle(STYLE.withColor(rgb));
	}

	/** The advance of one of this font's own characters, or -1 when it is not one. */
	static int width(char letter) {
		if (letter >= HEALTH && letter <= LAST_ICON) {
			return ICON_WIDTH;
		}
		if (letter >= RIGHT && letter < RIGHT + BITS) {
			return 1 << (letter - RIGHT);
		}
		if (letter >= LEFT && letter < LEFT + BITS) {
			return -(1 << (letter - LEFT));
		}
		return -1;
	}
}
