package com.civilcraft.items.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.IntUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;

/**
 * How far the enchanting table reaches past vanilla, and the rules that keep those levels at the table. Fifteen shelves give
 * costs up to 30 as always. Every shelf past fifteen within four blocks of the table ({@link #shelvesAround}) adds two more, up to
 * 90 with forty-five; the vanilla ring and the outer ring (three blocks out, two high) still count the way they did. A cost over 30 lets a vanilla enchant roll past its maximum: up to
 * two more by 60 and up to double by 90. Anvils, books, trades and the grindstone never make or raise those levels.
 */
public final class LevelCaps {
	public static final int VANILLA_SHELVES = 15;
	public static final int OUTER_SHELVES = 30;
	public static final int VANILLA_COST = 30;
	public static final int MAX_COST = 90;
	/** Vanilla enchants whose effect stops working or breaks past a level, so the table never goes beyond it. */
	private static final Map<String, Integer> CEILINGS = Map.of(
		// The water speed attribute is capped at 1, which level III already reaches.
		"depth_strider", 3,
		// From level VI the bite timer never runs out and nothing is ever caught.
		"lure", 5,
		// From level V the crossbow charge time reaches zero.
		"quick_charge", 4);

	private LevelCaps() {
	}

	/** Shelf power from the vanilla ring and the outer ring; the outer one counts only once the vanilla ring is full. */
	public static int power(int vanillaShelves, int outerShelves) {
		if (vanillaShelves < VANILLA_SHELVES) {
			return Math.max(0, vanillaShelves);
		}
		return VANILLA_SHELVES + Math.clamp(outerShelves, 0, OUTER_SHELVES);
	}

	/**
	 * Vanilla's cost formula with the shelf cap raised from 15 to 45. {@code eight} is a roll of 0 to 7 and {@code spread}
	 * one of 0 to {@code power}, the same two draws vanilla makes, so a full vanilla ring still shows exactly what it did.
	 */
	public static int cost(int slot, int power, int eight, int spread) {
		int shelves = Math.clamp(power, 0, VANILLA_SHELVES + OUTER_SHELVES);
		int base = eight + 1 + (shelves >> 1) + spread;
		if (slot == 0) {
			return Math.max(base / 3, 1);
		}
		return slot == 1 ? base * 2 / 3 + 1 : Math.max(base, shelves * 2);
	}

	/** Shelves farther out than this are not counted. */
	public static final int REACH = 4;

	/**
	 * Every bookshelf near a table, whatever the layout: up to four blocks out on each side, from one below the table to two above,
	 * with nothing needed in between. A room lined with shelves reaches the full 90 without building the rings by hand.
	 */
	public static int shelvesAround(Level level, BlockPos table) {
		int count = 0;
		for (int dy = -1; dy <= 2; dy++) {
			for (int dx = -REACH; dx <= REACH; dx++) {
				for (int dz = -REACH; dz <= REACH; dz++) {
					if ((dx != 0 || dz != 0) && level.getBlockState(table.offset(dx, dy, dz)).is(BlockTags.ENCHANTMENT_POWER_PROVIDER)) {
						count++;
					}
				}
			}
		}
		return count;
	}

	/** Bookshelves in the outer ring around a table: three blocks out on each side, at the table's height and one above. */
	public static int outerShelves(Level level, BlockPos table) {
		int count = 0;
		for (int dy = 0; dy <= 1; dy++) {
			for (int dx = -3; dx <= 3; dx++) {
				for (int dz = -3; dz <= 3; dz++) {
					if ((Math.abs(dx) == 3 || Math.abs(dz) == 3) && level.getBlockState(table.offset(dx, dy, dz)).is(BlockTags.ENCHANTMENT_POWER_PROVIDER)) {
						count++;
					}
				}
			}
		}
		return count;
	}

	/**
	 * The highest level the table may give a vanilla enchant at this cost. Up to 30 it is the vanilla maximum. Over 30 it climbs
	 * to two past the maximum by 60, then on to double the maximum by 90. Single level enchants stay at I.
	 */
	public static int cap(String id, int vanillaMax, int cost) {
		if (vanillaMax <= 1 || cost <= VANILLA_COST) {
			return Math.max(1, vanillaMax);
		}
		int at = Math.min(cost, MAX_COST);
		int plus = at <= 60 ? 2 * (at - VANILLA_COST) / 30 : 2 + (Math.max(vanillaMax, 2) - 2) * (at - 60) / 30;
		return Math.min(vanillaMax + plus, CEILINGS.getOrDefault(id, Integer.MAX_VALUE));
	}

	/**
	 * Lifts a level rolled at cost 30 toward the cap for the real cost. {@code below} returns a roll from 0 to one less than its
	 * argument; the better of two rolls is added, so deep tables lean high without always reaching the top.
	 */
	public static int raise(int rolled, int cap, IntUnaryOperator below) {
		if (rolled >= cap) {
			return rolled;
		}
		int room = cap - rolled + 1;
		return rolled + Math.max(below.applyAsInt(room), below.applyAsInt(room));
	}

	/**
	 * The table's offers for an item at {@code cost}, with vanilla enchants lifted past their maximum. Books are never lifted,
	 * and nor are the mod's own enchants. The seed comes from the menu, so the hint and the real enchant agree.
	 */
	public static List<EnchantmentInstance> raise(List<EnchantmentInstance> offers, int cost, long seed) {
		if (cost <= VANILLA_COST || offers.isEmpty()) {
			return offers;
		}
		Random random = new Random(seed * 31 + 17);
		List<EnchantmentInstance> out = new ArrayList<>(offers.size());
		for (EnchantmentInstance offer : offers) {
			Holder<Enchantment> holder = offer.enchantment();
			String id = holder.unwrapKey().filter(key -> key.identifier().getNamespace().equals("minecraft"))
				.map(key -> key.identifier().getPath()).orElse(null);
			if (id == null) {
				out.add(offer);
				continue;
			}
			int level = raise(offer.level(), cap(id, holder.value().getMaxLevel(), cost), random::nextInt);
			out.add(level == offer.level() ? offer : new EnchantmentInstance(holder, level));
		}
		return out;
	}

	/**
	 * The level an anvil leaves when it adds {@code added} to {@code base}. A level past the maximum is kept as it is on the
	 * item it was rolled on and never goes up. Anything else follows vanilla: equal levels make one more, up to the maximum.
	 */
	public static int anvil(int base, int added, int max) {
		if (base > max) {
			return base;
		}
		int level = base == added ? added + 1 : Math.max(base, added);
		return Math.min(level, max);
	}
}
