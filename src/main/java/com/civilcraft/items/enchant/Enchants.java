package com.civilcraft.items.enchant;

import static com.civilcraft.items.enchant.Enchant.ARMOR;
import static com.civilcraft.items.enchant.Enchant.BOW;
import static com.civilcraft.items.enchant.Enchant.DIGGERS;
import static com.civilcraft.items.enchant.Enchant.MELEE;
import static com.civilcraft.items.enchant.Enchant.ROD;

import com.civilcraft.core.text.Txt;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.enchant.Enchant.Origin;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Every enchant the books can carry: the 18 custom ones, the vanilla ones with their shop prices and the mod's registry
 * enchants by source. The rows are the catalog tables; the rules (what fits where, what conflicts, how far a level goes) live here too.
 */
public final class Enchants {
	private static final Map<String, Enchant> ALL = new LinkedHashMap<>();
	/** Prices for an enchant the Librarian never sells. */
	private static final long[] NONE = {};

	static {
		custom("ember_edge", "Ember Edge", 5, MELEE, p(5_000, 15_000, 45_000), "hits ignite the target for 3 s, burning {}% of the hit per second", new double[] {4,6,8,10,12}, null, "frostbite");
		custom("frostbite", "Frostbite", 5, MELEE, p(5_000, 15_000, 45_000), "hits chill the target by {}% speed (bosses half); every 6th hit raises ice spikes for {2}% of the hit", new double[] {6,9,12,15,18}, new double[] {15,20,25,30,35}, "ember_edge");
		custom("thunderclap", "Thunderclap", 4, both(MELEE, BOW), p(8_000, 24_000), "every 10th hit calls lightning for {}% of the hit, half of that to enemies within 3 blocks", new double[] {40,60,80,100}, null);
		custom("executioner", "Executioner", 5, both(MELEE, BOW), p(4_000, 12_000, 36_000, 110_000), "+{}% damage to targets below 30% HP", new double[] {3,6,9,12,15}, null, "giants_bane");
		custom("giants_bane", "Giant's Bane", 5, both(MELEE, BOW), p(4_000, 12_000, 36_000, 110_000), "+{}% damage to targets with more max HP than you", new double[] {4,8,12,16,20}, null, "executioner");
		custom("leeching", "Leeching", 3, MELEE, p(10_000, 30_000), "heal {}% of damage dealt, at most 2% max HP per second", new double[] {0.5,1,1.5}, null);
		custom("crescent", "Crescent", 3, MELEE, p(6_000, 18_000, 54_000), "swings cut a 120 degree arc for {}% of the hit to other enemies", new double[] {20,30,40}, null, "sweeping_edge");
		custom("seeker", "Seeker", 3, BOW, p(6_000, 18_000), "arrows turn {} degrees per tick toward the nearest enemy", new double[] {2,4,6}, null);
		custom("splinter", "Splinter", 4, BOW, p(5_000, 15_000, 45_000), "arrows shatter into {} shards that hit enemies within 3 blocks for 15% each", new double[] {2,3,4,5}, null);
		custom("snare", "Snare", 3, BOW, p(5_000, 15_000, 45_000), "fully charged arrows root non-boss mobs for {} s (10 s per target)", new double[] {0.5,0.75,1}, null);
		custom("brambleguard", "Brambleguard", 5, kinds(ItemKind.CHESTPLATE), p(4_000, 12_000, 36_000), "melee attackers take {}% of the damage they dealt", new double[] {3,6,9,12,15}, null, "grudgekeeper");
		custom("second_wind", "Second Wind", 3, kinds(ItemKind.LEGGINGS), p(10_000, 30_000), "below 25% HP heal {}% max HP over 3 s (90 s cooldown)", new double[] {10,15,20}, null);
		custom("quickstep", "Quickstep", 3, kinds(ItemKind.BOOTS), p(3_000, 9_000, 27_000), "after taking a hit, +{} Speed for 2 s", new double[] {20,30,40}, null);
		custom("aegis_pulse", "Aegis Pulse", 3, kinds(ItemKind.HELMET), p(8_000, 24_000), "every 20 s gain a shell absorbing {}% max HP", new double[] {4,6,8}, null);
		custom("grudgekeeper", "Grudgekeeper", 3, kinds(ItemKind.CHESTPLATE), p(6_000, 18_000), "+{}% damage per hit taken in the last 5 s, up to 5 stacks", new double[] {2,3,4}, null, "brambleguard");
		custom("smelters_touch", "Smelter's Touch", 1, kinds(ItemKind.PICKAXE), p(20_000), "ores drop their smelted form; fortune still applies", new double[] {1}, null, "silk_touch");
		custom("tether", "Tether", 1, both(both(MELEE, BOW), DIGGERS), p(15_000), "what you break or slay is drawn straight into your pack, and only what does not fit falls", new double[] {1}, null);
		custom("bumper_crop", "Bumper Crop", 5, kinds(ItemKind.HOE), p(3_000, 9_000, 27_000), "{}% chance a mature crop drops double", new double[] {1,2,3,4,5}, null);
		custom("treasure_lure", "Treasure Lure", 3, ROD, p(6_000, 18_000), "+{} points treasure chance; sea and lava creature drops +{2}%", new double[] {1,2,3}, new double[] {5,10,15});

		long[] damage = p(500, 1_500, 4_000, 10_000, 25_000);
		long[] protection = p(500, 1_500, 4_500, 12_000);
		vanilla("sharpness", "Sharpness", 5, MELEE, damage, "smite", "bane_of_arthropods");
		vanilla("smite", "Smite", 5, MELEE, damage, "sharpness", "bane_of_arthropods");
		vanilla("bane_of_arthropods", "Bane of Arthropods", 5, MELEE, damage, "sharpness", "smite");
		vanilla("power", "Power", 5, BOW, damage);
		vanilla("protection", "Protection", 4, ARMOR, protection, "fire_protection", "blast_protection", "projectile_protection");
		vanilla("fire_protection", "Fire Protection", 4, ARMOR, protection, "protection", "blast_protection", "projectile_protection");
		vanilla("blast_protection", "Blast Protection", 4, ARMOR, protection, "protection", "fire_protection", "projectile_protection");
		vanilla("projectile_protection", "Projectile Protection", 4, ARMOR, protection, "protection", "fire_protection", "blast_protection");
		vanilla("efficiency", "Efficiency", 5, DIGGERS, p(300, 900, 2_500, 6_000, 15_000));
		vanilla("fortune", "Fortune", 3, DIGGERS, p(2_000, 8_000, 30_000), "silk_touch");
		vanilla("looting", "Looting", 3, MELEE, p(2_000, 8_000, 30_000));
		vanilla("luck_of_the_sea", "Luck of the Sea", 3, ROD, p(1_000, 4_000, 12_000));
		vanilla("lure", "Lure", 3, ROD, p(1_000, 4_000, 12_000));
		vanilla("feather_falling", "Feather Falling", 4, kinds(ItemKind.BOOTS), p(400, 1_200, 3_000, 8_000));
		vanilla("unbreaking", "Unbreaking", 3, gear(), p(300, 1_000, 3_000));
		vanilla("mending", "Mending", 1, gear(), p(20_000), "infinity");
		vanilla("silk_touch", "Silk Touch", 1, DIGGERS, p(5_000), "fortune", "smelters_touch");
		vanilla("respiration", "Respiration", 3, kinds(ItemKind.HELMET), p(1_000, 2_000, 3_000));
		vanilla("aqua_affinity", "Aqua Affinity", 1, kinds(ItemKind.HELMET), p(1_000));
		vanilla("depth_strider", "Depth Strider", 3, kinds(ItemKind.BOOTS), p(1_000, 2_000, 3_000), "frost_walker");
		vanilla("frost_walker", "Frost Walker", 2, kinds(ItemKind.BOOTS), p(1_000, 2_000), "depth_strider");
		vanilla("soul_speed", "Soul Speed", 3, kinds(ItemKind.BOOTS), p(1_000, 2_000, 3_000));
		vanilla("swift_sneak", "Swift Sneak", 3, kinds(ItemKind.LEGGINGS), p(1_000, 2_000, 3_000));
		vanilla("thorns", "Thorns", 3, kinds(ItemKind.CHESTPLATE), p(1_000, 2_000, 3_000));
		vanilla("fire_aspect", "Fire Aspect", 2, MELEE, p(1_000, 2_000));
		vanilla("knockback", "Knockback", 2, MELEE, p(1_000, 2_000));
		vanilla("sweeping_edge", "Sweeping Edge", 3, kinds(ItemKind.SWORD), p(1_000, 2_000, 3_000), "crescent");
		vanilla("infinity", "Infinity", 1, BOW, p(1_000), "mending");
		vanilla("flame", "Flame", 1, BOW, p(1_000));
		vanilla("punch", "Punch", 2, BOW, p(1_000, 2_000));
		vanilla("multishot", "Multishot", 1, BOW, p(1_000), "piercing");
		vanilla("piercing", "Piercing", 4, BOW, p(1_000, 2_000, 3_000, 4_000), "multishot");
		vanilla("quick_charge", "Quick Charge", 3, BOW, p(1_000, 2_000, 3_000));
		vanilla("lunge", "Lunge", 3, kinds(ItemKind.SPEAR), p(1_500, 4_500, 12_000));
		vanilla("density", "Density", 5, MELEE, damage, "breach", "smite", "bane_of_arthropods");
		vanilla("breach", "Breach", 4, MELEE, p(1_500, 4_500, 12_000, 28_000), "density", "smite", "bane_of_arthropods");
		vanilla("wind_burst", "Wind Burst", 3, MELEE, p(3_000, 9_000, 25_000));
		vanilla("impaling", "Impaling", 5, EnumSet.of(ItemKind.SPEAR, ItemKind.SWORD), damage);
		vanilla("loyalty", "Loyalty", 3, EnumSet.of(ItemKind.SPEAR, ItemKind.SWORD), p(1_000, 2_000, 3_000), "riptide");
		vanilla("riptide", "Riptide", 3, EnumSet.of(ItemKind.SPEAR, ItemKind.SWORD), p(1_500, 4_000, 10_000), "loyalty", "channeling");
		vanilla("channeling", "Channeling", 1, EnumSet.of(ItemKind.SPEAR, ItemKind.SWORD), p(4_000), "riptide");

		// The civilcraft registry enchants. Each source keeps its own: tables, villagers, the sea, and the Librarian with bounties.
		Set<ItemKind> armed = both(MELEE, BOW);
		mod("serrated", "Serrated", 5, MELEE, Origin.TABLE, NONE, "+{}% melee damage and the cut bleeds for {2}% of the hit each second for 3 s",
			new double[] {3,6,9,12,15}, new double[] {1,1.5,2,2.5,3}, "sharpness", "smite", "bane_of_arthropods");
		mod("steady_draw", "Steady Draw", 5, BOW, Origin.TABLE, NONE, "+{}% bow damage and critical shots deal {2}% more", new double[] {3,6,9,12,15},
			new double[] {2,4,6,8,10}, "power");
		mod("rummage", "Rummage", 3, MELEE, Origin.TABLE, NONE, "+{} Magic Find and tiered mobs have a {2}% chance to drop their rare roll twice",
			new double[] {4,8,12}, new double[] {5,10,15}, "looting");
		mod("rootdeep", "Rootdeep", 5, EnumSet.of(ItemKind.HOE, ItemKind.TOOL_AXE), Origin.TABLE, NONE,
			"+{} Farming Fortune on a hoe or Foraging Fortune on an axe", new double[] {8,16,24,32,40}, null, "fortune");
		mod("quarryman", "Quarryman", 5, EnumSet.of(ItemKind.PICKAXE, ItemKind.SHOVEL), Origin.TABLE, NONE, "+{} Mining Fortune, so ore and stone pay out more",
			new double[] {10,20,30,40,50}, null);
		mod("bulwark", "Bulwark", 4, ARMOR, Origin.TABLE, NONE, "+{} Defense", new double[] {5,10,15,20}, null,
			"protection", "fire_protection", "blast_protection", "projectile_protection");
		mod("fleetfoot", "Fleetfoot", 3, kinds(ItemKind.BOOTS), Origin.TABLE, NONE, "+{} Speed", new double[] {4,8,12}, null, "wayfarer");
		mod("vigor", "Vigor", 5, EnumSet.of(ItemKind.CHESTPLATE, ItemKind.LEGGINGS), Origin.TABLE, NONE, "+{} Health", new double[] {8,16,24,32,40}, null);
		mod("honed", "Honed", 5, MELEE, Origin.TABLE, NONE, "+{}% Crit Damage", new double[] {4,8,12,16,20}, null);
		mod("sure_hand", "Sure Hand", 5, armed, Origin.TABLE, NONE, "+{}% Crit Chance", new double[] {1,2,3,4,5}, null);
		mod("tidecaller", "Tidecaller", 3, ROD, Origin.TABLE, NONE, "+{} Fishing Speed and +{2}% Sea Creature Chance", new double[] {8,16,24},
			new double[] {1,2,3}, "lure");

		mod("scholars_mark", "Scholar's Mark", 3, kinds(ItemKind.HELMET), Origin.TRADE, NONE, "+{} Intelligence", new double[] {20,40,60}, null);
		mod("warrant", "Warrant", 5, armed, Origin.TRADE, NONE, "+{}% damage to the kind of mob your current bounty is on",
			new double[] {4,8,12,16,20}, null);
		mod("wellspring", "Wellspring", 3, EnumSet.of(ItemKind.HELMET, ItemKind.CHESTPLATE), Origin.TRADE, NONE, "kills restore {}% of your max mana",
			new double[] {2,4,6}, null);
		mod("prospector", "Prospector", 3, kinds(ItemKind.PICKAXE), Origin.TRADE, NONE, "+{} Mining Fortune on ores", new double[] {15,30,45}, null,
			"silk_touch");
		mod("fieldhand", "Fieldhand", 3, kinds(ItemKind.HOE), Origin.TRADE, NONE, "+{} Farming Fortune and +{2} Speed", new double[] {6,12,18},
			new double[] {3,6,9});
		mod("wayfarer", "Wayfarer", 3, kinds(ItemKind.BOOTS), Origin.TRADE, NONE, "+{} Speed while you are in a copy", new double[] {6,12,18}, null,
			"fleetfoot");
		mod("deep_cast", "Deep Cast", 3, armed, Origin.TRADE, NONE, "+{}% damage to sea and lava creatures", new double[] {5,10,15}, null);
		mod("steadfast", "Steadfast", 3, kinds(ItemKind.LEGGINGS), Origin.TRADE, NONE, "take {}% less damage while below half health",
			new double[] {4,8,12}, null);
		mod("heft", "Heft", 4, EnumSet.of(ItemKind.AXE, ItemKind.MACE), Origin.TRADE, NONE, "+{} Strength", new double[] {6,12,18,24}, null);
		mod("long_shot", "Long Shot", 4, BOW, Origin.TRADE, NONE, "+{}% bow damage to targets more than 15 blocks away", new double[] {5,10,15,20}, null);

		mod("undertow", "Undertow", 3, MELEE, Origin.FISHING, NONE, "+{}% melee damage while you stand in water or rain", new double[] {5,10,15}, null);
		mod("pearl_diver", "Pearl Diver", 3, kinds(ItemKind.HELMET), Origin.FISHING, NONE, "+{}% Sea Creature Chance and +{2} Magic Find",
			new double[] {1,2,3}, new double[] {2,4,6});
		mod("kelpweave", "Kelpweave", 3, EnumSet.of(ItemKind.LEGGINGS, ItemKind.BOOTS), Origin.FISHING, NONE, "+{} Defense while you are in water",
			new double[] {8,16,24}, null);
		mod("sunken_luck", "Sunken Luck", 3, ROD, Origin.FISHING, NONE, "{}% chance a catch comes up twice", new double[] {4,8,12}, null);
		mod("tidebound", "Tidebound", 3, BOW, Origin.FISHING, NONE, "+{}% bow damage to targets in water", new double[] {8,16,24}, null);
		mod("shellback", "Shellback", 4, kinds(ItemKind.CHESTPLATE), Origin.FISHING, NONE, "take {}% less damage from sea and lava creatures",
			new double[] {5,10,15,20}, null);

		mod("conduit", "Conduit", 5, armed, Origin.BOOK, p(6_000, 18_000, 54_000), "hits restore {}% of your max mana, once a second",
			new double[] {0.5,1,1.5,2,2.5}, null);
		mod("overcharge", "Overcharge", 5, armed, Origin.BOOK, p(5_000, 15_000, 45_000), "+{}% Ability Damage", new double[] {2,4,6,8,10}, null);
		mod("fidelity", "Fidelity", 5, armed, Origin.BOOK, p(8_000, 24_000, 72_000), "+{}% damage in the copies, rising to double that by copy 100",
			new double[] {2,4,6,8,10}, null);
		mod("thick_file", "Thick File", 3, kinds(ItemKind.HELMET), Origin.BOOK, p(6_000, 18_000), "+{} Magic Find while you are in a copy",
			new double[] {3,6,9}, null);
		mod("hunters_tally", "Hunter's Tally", 5, armed, Origin.BOOK, p(10_000, 30_000, 90_000), "+{}% damage to bosses", new double[] {3,6,9,12,15}, null);
		mod("echo_edge", "Echo Edge", 3, EnumSet.of(ItemKind.SWORD, ItemKind.DAGGER), Origin.BOOK, p(12_000, 36_000), "+{} Ferocity",
			new double[] {4,8,12}, null);
	}

