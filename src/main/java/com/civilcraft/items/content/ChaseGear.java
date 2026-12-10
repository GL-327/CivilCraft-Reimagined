package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.chase.Abyssal;
import com.civilcraft.items.ability.chase.Cinderscale;
import com.civilcraft.items.ability.chase.Coronation;
import com.civilcraft.items.ability.chase.Singularity;
import com.civilcraft.items.ability.chase.Stormwing;
import com.civilcraft.items.ability.signature.Beams;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The G5 chase gear: the two Mythic Dragon sets (dormant at G4, Awakened at G5 through an in-place altar upgrade),
 * the Sovereign Edge, the Abyssal Longbow and the Ultra Overclocked HPEBM.
 */
final class ChaseGear {
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
	private static final Item[] DIAMOND = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
	private static final Stat[] OFFENSE = {HEALTH, DEFENSE, STRENGTH, CRIT_CHANCE, CRIT_DAMAGE};
	private static final Stat[] MAGE = {HEALTH, DEFENSE, INTELLIGENCE, ABILITY_DAMAGE, SPEED};

	private ChaseGear() {
	}

	static void register() {
		Cinderscale.init();
		Stormwing.init();
		Coronation.init();
		Abyssal.init();
		cinderscale();
		stormwing();
		sovereignEdge();
		abyssalLongbow();
		ultraHpebm();
	}

	private static void cinderscale() {
		pieces("cinderscale", "Cinderscale Dragon", NETHERITE, ArmorLook.NETHERITE, "dune", "redstone", OFFENSE,
			new String[] {"Helm", "Breastplate", "Greaves", "Talons"},
			new double[][] {{154, 95, 31, 5, 31}, {224, 138, 45, 8, 45}, {182, 112, 36, 7, 36}, {140, 85, 28, 5, 28}},
			new double[][] {{242, 132, 48, 6, 46}, {352, 192, 70, 10, 67}, {286, 156, 57, 8, 55}, {220, 120, 45, 6, 42}},
			new Object[][] {
				{"wyrm_cinder_heart", 8, "warlord_heartstone", 1, "refined_gold", 1, "enchanted_diamond", 32},
				{"wyrm_cinder_heart", 12, "warlord_heartstone", 1, "refined_gold", 2, "enchanted_diamond", 48},
				{"wyrm_cinder_heart", 10, "warlord_heartstone", 1, "refined_gold", 1, "enchanted_diamond", 40},
				{"wyrm_cinder_heart", 6, "warlord_heartstone", 1, "refined_gold", 1, "enchanted_diamond", 24}},
			"piglin:6", "&7Scales that remember the furnace they were cooled from.");
		ArmorSet.of("cinderscale", "Cinderscale Dragon")
			.bonus(Gear.FULL_SET, "Dragon's Furnace: melee hits add Heat (up to 20) and an ember ring grows at your feet. Sneak and use at 20 Heat to spend it: a dragon head on your shoulder breathes fire in an 8 block 60 degree cone for 6x weapon damage over 2s.")
			.upgradedBonus(Gear.FULL_SET, "Dragon's Furnace: melee hits add Heat (up to 20). Sneak and use at 20 Heat: a dragon head breathes fire in an 8 block 60 degree cone for 6x weapon damage over 2s and leaves magma spikes (1x weapon damage). Take 15% less damage for 4s after breathing. +10% damage to bosses. Blackstone wings.")
			.passive(Gear.FULL_SET, Cinderscale::passive)
			.register();
	}

