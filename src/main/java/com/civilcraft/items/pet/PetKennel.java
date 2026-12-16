package com.civilcraft.items.pet;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SKILL_WISDOM;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.items.pet.Pet.Perk;
import com.civilcraft.items.pet.Pet.StatRow;
import com.civilcraft.mobs.Family;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Stat;
import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The pets that are made at the Runic Altar, and what every pet costs there. MFLUX grew these from what the copies shed:
 * the time pets keep the cooldowns of your gear short, the family pets know one kind of mob and the copy pets know the
 * creatures of one copy. Their perks are {@link Boon}s, so the words in the menu come from the numbers that do the work.
 */
final class PetKennel {
	private static final String ALTAR = "Crafted at the Runic Altar";
	private static final float SIZE = 0.6f;

	private static final List<Pet> PETS = new ArrayList<>();
	private static final Map<String, Supplier<Object[]>> COSTS = new HashMap<>();

	static {
		cooldownPets();
		familyPets();
		copyPets();
		everydayPets();
		oldCosts();
	}

	private PetKennel() {
	}

	static List<Pet> pets() {
		return PETS;
	}

	/** The altar recipe of any pet as ids and totals for {@code Costs.of}, or null when it has none. */
	static Object @Nullable [] cost(String petId) {
		Supplier<Object[]> cost = COSTS.get(petId);
		return cost == null ? null : cost.get();
	}

	private static void cooldownPets() {
		pet("pet_tick_mouse", "Clockwork Mouse", Rarity.RARE, Items.CLOCK, "Cooldowns", Skill.ENCHANTING,
			rows(st(INTELLIGENCE, 30), st(SPEED, 6)), names("Tick", "Spring Wound", "Second Hand"),
			boons(Boon.cooldown(1), Boon.xp(4, Skill.ENCHANTING), Boon.cooldown(1)),
			cost("enchanted_redstone", 32, "enchanted_iron", 16, "sandglass_grain", 16, "feral_heart", 2));
		pet("pet_hourglass_beetle", "Hourglass Beetle", Rarity.RARE, Items.GLASS_BOTTLE, "Cooldowns", Skill.COMBAT,
			rows(st(DEFENSE, 30), st(HEALTH, 40)), names("Grains", "Turned Over", "Last Grain"),
			boons(Boon.cooldown(1), Boon.xp(4, Skill.COMBAT), Boon.cooldown(1)),
			cost("sandglass_grain", 32, "enchanted_gold", 16, "chitin_plate", 32, "feral_heart", 2));
		pet("pet_bellwether_lamb", "Bellwether Lamb", Rarity.RARE, Items.MUTTON, "Cooldowns", Skill.COMBAT,
			rows(st(HEALTH, 40), st(SPEED, 6)), names("Soft Chime", "Flock Sense", "Last Bell"),
			boons(Boon.cooldown(1), anyCoins(3), Boon.cooldown(1)),
			cost("enchanted_gold", 32, "frost_shard", 16, "spectral_dust", 16, "feral_heart", 2));
		pet("pet_pendulum_bat", "Pendulum Bat", Rarity.EPIC, Items.ECHO_SHARD, "Cooldowns", Skill.ENCHANTING,
			rows(st(INTELLIGENCE, 60), st(CRIT_CHANCE, 4)), names("Swing", "Dead Centre", "Full Arc"),
			boons(Boon.cooldown(1), Boon.cooldown(1), Boon.cooldown(2)),
			cost("phase_lens", 6, "enchanted_diamond", 8, "enchanted_redstone", 32, "void_sinew", 16, "feral_crystal", 16));
		pet("pet_sundial_cat", "Sundial Cat", Rarity.EPIC, Items.SPYGLASS, "Cooldowns", Skill.ENCHANTING,
			rows(st(HEALTH_REGEN, 20), st(INTELLIGENCE, 40)), names("Shadow Hand", "Noon", "Long Shadow"),
			boons(Boon.cooldown(1), Boon.xp(6, Skill.ENCHANTING), Boon.cooldown(2)),
			cost("gale_eye", 1, "enchanted_gold", 32, "enchanted_diamond", 8, "storm_core", 8, "ember_cinder", 32));
		pet("pet_metronome_heron", "Metronome Heron", Rarity.EPIC, Items.FEATHER, "Cooldowns", Skill.COMBAT,
			rows(st(SPEED, 12), st(CRIT_DAMAGE, 25)), names("Beat", "Steady Time", "Downbeat"),
			boons(Boon.cooldown(1), Boon.cooldown(1), Boon.cooldown(2)),
			cost("gale_eye", 2, "enchanted_iron", 64, "refined_iron", 1, "rime_crystal", 16, "feral_crystal", 16));
		pet("pet_orrery_moth", "Orrery Moth", Rarity.LEGENDARY, Items.ENDER_EYE, "Cooldowns", Skill.ENCHANTING,
			rows(st(INTELLIGENCE, 80), st(ABILITY_DAMAGE, 8), st(SKILL_WISDOM, 15)), names("Epicycle", "Alignment", "Transit"),
			boons(Boon.cooldown(2), Boon.cooldown(1), Boon.cooldown(2)),
			copyCost("91", 2, "refined_redstone", 1, "phase_lens", 8, "enchanted_ender_pearl", 32, "null_core", 1));
	}