	private Enchants() {
	}

	private static void custom(String id, String name, int max, Set<ItemKind> applies, long[] prices, String text, double[] values, double[] extra,
		String... conflicts) {
		add(new Enchant(id, name, max, prices, applies, Set.of(conflicts), Origin.CUSTOM, text, values, extra));
	}

	private static void vanilla(String id, String name, int max, Set<ItemKind> applies, long[] prices, String... conflicts) {
		add(new Enchant(id, name, max, prices, applies, Set.of(conflicts), Origin.VANILLA, "", new double[] {0}, null));
	}

	private static void mod(String id, String name, int max, Set<ItemKind> applies, Origin origin, long[] prices, String text, double[] values,
		double[] extra, String... conflicts) {
		add(new Enchant(id, name, max, prices, applies, Set.of(conflicts), origin, text, values, extra));
	}

	private static void add(Enchant enchant) {
		if (ALL.putIfAbsent(enchant.id(), enchant) != null) {
			throw new IllegalStateException("Duplicate enchant " + enchant.id());
		}
	}

	private static long[] p(long... prices) {
		return prices;
	}

	private static Set<ItemKind> kinds(ItemKind kind) {
		return EnumSet.of(kind);
	}

	private static Set<ItemKind> both(Set<ItemKind> a, Set<ItemKind> b) {
		Set<ItemKind> all = EnumSet.copyOf(a);
		all.addAll(b);
		return all;
	}

