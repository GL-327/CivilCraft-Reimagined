package com.civilcraft.items;

import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * The stats of one stack: what the definition says for its row (base or upgraded) plus whatever reforges, enchants or upgrades add.
 * Those features register a {@link Modifier}; nothing here knows about them.
 */
public final class ItemStats {
	@FunctionalInterface
	public interface Modifier {
		/** Adds to {@code out}, which already holds the definition's stats and the changes of earlier modifiers. */
		void modify(ItemStack stack, CustomItem item, StatMap out);
	}

	private static final List<Modifier> MODIFIERS = new ArrayList<>();

	private ItemStats() {
	}

	public static void addModifier(Modifier modifier) {
		MODIFIERS.add(modifier);
	}

	/** The full stats of the stack; empty for vanilla items. A fresh map the caller may change. */
	public static StatMap of(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		return item == null ? new StatMap() : of(stack, item);
	}

	static StatMap of(ItemStack stack, CustomItem item) {
		StatMap stats = item.stats(item.isUpgraded(stack)).copy();
		for (Modifier modifier : MODIFIERS) {
			modifier.modify(stack, item, stats);
		}
		return stats;
	}

	/** Only what the modifiers added, which the tooltip shows in blue brackets. */
	public static StatMap bonus(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		if (item == null) {
			return new StatMap();
		}
		StatMap total = of(stack, item);
		StatMap negativeBase = item.stats(item.isUpgraded(stack)).copy().scale(-1);
		return total.addAll(negativeBase);
	}

	/** Clears the modifiers; for tests. */
	static void reset() {
		MODIFIERS.clear();
	}
}