	private static void familyPets() {
		family("pet_shroud_hound", "Shroud Hound", Rarity.EPIC, Items.ROTTEN_FLESH, Family.ZOMBIE, "zombies", 'A',
			names("Grave Nose", "Dig Up", "Mouthful"), rows(st(STRENGTH, 40), st(DEFENSE, 30)),
			cost("grave_silt", 64, "rot_tusk", 8, "enchanted_rotten_flesh", 64, "tainted_marrow", 32, "feral_crystal", 8));
		family("pet_silkstep_jumper", "Silkstep Jumper", Rarity.EPIC, Items.SPIDER_EYE, Family.SPIDER, "spiders", 'B',
			names("Eight Eyes", "Web Sense", "Pounce"), rows(st(CRIT_DAMAGE, 30), st(SPEED, 10)),
			cost("brood_silk", 64, "venom_gland", 8, "enchanted_string", 64, "chitin_plate", 32, "feral_crystal", 8));
		family("pet_rattle_magpie", "Rattle Magpie", Rarity.EPIC, Items.BONE_MEAL, Family.SKELETON, "skeletons", 'C',
			names("Shiny Things", "Hollow Laugh", "Pick Clean"), rows(st(CRIT_CHANCE, 6), st(CRIT_DAMAGE, 30)),
			cost("marrow_shard", 64, "marshal_insignia", 4, "enchanted_bone", 64, "spectral_dust", 32, "feral_crystal", 8));
		family("pet_gelatin_frog", "Gelatin Frog", Rarity.RARE, Items.SLIME_BALL, Family.SLIME, "slimes", 'D',
			names("Bounce Back", "Sticky Tongue", "Swallow"), rows(st(HEALTH, 50), st(STRENGTH, 20)),
			cost("mire_gel", 64, "bog_pearl", 8, "enchanted_slime_ball", 32, "frost_shard", 16));
		family("pet_veilstep_fox", "Veilstep Fox", Rarity.EPIC, Items.ENDER_PEARL, Family.ENDERMAN, "endermen", 'C',
			names("Look Away", "Slip Behind", "Fold"), rows(st(SPEED, 12), st(CRIT_DAMAGE, 30)),
			cost("null_dust", 64, "phase_lens", 4, "enchanted_ender_pearl", 32, "void_sinew", 16, "feral_crystal", 8));
		family("pet_tithe_boar", "Tithe Boar", Rarity.EPIC, Items.GOLD_INGOT, Family.PIGLIN, "piglins", 'B',
			names("Root Out", "Collect", "Tusk Tax"), rows(st(STRENGTH, 40), st(MAGIC_FIND, 10)),
			cost("gilt_scrap", 64, "warlord_seal", 4, "enchanted_gold", 32, "raider_steel", 16, "feral_crystal", 8));
		family("pet_hush_axolotl", "Hush Axolotl", Rarity.EPIC, Items.ECHO_SHARD, Family.WARDEN, "wardens", 'C',
			names("Softly", "Held Breath", "Deep Calm"), rows(st(HEALTH, 70), st(DEFENSE, 40)),
			cost("deep_residue", 64, "sculk_tendon", 8, "enchanted_obsidian", 32, "gloom_spore", 16, "feral_crystal", 8));
		family("pet_bramble_fawn", "Bramble Fawn", Rarity.RARE, Items.LEATHER, Family.BEAST, "beasts", 'D',
			names("Thorn Coat", "Know the Trail", "Antler Rush"), rows(st(HEALTH, 50), st(SPEED, 8)),
			cost("apex_fang", 32, "feral_essence", 64, "enchanted_oak", 32, "thorn_bloom", 8));
		family("pet_mourner_crow", "Mourner Crow", Rarity.EPIC, Items.PHANTOM_MEMBRANE, Family.UNDEAD, "the undead", 'A',
			names("Black Veil", "Wake Fee", "Last Word"), rows(st(CRIT_DAMAGE, 30), st(HEALTH_REGEN, 15)),
			cost("withered_heart", 4, "spectral_dust", 32, "enchanted_rotten_flesh", 32, "abyssal_ink", 8, "feral_crystal", 8));
		family("pet_tidepool_crab", "Tidepool Crab", Rarity.RARE, Items.NAUTILUS_SHELL, Family.AQUATIC, "sea creatures", 'A',
			names("Shell Up", "Pick the Pool", "Pincer"), rows(st(DEFENSE, 40), st(SEA_CREATURE_CHANCE, 3)),
			cost("abyssal_scale", 16, "enchanted_cod", 32, "brine_scale", 8, "wrack_pearl", 4));
		family("pet_ashwing_imp", "Ashwing Imp", Rarity.EPIC, Items.BLAZE_ROD, Family.NETHER, "nether mobs", 'B',
			names("Singed", "Cinder Purse", "Hot Streak"), rows(st(STRENGTH, 40), st(HEALTH, 50)),
			cost("ember_cinder", 64, "blast_core", 32, "scorch_glass", 8, "withered_heart", 2));
		family("pet_parley_parrot", "Parley Parrot", Rarity.RARE, Items.CROSSBOW, Family.ILLAGER, "illagers", 'C',
			names("Squawk", "Heard Everything", "Called Out"), rows(st(SPEED, 8), st(CRIT_CHANCE, 4)),
			cost("raider_steel", 32, "enchanted_gold", 16, "feral_essence", 64, "apex_fang", 8));
		family("pet_plated_ant", "Plated Ant", Rarity.RARE, Items.ARMADILLO_SCUTE, Family.ARTHROPOD, "arthropods", 'D',
			names("Carry More", "Crush", "Colony"), rows(st(DEFENSE, 40), st(STRENGTH, 20)),
			cost("chitin_plate", 64, "enchanted_iron", 16, "brood_silk", 16, "feral_essence", 64));
	}