	private static Set<ItemKind> gear() {
		Set<ItemKind> all = both(both(MELEE, BOW), both(ARMOR, DIGGERS));
		all.add(ItemKind.FISHING_ROD);
		return all;
	}

	/** The coin fee for applying a custom book: 1,000 x level squared, less a discount in percent. */
	public static long fee(int level, double discountPercent) {
		return Math.round(1_000.0 * level * level * Math.max(0, 1 - discountPercent / 100));
	}

	/** The Librarian's price for a book after a percent discount; 0 when that level is not sold. */
	public static long shopPrice(String id, int level, double discountPercent) {
		Enchant enchant = ALL.get(id);
		long base = enchant == null ? 0 : enchant.price(level);
		return base == 0 ? 0 : Math.round(base * Math.max(0, 1 - discountPercent / 100));
	}

	/** Starts every effect listener and the stations. Called from the item system's init. */
	public static void init() {
		VanillaEnchants.init();
		WeaponEnchants.init();
		BowEnchants.init();
		ArmorEnchants.init();
		ToolEnchants.init();
		Tether.init();
		ModEnchants.init();
		CustomEnchantSupport.init();
		EnchantingLectern.init();
		Librarian.init();
	}

	public static @Nullable Enchant get(String id) {
		return ALL.get(id);
	}

