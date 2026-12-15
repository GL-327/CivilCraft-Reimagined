package com.civilcraft.items.reforge;

import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Rarity;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.List;
import java.util.Set;

/**
 * One reforge: which items take it, what it adds per rarity (index 0 to 6, COMMON to SOVEREIGN) and an optional unique effect.
 * An effect with {@code live} false has no hook yet, which keeps its reforge out of rolls.
 */
public record Reforge(String id, String name, Set<Group> applies, List<Bonus> bonuses, Effect effect) {
	/** The item categories a reforge applies to. */
	public enum Group {
		MELEE, STAFF, BOW, ARMOR, TOOL, ROD;

		public static Group of(ItemKind kind) {
			return switch (kind) {
				case SWORD, DAGGER, SPEAR, AXE, MACE -> MELEE;
				case STAFF -> STAFF;
				case BOW -> BOW;
				case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> ARMOR;
				case PICKAXE, TOOL_AXE, HOE, SHOVEL -> TOOL;
				case FISHING_ROD -> ROD;
				default -> null;
			};
		}
	}

	public record Bonus(Stat stat, double[] perRarity) {
	}

	/** {@code text} has one {} for the per-rarity number, which is a percent. */
	public record Effect(String text, double[] perRarity, boolean live) {
	}

	/** Stat reforges roll four times as often as the ones with a unique effect. */
	public int weight() {
		return effect == null ? 4 : 1;
	}

	public boolean rollable() {
		return effect == null || effect.live();
	}

	/** What the reforge adds to an item of this kind and rarity. Rich adds the fortune of the tool's own skill. */
	public StatMap bonus(Rarity rarity, ItemKind kind) {
		StatMap out = new StatMap();
		for (Bonus bonus : bonuses) {
			double value = bonus.perRarity[rarity.ordinal()];
			if (value != 0) {
				out.add(id.equals("rich") ? fortuneOf(kind) : bonus.stat, value);
			}
		}
		return out;
	}

	public double effectValue(Rarity rarity) {
		return effect == null ? 0 : effect.perRarity[rarity.ordinal()];
	}

	public String effectText(Rarity rarity) {
		return effect == null ? "" : effect.text.replace("{}", trim(effectValue(rarity)));
	}

	private static Stat fortuneOf(ItemKind kind) {
		return switch (kind) {
			case HOE -> Stat.FARMING_FORTUNE;
			case TOOL_AXE -> Stat.FORAGING_FORTUNE;
			default -> Stat.MINING_FORTUNE;
		};
	}

	private static String trim(double value) {
		return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
	}
}