	private static void copyPets() {
		copy("pet_mirror_terrier", "Mirror Terrier", Rarity.EPIC, Items.GLOW_ITEM_FRAME, "2", "twin_", "the Twin's creatures", names("Same Walk", "Better Behaved", "Wrong Side"),
			rows(st(STRENGTH, 30), st(HEALTH, 50)));
		copy("pet_left_hare", "Left-Handed Hare", Rarity.RARE, Items.RABBIT_FOOT, "3", "left_", "the Left Hand's creatures", names("Backwards", "Other Paw", "Ten Left Feet"),
			rows(st(SPEED, 10), st(CRIT_CHANCE, 4)));
		copy("pet_seedpod_wren", "Seedpod Wren", Rarity.RARE, Items.EGG, "4", "overgrowth_", "the Overgrowth's creatures", names("Hull", "Scatter", "Second Growth"),
			rows(st(HEALTH_REGEN, 15), st(FORAGING_FORTUNE, 30)));
		copy("pet_salt_gull", "Saltglass Gull", Rarity.EPIC, Items.PRISMARINE_SHARD, "16", "saltglass_", "Saltglass creatures", names("One Note", "Wind Reader", "Shatter Cry"),
			rows(st(INTELLIGENCE, 50), st(CRIT_DAMAGE, 25)));
		copy("pet_kiln_gecko", "Kiln Gecko", Rarity.EPIC, Items.BRICK, "23", "kilnworld_", "the Kiln's creatures", names("Fired", "Glaze", "Cone Ten"),
			rows(st(DEFENSE, 40), st(STRENGTH, 30)));
		copy("pet_cold_ember_fox", "Cold Ember Fox", Rarity.EPIC, Items.LAPIS_LAZULI, "52", "coldfire_", "Cold Fire creatures", names("Blue Tail", "Draught", "Cold Snap"),
			rows(st(CRIT_CHANCE, 6), st(SPEED, 10)));
		copy("pet_folio_skink", "Folio Skink", Rarity.RARE, Items.PAPER, "35", "paper_dunes_", "Paper Dunes creatures", names("Dog Ear", "Margin", "Redacted"),
			rows(st(SPEED, 8), st(MAGIC_FIND, 8)));
		copy("pet_sapwood_owlet", "Sapwood Owlet", Rarity.RARE, Items.STICK, "40", "bonewood_", "Bonewood creatures", names("Growth Ring", "Night Rounds", "Heartwood"),
			rows(st(FORAGING_FORTUNE, 30), st(DEFENSE, 30)));
		copy("pet_rustback_crab", "Rustback Crab", Rarity.EPIC, Items.IRON_NUGGET, "79", "rustsea_", "Rust Sea creatures", names("Flake", "Oxide", "Seized Joint"),
			rows(st(DEFENSE, 50), st(STRENGTH, 30)));
		copy("pet_slack_gull", "Slackwater Gull", Rarity.RARE, Items.COD, "27", "hangingsea_", "Hanging Sea creatures", names("Hold Fast", "Hover", "Dive"),
			rows(st(FISHING_SPEED, 25), st(HEALTH, 40)));
	}

