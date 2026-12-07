package com.civilcraft.items.enchant;

import com.civilcraft.items.ItemKind;
import java.util.EnumSet;
import java.util.Set;

/**
 * One enchant, vanilla or custom. {@code prices} are the Librarian's prices per level (index 0 is level I, 0 means the level
 * is not sold); levels above the last priced one come from drops only, and two books of the last priced level cannot be combined further.
 */
public record Enchant(String id, String name, int max, long[] prices, Set<ItemKind> applies, Set<String> conflicts, boolean custom,
	String text, double[] values, double[] extra) {
	static final Set<ItemKind> MELEE = EnumSet.of(ItemKind.SWORD, ItemKind.DAGGER, ItemKind.AXE);
	static final Set<ItemKind> BOW = EnumSet.of(ItemKind.BOW);
	static final Set<ItemKind> ARMOR = EnumSet.of(ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS);
	static final Set<ItemKind> DIGGERS = EnumSet.of(ItemKind.PICKAXE, ItemKind.TOOL_AXE, ItemKind.SHOVEL, ItemKind.HOE);
	static final Set<ItemKind> ROD = EnumSet.of(ItemKind.FISHING_ROD);

	/** The highest level the shop sells, which is also as far as books combine. */
	public int shopMax() {
		int top = 0;
		for (int i = 0; i < prices.length; i++) {
			if (prices[i] > 0) {
				top = i + 1;
			}
		}
		return top;
	}

	public long price(int level) {
		return level >= 1 && level <= prices.length ? prices[level - 1] : 0;
	}

	/** The main number of the effect at this level: percent, seconds or count as the text says. */
	public double value(int level) {
		return values[Math.clamp(level, 1, values.length) - 1];
	}

	/** The second number, for the few enchants with two effects. */
	public double extra(int level) {
		return extra[Math.clamp(level, 1, extra.length) - 1];
	}

	/** The catalog effect with this level's numbers filled in ({} is the main number, {2} the second). */
	public String describe(int level) {
		return text.replace("{}", number(value(level))).replace("{2}", extra == null ? "" : number(extra(level)));
	}

	private static String number(double value) {
		return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
	}

	public boolean fits(ItemKind kind) {
		return applies.contains(kind);
	}
}
