package com.civilcraft.items.pet;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.items.pet.Pet.Perk;
import com.civilcraft.items.pet.Pet.StatRow;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The pets of the catalog, the first 12 found in the world and the rest made at the altar: stats at levels 1, 25, 50 and 100, perks at 25, 50 and 100. */
public final class PetTable {
	private static final List<Pet> ALL = new ArrayList<>();

	static {
		add("pet_burrow_mole", "Burrow Mole", Rarity.RARE, Items.ROOTED_DIRT, 0.6f, "Mining", Skill.MINING,
			new StatRow[] {row(MINING_FORTUNE, 1, 10, 20, 40), row(MINING_SPEED, 1, 10, 20, 40)},
			perks("Snout", "Turns toward the nearest ore within 6 blocks.", "Soft Paws", "Glimmers and Sonar pulses last 2 s longer.", "Deep Burrow", "+8% Mining XP."),
			Source.EVENT, "1 in 40,000 ores mined in ring II and beyond");
		add("pet_hivekeeper_bee", "Hivekeeper Bee", Rarity.RARE, Items.HONEYCOMB, 0.6f, "Farming", Skill.FARMING,
			new StatRow[] {row(FARMING_FORTUNE, 1, 10, 20, 40), row(SPEED, 1, 3, 5, 10)},
			perks("Pollen Trail", "+5% Farming XP.", "Busy Wings", "Every 500 crops, a bone meal pulse on a 3x3 of crops.", "Queen's Favour", "+15 Farming Fortune during the day."),
			Source.EVENT, "1 in 60,000 mature crops in Bloomtide, or 25 hunt tokens");
		add("pet_barkwise_owl", "Barkwise Owl", Rarity.RARE, Items.FEATHER, 0.6f, "Foraging", Skill.FORAGING,
			new StatRow[] {row(FORAGING_FORTUNE, 1, 10, 20, 40), row(STRENGTH, 1, 3, 5, 10)},
			perks("Night Eyes", "Night Vision while foraging.", "Talon Strip", "Fell breaks 4 more logs.", "Old Wood", "+8% Foraging XP."),
			Source.EVENT, "1 in 20,000 logs broken");
		add("pet_rivertail_otter", "Rivertail Otter", Rarity.RARE, Items.COD, 0.6f, "Fishing", Skill.FISHING,
			new StatRow[] {row(FISHING_SPEED, 1, 8, 15, 30), row(SEA_CREATURE_CHANCE, 1, 1, 2, 3)},
			perks("Keen Whiskers", "Bite warning 0.5 s earlier.", "Playful", "+5% sea creature damage.", "Riverborn", "+8% Fishing XP."),
			Source.FISHING, "0.5% from any sea creature");
		add("pet_ember_newt", "Ember Newt", Rarity.EPIC, Items.MAGMA_CREAM, 0.6f, "Lava fishing", Skill.FISHING,
			new StatRow[] {lava(SEA_CREATURE_CHANCE, 1, 2, 3, 5), row(HEALTH, 1, 10, 20, 40)},
			perks("Heat Skin", "Immune to fire ticks.", "Basking", "+10% lava creature damage.", "Molten Lungs", "Lava damage -20%."),
			Source.FISHING, "0.5% from any lava creature");
		add("pet_ashen_pup", "Ashen Pup", Rarity.EPIC, Items.BONE, 0.6f, "Melee", Skill.COMBAT,
			new StatRow[] {row(STRENGTH, 1, 10, 20, 40), row(CRIT_DAMAGE, 1, 8, 15, 30)},
			perks("Fetch the Scent", "Tiered mobs within 16 blocks glow when they appear.", "Pack Bite", "Every 10th hit deals 30% more.", "Loyal", "+5% melee damage."),
			Source.SLAYER, "Grave Tyrant: 0.4% tier 1, 1% tier 2");
		add("pet_omen_raven", "Omen Raven", Rarity.EPIC, Items.INK_SAC, 0.6f, "Loot", Skill.COMBAT,
			new StatRow[] {row(MAGIC_FIND, 1, 4, 8, 15), row(CRIT_CHANCE, 1, 1, 3, 5)},
			perks("Glint Eye", "Rare drops ping with a raven caw.", "Carrion", "+5% coins from mobs.", "Ill Omen", "+5% rare drop chance from bosses."),
			Source.BOSS, "Nemesis rank III and above, 5%");
		add("pet_pebble_golem", "Pebble Golem", Rarity.EPIC, Items.COBBLESTONE, 0.6f, "Tank", Skill.COMBAT,
			new StatRow[] {row(HEALTH, 1, 20, 40, 80), row(DEFENSE, 1, 10, 20, 40)},
			perks("Stone Skin", "-5% knockback taken.", "Shoulder Guard", "Absorbs one projectile every 10 s.", "Bedrock", "-5% damage taken."),
			Source.BOSS, "The Stone Colossus: 3% tier 1, 1% tier 2");
		add("pet_lantern_wisp", "Lantern Wisp", Rarity.EPIC, Items.SOUL_LANTERN, 0.6f, "Mage", Skill.ENCHANTING,
			new StatRow[] {row(INTELLIGENCE, 1, 20, 40, 80), row(ABILITY_DAMAGE, 1, 1, 3, 6)},
			perks("Glow", "You emit light.", "Spark", "Abilities cost 5% less mana.", "Will-o'-Ward", "+10% mana regeneration."),
			Source.EVENT, "Incursion tier IV-V guardian, 2%");
		add("pet_bramble_mantis", "Bramble Mantis", Rarity.EPIC, Items.EMERALD, 0.6f, "Crit", Skill.COMBAT,
			new StatRow[] {row(CRIT_CHANCE, 1, 2, 4, 8), row(CRIT_DAMAGE, 1, 10, 20, 40)},
			perks("Stalk", "+10% damage on your first hit to a mob.", "Twin Scythes", "+10 Attack Speed.", "Ambush", "Crits from behind deal 10% more."),
			Source.SLAYER, "Broodweaver tier 2, 1%");
		add("pet_cinder_drakeling", "Cinder Drakeling", Rarity.LEGENDARY, Items.DRAGON_HEAD, 0.35f, "Hybrid", Skill.COMBAT,
			new StatRow[] {row(STRENGTH, 1, 8, 15, 30), row(CRIT_DAMAGE, 1, 8, 15, 30), row(INTELLIGENCE, 1, 8, 15, 30)},
			perks("Ember Breath", "Immune to fire ticks.", "Wyrmling", "+10% damage to burning targets.", "Ashen Pride", "+5% damage to bosses."),
			Source.BOSS, "The Ashen Wyrm: 1.5% tier 1");
		add("pet_caravan_tortoise", "Caravan Tortoise", Rarity.RARE, Items.TURTLE_SCUTE, 0.6f, "Trade", null,
			new StatRow[] {row(HEALTH, 1, 10, 20, 40), row(DEFENSE, 1, 8, 15, 30)},
			perks("Steady", "Your caravan's carts take 10% less ambush damage.", "Packbeast", "+1 Trade Goods capacity per cart.", "Old Roads", "+5% caravan payout."),
			Source.EVENT, "40 hunt tokens, or a settlement reaching tier 4 (one per settlement)");
		ALL.addAll(PetKennel.pets());
	}

	private PetTable() {
	}

	public static List<Pet> all() {
		return ALL;
	}

	public static @Nullable Pet find(String id) {
		for (Pet pet : ALL) {
			if (pet.id().equals(id)) {
				return pet;
			}
		}
		return null;
	}

	private static StatRow row(Stat stat, int at1, int at25, int at50, int at100) {
		return new StatRow(stat, at1, at25, at50, at100, false);
	}

	private static StatRow lava(Stat stat, int at1, int at25, int at50, int at100) {
		return new StatRow(stat, at1, at25, at50, at100, true);
	}

	private static Perk[] perks(String... namesAndTexts) {
		Perk[] perks = new Perk[namesAndTexts.length / 2];
		for (int i = 0; i < perks.length; i++) {
			perks[i] = new Perk(namesAndTexts[2 * i], namesAndTexts[2 * i + 1]);
		}
		return perks;
	}

	private static void add(String id, String name, Rarity rarity, Item shown, float scale, String role, Skill skill, StatRow[] stats, Perk[] perks,
		Source source, String sourceText) {
		ALL.add(new Pet(id, name, rarity, shown, scale, role, skill, stats, perks, source, sourceText));
	}
}