	private static void everydayPets() {
		pet("pet_fleetfoot_hare", "Fleetfoot Hare", Rarity.RARE, Items.SUGAR, "Speed", Skill.COMBAT,
			rows(st(SPEED, 14), st(HEALTH, 30)), names("Quick Start", "Pocket Change", "Faster Still"),
			boons(Boon.xp(4, Skill.COMBAT), anyCoins(3), Boon.xp(6, Skill.COMBAT)),
			cost("enchanted_sugar_cane", 32, "enchanted_carrot", 32, "storm_core", 4, "feral_heart", 2));
		pet("pet_hearth_hedgehog", "Hearth Hedgehog", Rarity.RARE, Items.FLINT, "Regeneration", Skill.FARMING,
			rows(st(HEALTH_REGEN, 20), st(HEALTH, 40)), names("Curl Up", "Warm Meal", "Banked Fire"),
			boons(Boon.xp(4, Skill.FARMING), anyCoins(3), Boon.xp(6, Skill.FARMING)),
			cost("enchanted_pumpkin", 16, "enchanted_wheat", 32, "ember_cinder", 32, "feral_heart", 2));
		pet("pet_seam_badger", "Seam Badger", Rarity.EPIC, Items.IRON_PICKAXE, "Mining", Skill.MINING,
			rows(st(MINING_FORTUNE, 40), st(MINING_SPEED, 40)), names("Follow the Seam", "Tunnel Tax", "Motherlode"),
			boons(Boon.xp(4, Skill.MINING), anyCoins(4), Boon.xp(8, Skill.MINING)),
			cost("enchanted_diamond", 16, "enchanted_coal", 64, "enchanted_obsidian", 16, "feral_crystal", 16));
		pet("pet_fourleaf_rabbit", "Fourleaf Rabbit", Rarity.EPIC, Items.RABBIT_HIDE, "Luck", Skill.COMBAT,
			rows(st(MAGIC_FIND, 15), st(CRIT_CHANCE, 5)), names("Found One", "Lucky Break", "Clover Field"),
			boons(Boon.xp(4, Skill.COMBAT), anyCoins(4), Boon.xp(6, Skill.COMBAT)),
			cost("feral_crystal", 32, "enchanted_gold", 32, "enchanted_diamond", 8, "primal_ichor", 4, "feral_heart", 4));
		pet("pet_lectern_toad", "Lectern Toad", Rarity.EPIC, Items.ENCHANTED_BOOK, "Scholar", Skill.ENCHANTING,
			rows(st(SKILL_WISDOM, 20), st(INTELLIGENCE, 60)), names("Footnote", "Marginalia", "Citation"),
			boons(Boon.xp(4, Skill.ENCHANTING), Boon.xp(4, Skill.ALCHEMY), Boon.xp(6, Skill.ENCHANTING)),
			cost("enchanted_redstone", 64, "enchanted_diamond", 8, "enchanted_ender_pearl", 16, "spectral_dust", 32, "rift_shard", 4));
		pet("pet_granary_vole", "Granary Vole", Rarity.RARE, Items.WHEAT, "Farming", Skill.FARMING,
			rows(st(FARMING_FORTUNE, 35), st(HEALTH, 30)), names("Store Away", "Full Cellar", "Bumper Year"),
			boons(Boon.xp(4, Skill.FARMING), anyCoins(3), Boon.xp(8, Skill.FARMING)),
			cost("enchanted_wheat", 64, "enchanted_pumpkin", 32, "enchanted_sugar_cane", 32, "feral_heart", 2));
		pet("pet_heartwood_squirrel", "Heartwood Squirrel", Rarity.RARE, Items.APPLE, "Foraging", Skill.FORAGING,
			rows(st(FORAGING_FORTUNE, 35), st(STRENGTH, 15)), names("Cache", "Hollow Tree", "Mast Year"),
			boons(Boon.xp(4, Skill.FORAGING), anyCoins(3), Boon.xp(8, Skill.FORAGING)),
			cost("enchanted_oak", 64, "enchanted_spruce", 64, "thorn_bloom", 8, "feral_heart", 2));
		pet("pet_kingfisher", "Kingfisher", Rarity.RARE, Items.SALMON, "Fishing", Skill.FISHING,
			rows(st(FISHING_SPEED, 30), st(SEA_CREATURE_CHANCE, 2)), names("Perch", "Still Water", "Plunge"),
			boons(Boon.xp(4, Skill.FISHING), anyCoins(3), Boon.xp(8, Skill.FISHING)),
			cost("enchanted_cod", 64, "enchanted_salmon", 32, "frost_shard", 16, "wrack_pearl", 4));
	}