	private static void stormwing() {
		pieces("stormwing", "Stormwing Dragon", DIAMOND, ArmorLook.DIAMOND, "bolt", "amethyst", MAGE,
			new String[] {"Helm", "Mantle", "Leggings", "Boots"},
			new double[][] {{150, 92, 99, 4, 6}, {218, 134, 144, 6, 10}, {177, 109, 117, 5, 8}, {135, 85, 90, 5, 6}},
			new double[][] {{231, 132, 150, 6, 9}, {336, 192, 218, 10, 13}, {273, 156, 177, 8, 10}, {210, 120, 135, 6, 8}},
			new Object[][] {
				{"gale_eye", 8, "wyrm_cinder_heart", 4, "riftwalker_heartstone", 1, "refined_ender_pearl", 1, "enchanted_diamond", 32},
				{"gale_eye", 12, "wyrm_cinder_heart", 6, "riftwalker_heartstone", 1, "refined_ender_pearl", 2, "enchanted_diamond", 48},
				{"gale_eye", 10, "wyrm_cinder_heart", 5, "riftwalker_heartstone", 1, "refined_ender_pearl", 1, "enchanted_diamond", 40},
				{"gale_eye", 6, "wyrm_cinder_heart", 3, "riftwalker_heartstone", 1, "refined_ender_pearl", 1, "enchanted_diamond", 24}},
			"enderman:6", "&7The sky answers to whoever wears its wings.");
		ArmorSet.of("stormwing", "Stormwing Dragon")
			.bonus(Gear.FULL_SET, "Stormcall: every 50 mana you spend adds 1 Static (up to 10). At 10, your next ability hit calls lightning that chains through up to 5 enemies within 6 blocks of each other for 4,000 base ability damage each. Sneaking in mid-air glides on storm wings.")
			.upgradedBonus(Gear.FULL_SET, "Stormcall: every 50 mana you spend adds 1 Static (up to 10). At 10, your next ability hit calls lightning that chains through up to 8 enemies for 6,000 base ability damage each. Sneaking in mid-air glides on storm wings. +10% mana regeneration.")
			.passive(Gear.FULL_SET, Stormwing::passive)
			.register();
	}

	/**
	 * Registers the four pieces of a Mythic Dragon set: the dormant stat rows, the Awakened rows, the altar recipe that crafts each
	 * piece and the altar upgrade that awakens it. {@code slayer} is the slayer level that unlocks crafting.
	 */
	private static void pieces(String set, String setName, Item[] material, ArmorLook worn, String pattern, String trimMaterial, Stat[] columns,
		String[] suffix, double[][] stats, double[][] awakened, Object[][] cost, String slayer, String lore) {
		String[] slots = {"helmet", "chestplate", "leggings", "boots"};
		for (int i = 0; i < slots.length; i++) {
			String id = set + "_" + slots[i];
			CustomItem.of(id, setName + " " + suffix[i], KIND[i], Rarity.MYTHIC)
				.look(Look.of(material[i]).armor(worn).trim(pattern, trimMaterial).worn(set).glint())
				.stats(pairs(columns, stats[i]))
				.upgraded("Awakened", StatMap.of(pairs(columns, awakened[i])))
				.set(set)
				.lore(lore)
				.tier(4).source(Source.CRAFTED).sell(5_000_000).register();
			Costs.of(Recipe.shapeless(id, 1), cost[i]).station(Station.ALTAR).gate("slayer", slayer).register();
			Costs.of(Recipe.upgrade(id), "wyrmsoul_prism", 1, "deepsworn_heartstone", 1, "refined_diamond", 2).gate("slayer", "warden:5").register();
		}
	}

	private static Object[] pairs(Stat[] columns, double[] values) {
		Object[] pairs = new Object[columns.length * 2];
		for (int i = 0; i < columns.length; i++) {
			pairs[i * 2] = columns[i];
			pairs[i * 2 + 1] = values[i];
		}
		return pairs;
	}

	private static void sovereignEdge() {
		CustomItem.of("sovereign_edge", "The Sovereign Edge", ItemKind.SWORD, Rarity.SOVEREIGN)
			.look(Look.of(Items.GOLDEN_SWORD).model("sovereign_edge"))
			.stats(DAMAGE, 700, STRENGTH, 280, CRIT_CHANCE, 5, CRIT_DAMAGE, 70)
			.ability(Ability.of("Coronation", Trigger.RIGHT_CLICK, "A crown of 8 golden blades circles above you for 8s: +15% damage, and each of your hits sends one blade at the target for 30% of the hit. When it ends or is recast, the remaining blades fall as meteors on enemies within 8 blocks for 4x weapon damage each.", Coronation::crown).mana(150).cooldown(20))
			.ability(Ability.of("Regal Presence", Trigger.PASSIVE, "Allies within 10 blocks deal +5% damage. Only one Sovereign aura applies at a time.", Gear::onEvents))
			.lore("&7Nobody on site admits to making it.")
			.tier(5).source(Source.CRAFTED).sell(15_000_000).register();
		Costs.of(Recipe.shapeless("sovereign_edge", 1), "cinderwake_greatsword", 1, "crownwire_filament", 1, "runic_keystone", 1, "warlord_heartstone", 4, "deepsworn_heartstone", 2, "refined_gold", 8)
			.station(Station.ALTAR).gate("slayer", "piglin:7").register();
	}

