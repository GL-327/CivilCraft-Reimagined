package com.civilcraft.core.gui;

import com.civilcraft.core.text.Wrap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * How tooltips in the menus are laid out, so they read the same everywhere: short lines, one muted colour for the
 * body, a small grey label in front of a value and the mark of what is done or missing in front of a requirement.
 */
public final class Lore {
	/** The longest line of body text: the one width every description in the mod wraps at. */
	public static final int WIDTH = Wrap.WIDTH;
	public static final String DONE = "&a\u2714 ";
	public static final String MISSING = "&c\u2718 ";
	public static final String DOT = "\u25CF ";

	private Lore() {
	}

	/**
	 * Tells the client to leave a tooltip's lines as they are. It breaks every line at 170 pixels otherwise, about 28 letters,
	 * and lines this mod has already wrapped come out with a stray word under each.
	 */
	public static void keepLines(ItemStack stack) {
		TooltipDisplay display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
		if (display.splitLines()) {
			stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, display.hideTooltip(), display.hiddenComponents()));
		}
	}

	/** {@code text} broken at spaces into lines of at most {@link #WIDTH}, each starting with {@code colour}. The text has no colour codes of its own. */
	public static List<String> wrap(String colour, String text) {
		return wrap(colour, text, WIDTH);
	}

	public static List<String> wrap(String colour, String text, int width) {
		String body = text.strip().replaceAll("\\s+", " ");
		return body.isEmpty() ? new ArrayList<>() : new ArrayList<>(Wrap.lines(colour + body, width));
	}

	/** At most {@code most} lines of wrapped text. The last one ends in three dots when there was more. */
	public static List<String> wrap(String colour, String text, int width, int most) {
		List<String> lines = wrap(colour, text, width);
		if (lines.size() <= most) {
			return lines;
		}
		List<String> cut = new ArrayList<>(lines.subList(0, most));
		cut.set(most - 1, cut.get(most - 1) + "...");
		return cut;
	}

	/** A small grey label and its value on one line: {@code Gives  +10 Health}. */
	public static String field(String label, String value) {
		return "&8" + label + "  " + value;
	}

	/** A requirement with its mark: green and ticked when it is met, red and crossed when it is not. */
	public static String need(boolean met, String text) {
		return (met ? DONE : MISSING) + "&f" + text;
	}

	/** A row of squares, {@code done} of {@code total} lit in {@code colour}, then the count. */
	public static String squares(int done, int total, String colour) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < total; i++) {
			out.append(i < done ? colour : "&8").append('\u25A0');
		}
		return out + " &f" + done + "&7/" + total;
	}
}