	private static void oldCosts() {
		COSTS.put("pet_burrow_mole", () -> new Object[] {"enchanted_iron", 32, "enchanted_coal", 64, "chitin_plate", 32, "feral_heart", 2});
		COSTS.put("pet_hivekeeper_bee", () -> new Object[] {"enchanted_wheat", 32, "enchanted_carrot", 32, "thorn_bloom", 8, "feral_heart", 2});
		COSTS.put("pet_barkwise_owl", () -> new Object[] {"enchanted_oak", 32, "enchanted_spruce", 32, "spectral_dust", 16, "feral_heart", 2});
		COSTS.put("pet_rivertail_otter", () -> new Object[] {"enchanted_cod", 32, "enchanted_salmon", 16, "brine_scale", 8, "feral_heart", 2});
		COSTS.put("pet_ember_newt", () -> new Object[] {"enchanted_slime_ball", 32, "magma_scale", 16, "molten_fin", 8, "ember_cinder", 32, "feral_crystal", 16});
		COSTS.put("pet_ashen_pup", () -> new Object[] {"grave_core", 1, "rot_tusk", 4, "enchanted_bone", 32, "apex_fang", 16, "feral_crystal", 8});
		COSTS.put("pet_omen_raven", () -> new Object[] {"withered_heart", 4, "spectral_dust", 32, "enchanted_ender_pearl", 16, "feral_crystal", 16});
		COSTS.put("pet_pebble_golem", () -> new Object[] {"colossus_heartrock", 1, "enchanted_cobblestone", 64, "enchanted_iron", 32, "raider_steel", 16});
		COSTS.put("pet_lantern_wisp", () -> new Object[] {"enchanted_redstone", 32, "enchanted_diamond", 8, "phase_lens", 4, "spectral_dust", 16, "rift_shard", 8});
		COSTS.put("pet_bramble_mantis", () -> new Object[] {"venom_gland", 4, "brood_silk", 32, "enchanted_string", 32, "apex_fang", 16});
		COSTS.put("pet_cinder_drakeling", () -> new Object[] {"wyrm_cinder_heart", 1, "ember_cinder", 64, "refined_gold", 1, "blast_core", 32, "primal_ichor", 4});
		COSTS.put("pet_caravan_tortoise", () -> new Object[] {"enchanted_gold", 16, "chitin_plate", 32, "hunt_token", 4, "feral_heart", 2});
	}