	public static Collection<Enchant> all() {
		return ALL.values();
	}

	public static List<Enchant> custom() {
		return ALL.values().stream().filter(Enchant::custom).toList();
	}

	/** The mod's enchants in the civilcraft enchantment registry, every source. */
	public static List<Enchant> registry() {
		return ALL.values().stream().filter(Enchant::registry).toList();
	}

	public static List<Enchant> from(Origin origin) {
		return ALL.values().stream().filter(enchant -> enchant.origin() == origin).toList();
	}

	/** The display name; unknown ids are title-cased so a stray id still reads. */
	public static String name(String id) {
		Enchant enchant = ALL.get(id);
		if (enchant != null) {
			return enchant.name();
		}
		StringBuilder text = new StringBuilder();
		for (String word : id.split("_")) {
			text.append(text.length() == 0 ? "" : " ").append(word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
		}
		return text.toString();
	}

	/** "Ember Edge III". */
	public static String label(String id, int level) {
		return name(id) + " " + Txt.roman(level);
	}

	public enum Outcome {
		OK("Enchanted"),
		WRONG_ITEM("That enchant does not fit this item"),
		CONFLICT("It conflicts with an enchant already on the item"),
		NOT_BETTER("The item already has this enchant at that level or higher"),
		UNKNOWN("Unknown enchant");

		public final String message;

		Outcome(String message) {
			this.message = message;
		}
	}

	/** The level an item would end up with; 0 when {@code outcome} is not OK. */
	public record Plan(Outcome outcome, int level) {
		public boolean ok() {
			return outcome == Outcome.OK;
		}
	}

	/**
	 * What a book of {@code level} does to an item of these kinds that already carries {@code present} (id to level, vanilla and custom).
	 * Same level as already there raises it by one up to the enchant's maximum, like vanilla; a lower level is refused.
	 */
	public static Plan plan(Set<ItemKind> kinds, Map<String, Integer> present, String id, int level) {
		Enchant enchant = ALL.get(id);
		if (enchant == null || level < 1 || level > enchant.max()) {
			return new Plan(Outcome.UNKNOWN, 0);
		}
		if (kinds.stream().noneMatch(enchant::fits)) {
			return new Plan(Outcome.WRONG_ITEM, 0);
		}
		for (String other : present.keySet()) {
			Enchant held = ALL.get(other);
			if (!other.equals(id) && (enchant.conflicts().contains(other) || held != null && held.conflicts().contains(id))) {
				return new Plan(Outcome.CONFLICT, 0);
			}
		}
		int have = present.getOrDefault(id, 0);
		if (have > level || have == level && level >= enchant.max()) {
			return new Plan(Outcome.NOT_BETTER, 0);
		}
		return new Plan(Outcome.OK, have == level ? level + 1 : level);
	}

	/** Two books of the same enchant and level make one a level higher, as far as the shop sells and never past the maximum. */
	public static int combined(String id, int level) {
		Enchant enchant = ALL.get(id);
		if (enchant == null || level >= enchant.shopMax() || level >= enchant.max()) {
			return 0;
		}
		return level + 1;
	}
}