	private static void abyssalLongbow() {
		CustomItem.of("abyssal_longbow", "The Abyssal Longbow", ItemKind.BOW, Rarity.SOVEREIGN)
			.look(Look.of(Items.BOW).model("abyssal_longbow"))
			.stats(DAMAGE, 660, STRENGTH, 270, CRIT_CHANCE, 10, CRIT_DAMAGE, 80)
			.ability(Ability.of("Drowned Volley", Trigger.PASSIVE, "Fully charged arrows trail a black-water tether. On hit they open a 3s whirlpool of radius 3 that pulls in non-boss enemies and deals 50% of the arrow's damage every 0.5s.", Gear::onEvents))
			.ability(Ability.of("Leviathan's Rise", Trigger.SNEAK_RIGHT_CLICK, "After a 1s warning under the aimed enemy, a leviathan jaw erupts and snaps shut for 8x a full-charge arrow hit within 4 blocks.", Abyssal::rise).mana(140).cooldown(25))
			.lore("&7Something below is pulling the string.")
			.tier(5).source(Source.CRAFTED).sell(14_000_000).register();
		Costs.of(Recipe.shapeless("abyssal_longbow", 1), "galeshear_bow", 1, "drowned_lodestone", 1, "runic_keystone", 1, "abyssal_ink", 64, "deepsworn_heartstone", 2, "marshal_heartstone", 4, "wrack_pearl", 32)
			.station(Station.ALTAR).gate("slayer", "warden:6").register();
	}

	private static void ultraHpebm() {
		Beams.Spec spec = Beams.SPECS.get(Singularity.ID);
		CustomItem.of(Singularity.ID, "Ultra Overclocked HPEBM", ItemKind.STAFF, Rarity.SOVEREIGN)
			// Never a spyglass: a client draws one in use at the eye behind a scope, which would hide the beam pose.
			.look(Look.of(Items.BLAZE_ROD).model(Singularity.ID))
			.channelled()
			.stats(DAMAGE, 80, INTELLIGENCE, 700, ABILITY_DAMAGE, 25)
			.ability(Ability.of("Channel Beam", Trigger.RIGHT_CLICK, "Hold use to channel a beam " + spec.range() + " blocks long: " + Math.round(spec.tick()) + " base damage 5 times a second to the first enemy in line, "
				+ Math.round(spec.manaPerSecond()) + " mana and " + Math.round(spec.heatPerSecond()) + " Heat per second. Focus: +10% damage per second on the same target, up to +50%. 4 side prongs hit for 75%. "
				+ "Overheating starts Overclock for 6s: +50% damage, but you lose 3% max HP per second. Then a 4s lockout.", Beams::start))
			.ability(Ability.of("Singularity", Trigger.SNEAK_RIGHT_CLICK, "Fire a slow orb that travels 12 blocks over 2s, pulls in enemies within 8 blocks and collapses for 60x the beam's tick damage.", Singularity::fire).mana(300).cooldown(45))
			.lore("&7The warranty ended several explosions ago.")
			.tier(5).source(Source.CRAFTED).sell(17_000_000).register();
		Costs.of(Recipe.shapeless(Singularity.ID, 1), "hpebm_mk5", 1, "overclock_coil", 1, "runic_keystone", 1, "refined_redstone", 16, "refined_diamond", 4, "deepsworn_heartstone", 2, "riftwalker_heartstone", 2, "wyrm_cinder_heart", 16)
			.station(Station.ALTAR).gate("slayer", "warden:6").register();
	}
}