	/** A family pet: three boons from one of four shapes, all against one mob family. */
	private static void family(String id, String name, Rarity rarity, Item shown, Family family, String label, char shape, String[] names, StatRow[] stats,
		Supplier<Object[]> cost) {
		double k = rarity == Rarity.RARE ? 0.7 : 1;
		Boon[] boons = switch (shape) {
			case 'A' -> new Boon[] {Boon.defense(round(4 * k), family, label), Boon.find(round(8 * k), family, label), Boon.damage(round(8 * k), family, label)};
			case 'B' -> new Boon[] {Boon.damage(round(4 * k), family, label), Boon.coins(round(5 * k), family, label), Boon.find(round(12 * k), family, label)};
			case 'C' -> new Boon[] {Boon.loseTrack(14, family, label), Boon.damage(round(6 * k), family, label), Boon.defense(round(6 * k), family, label)};
			default -> new Boon[] {Boon.coins(round(4 * k), family, label), Boon.defense(round(4 * k), family, label), Boon.damage(round(10 * k), family, label)};
		};
		pet(id, name, rarity, shown, "Hunter of " + label, Skill.COMBAT, stats, names, boons, cost);
	}

	/** A copy pet: the same three boons, against the creatures whose type ids start with the copy's prefix. */
	private static void copy(String id, String name, Rarity rarity, Item shown, String number, String prefix, String label, String[] names, StatRow[] stats) {
		double k = rarity == Rarity.RARE ? 0.7 : 1;
		Boon[] boons = {Boon.defense(round(3 * k), prefix, label), Boon.find(round(6 * k), prefix, label), Boon.damage(round(8 * k), prefix, label)};
		pet(id, name, rarity, shown, "Copy " + number, Skill.COMBAT, stats, names, boons, copyCost(number, rarity == Rarity.RARE ? 0 : 1));
	}

	private static void pet(String id, String name, Rarity rarity, Item shown, String role, @Nullable Skill skill, StatRow[] stats, String[] names, Boon[] boons,
		Supplier<Object[]> cost) {
		Perk[] perks = new Perk[boons.length];
		for (int i = 0; i < perks.length; i++) {
			perks[i] = new Perk(names[i], boons[i].text());
		}
		PETS.add(new Pet(id, name, rarity, shown, SIZE, role, skill, stats, perks, Source.CRAFTED, ALTAR, boons));
		COSTS.put(id, cost);
	}

	private static Supplier<Object[]> cost(Object... idAndTotal) {
		return () -> idAndTotal;
	}

	/** The copy's own ore, then what the pet asks besides: ore of two ranks for a rare pet or three for an epic one. */
	private static Supplier<Object[]> copyCost(String number, int step, Object... more) {
		return () -> {
			Copy copy = Copies.byNumber(number);
			List<Object> out = new ArrayList<>();
			out.add(copy.ores().get(step == 0 ? 0 : 1).rawId());
			out.add(64);
			out.add(copy.ores().get(step == 0 ? 1 : 2).rawId());
			out.add(step == 0 ? 32 : 24);
			out.add(copy.ores().get(1).pureId());
			out.add(step == 0 ? 4 : 8);
			if (more.length == 0) {
				out.add("feral_heart");
				out.add(2);
			} else {
				out.addAll(List.of(more));
			}
			return out.toArray();
		};
	}

	private static Boon anyCoins(double percent) {
		return Boon.coins(percent, (Family) null, "mobs");
	}

	private static double round(double value) {
		return Math.max(1, Math.round(value));
	}

	private static StatRow st(Stat stat, int at100) {
		return new StatRow(stat, 1, (int) Math.max(1, Math.round(at100 * 0.25)), (int) Math.max(1, Math.round(at100 * 0.5)), at100, false);
	}

	private static StatRow[] rows(StatRow... rows) {
		return rows;
	}

	private static String[] names(String... names) {
		return names;
	}

	private static Boon[] boons(Boon... boons) {
		return boons;
	}
}
