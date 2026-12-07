package com.civilcraft.items.reforge;

import static com.civilcraft.items.reforge.Reforge.Group.ARMOR;
import static com.civilcraft.items.reforge.Reforge.Group.BOW;
import static com.civilcraft.items.reforge.Reforge.Group.MELEE;
import static com.civilcraft.items.reforge.Reforge.Group.ROD;
import static com.civilcraft.items.reforge.Reforge.Group.STAFF;
import static com.civilcraft.items.reforge.Reforge.Group.TOOL;
import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemStats;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Tooltips;
import com.civilcraft.items.reforge.Reforge.Bonus;
import com.civilcraft.items.reforge.Reforge.Effect;
import com.civilcraft.items.reforge.Reforge.Group;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The 29 reforges, as data, and what the game does with them: stats, tooltip line and rolling. Unique effects live in {@link ReforgeEffects}. */
public final class Reforges {
	/** Fee by item rarity, COMMON to SOVEREIGN. */
	private static final long[] COST = {250, 750, 2_500, 8_000, 25_000, 60_000, 150_000};

	private static final Map<String, Reforge> BY_ID = new LinkedHashMap<>();

	static {
		stats("keen", "Keen", EnumSet.of(MELEE), bonus(STRENGTH, 2, 3, 5, 8, 12, 18, 26), bonus(CRIT_DAMAGE, 2, 3, 5, 8, 12, 18, 26));
		stats("brutal", "Brutal", EnumSet.of(MELEE), bonus(STRENGTH, 4, 6, 10, 16, 24, 36, 52));
		stats("precise", "Precise", EnumSet.of(MELEE, BOW), bonus(CRIT_CHANCE, 1, 2, 3, 4, 6, 8, 11));
		stats("savage", "Savage", EnumSet.of(MELEE, BOW), bonus(CRIT_DAMAGE, 4, 6, 10, 16, 24, 36, 52));
		stats("frenzied", "Frenzied", EnumSet.of(MELEE), bonus(FEROCITY, 1, 1, 2, 3, 5, 7, 10), bonus(ATTACK_SPEED, 2, 3, 5, 8, 12, 16, 20));
		stats("balanced", "Balanced", EnumSet.of(MELEE, BOW), bonus(STRENGTH, 1, 2, 3, 5, 7, 10, 14), bonus(CRIT_CHANCE, 1, 1, 1, 2, 3, 4, 5), bonus(CRIT_DAMAGE, 1, 2, 3, 5, 7, 10, 14));
		effect("hungering", "Hungering", EnumSet.of(MELEE), true, "Kills heal {}% of your max HP", 1, 1.5, 2, 3, 4, 5, 6);
		effect("echoing", "Echoing", EnumSet.of(MELEE), true, "Every 8th hit repeats as a ghost slash for {}%", 20, 22, 25, 28, 32, 36, 40);
		stats("arcane", "Arcane", EnumSet.of(STAFF), bonus(INTELLIGENCE, 6, 9, 15, 24, 36, 54, 78), bonus(ABILITY_DAMAGE, 0, 0, 1, 2, 3, 4, 6));
		both("channeled", "Channeled", EnumSet.of(STAFF), false, "Ability mana cost -{}%", new double[] {5, 6, 8, 10, 12, 14, 16}, bonus(INTELLIGENCE, 4, 6, 10, 16, 24, 36, 52));
		effect("overcharged", "Overcharged", EnumSet.of(STAFF), true, "Ability hits have a 5% chance to crackle for +{}%", 30, 35, 40, 50, 60, 70, 80);
		both("rapid", "Rapid", EnumSet.of(BOW), false, "Full draw time -{}%", new double[] {5, 8, 10, 12, 15, 18, 20}, bonus(STRENGTH, 1, 2, 3, 4, 6, 9, 13));
		stats("deadeye", "Deadeye", EnumSet.of(BOW), bonus(CRIT_CHANCE, 1, 1, 2, 3, 4, 6, 8), bonus(CRIT_DAMAGE, 2, 3, 5, 8, 12, 18, 26));
		both("heavy", "Heavy", EnumSet.of(BOW), true, "Arrows knock back further", new double[] {1, 1, 1, 1, 1, 1, 1}, bonus(STRENGTH, 3, 5, 8, 12, 18, 27, 39));
		effect("farsight", "Farsight", EnumSet.of(BOW), true, "Arrows that travel over 20 blocks deal +{}%", 6, 8, 10, 12, 15, 18, 22);
		effect("barbed", "Barbed", EnumSet.of(BOW), false, "Fully charged hits bleed for {}% of the hit over 3 s", 8, 10, 12, 15, 18, 22, 26);
		stats("sturdy", "Sturdy", EnumSet.of(ARMOR), bonus(HEALTH, 3, 5, 8, 12, 18, 27, 39), bonus(DEFENSE, 2, 3, 5, 8, 12, 18, 26));
		stats("hearty", "Hearty", EnumSet.of(ARMOR), bonus(HEALTH, 6, 9, 15, 24, 36, 54, 78));
		stats("fierce", "Fierce", EnumSet.of(ARMOR), bonus(STRENGTH, 1, 2, 3, 4, 6, 9, 13), bonus(CRIT_DAMAGE, 1, 2, 3, 5, 7, 10, 14));
		stats("wise", "Wise", EnumSet.of(ARMOR), bonus(INTELLIGENCE, 4, 6, 10, 16, 24, 36, 52));
		stats("nimble", "Nimble", EnumSet.of(ARMOR), bonus(SPEED, 1, 1, 2, 3, 4, 6, 8));
		stats("lucky", "Lucky", EnumSet.of(ARMOR), bonus(MAGIC_FIND, 0, 1, 1, 2, 3, 4, 5), bonus(HEALTH, 2, 3, 4, 6, 9, 13, 19));
		both("thorned", "Thorned", EnumSet.of(ARMOR), true, "Melee attackers take {}% of the damage they dealt", new double[] {2, 3, 4, 5, 6, 7, 8}, bonus(DEFENSE, 1, 2, 3, 4, 6, 9, 13));
		stats("ironhide", "Ironhide", EnumSet.of(ARMOR), bonus(DEFENSE, 3, 5, 8, 12, 18, 27, 39));
		stats("swift", "Swift", EnumSet.of(TOOL), bonus(MINING_SPEED, 5, 8, 12, 20, 30, 45, 65));
		// Rich adds the fortune of the tool's own skill; the stat here is a placeholder that Reforge.bonus swaps by item kind.
		stats("rich", "Rich", EnumSet.of(TOOL), bonus(MINING_FORTUNE, 3, 5, 8, 12, 18, 27, 39));
		effect("tireless", "Tireless", EnumSet.of(TOOL), true, "+{}% skill XP from blocks broken with this tool", 2, 3, 4, 5, 6, 8, 10);
		stats("lured", "Lured", EnumSet.of(ROD), bonus(FISHING_SPEED, 2, 4, 6, 9, 13, 18, 25));
		both("salted", "Salted", EnumSet.of(ROD), true, "+{}% damage to sea and lava creatures", new double[] {4, 6, 8, 10, 12, 15, 18}, bonus(SEA_CREATURE_CHANCE, 0, 0, 1, 1, 2, 2, 3));
	}

	private Reforges() {
	}

	/** Registers the stats, the tooltip line and the unique effects. Call once at startup. */
	public static void init() {
		registerStats();
		ReforgeEffects.init();
	}

	/** The stat modifier and the tooltip line; split out so tests can register them without the combat hooks. */
	public static void registerStats() {
		ItemStats.addModifier((stack, item, out) -> {
			Reforge reforge = of(stack);
			if (reforge != null && applies(reforge, item.kind())) {
				out.addAll(reforge.bonus(item.rarity(item.isUpgraded(stack)), item.kind()));
			}
		});
		Tooltips.addSection(Tooltips.STATS + 1, (stack, item, viewer, out) -> {
			Reforge reforge = of(stack);
			if (reforge != null && reforge.effect() != null && reforge.effect().live() && applies(reforge, item.kind())) {
				out.add(Txt.of("&9" + reforge.name() + ": &7" + reforge.effectText(item.rarity(item.isUpgraded(stack)))));
			}
		});
	}

	public static List<Reforge> all() {
		return List.copyOf(BY_ID.values());
	}

	public static @Nullable Reforge find(@Nullable String id) {
		return id == null ? null : BY_ID.get(id);
	}

	/** The reforge a stack carries, or null for none and for an id that no longer exists. */
	public static @Nullable Reforge of(ItemStack stack) {
		return find(ItemData.of(stack).reforge());
	}

	public static boolean reforgeable(ItemStack stack) {
		CustomItem item = CustomItems.of(stack);
		return item != null && Group.of(item.kind()) != null;
	}

	public static boolean applies(Reforge reforge, ItemKind kind) {
		Group group = Group.of(kind);
		return group != null && reforge.applies().contains(group);
	}

	public static long cost(Rarity rarity) {
		return COST[rarity.ordinal()];
	}

	/** The fee after a percent discount (perks, smiths): never below 1 coin, never more than 90% off. */
	public static long fee(Rarity rarity, double discountPercent) {
		return Math.max(1, Math.round(cost(rarity) * (100 - Math.clamp(discountPercent, 0, 90)) / 100.0));
	}

	/** The reforges a roll can land on for this kind of item, never the current one. */
	public static List<Reforge> pool(ItemKind kind, @Nullable String current) {
		List<Reforge> pool = new ArrayList<>();
		for (Reforge reforge : BY_ID.values()) {
			if (reforge.rollable() && applies(reforge, kind) && !reforge.id().equals(current)) {
				pool.add(reforge);
			}
		}
		return pool;
	}

	/** A weighted random reforge from the item kind's pool, or null when nothing else fits. */
	public static @Nullable Reforge roll(ItemKind kind, @Nullable String current, RandomGenerator random) {
		List<Reforge> pool = pool(kind, current);
		int total = pool.stream().mapToInt(Reforge::weight).sum();
		if (total == 0) {
			return null;
		}
		int pick = random.nextInt(total);
		for (Reforge reforge : pool) {
			pick -= reforge.weight();
			if (pick < 0) {
				return reforge;
			}
		}
		return pool.getLast();
	}

	private static Bonus bonus(Stat stat, double... perRarity) {
		return new Bonus(stat, row(perRarity));
	}

	private static double[] row(double... values) {
		if (values.length != Rarity.values().length) {
			throw new IllegalArgumentException("A reforge row needs one value per rarity");
		}
		return values;
	}

	private static void stats(String id, String name, Set<Group> applies, Bonus... bonuses) {
		put(new Reforge(id, name, applies, List.of(bonuses), null));
	}

	private static void effect(String id, String name, Set<Group> applies, boolean live, String text, double... perRarity) {
		put(new Reforge(id, name, applies, List.of(), new Effect(text, row(perRarity), live)));
	}

	private static void both(String id, String name, Set<Group> applies, boolean live, String text, double[] perRarity, Bonus... bonuses) {
		put(new Reforge(id, name, applies, List.of(bonuses), new Effect(text, row(perRarity), live)));
	}

	private static void put(Reforge reforge) {
		if (BY_ID.putIfAbsent(reforge.id(), reforge) != null) {
			throw new IllegalStateException("Duplicate reforge " + reforge.id());
		}
	}
}
