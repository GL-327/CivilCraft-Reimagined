package com.civilcraft.skills;

import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.List;

/** The seven skills, with what each level gives and where its XP comes from. */
public enum Skill {
	COMBAT("Combat", 0xFF5555, StatMap.of(Stat.STRENGTH, 0.3, Stat.CRIT_CHANCE, 0.1, Stat.CRIT_DAMAGE, 0.4), 0, List.of(
		"Killing mobs: 8 to 80 by kind",
		"Higher mob tiers pay x1.5 up to x6",
		"Dangerous rings pay up to x2",
		"Bounty specimens, world bosses and Nemesis kills",
		"Reaching a collection tier")),
	MINING("Mining", 0xFFAA00, StatMap.of(Stat.DEFENSE, 0.6, Stat.MINING_FORTUNE, 1), 0, List.of(
		"Mining stone, ores and obsidian",
		"Ancient debris and emeralds pay the most",
		"Blocks you placed never pay",
		"Reaching a collection tier")),
	FARMING("Farming", 0x55FF55, StatMap.of(Stat.HEALTH, 1, Stat.FARMING_FORTUNE, 1), 0, List.of(
		"Harvesting fully grown crops",
		"Breeding animals",
		"Reaching a collection tier")),
	FORAGING("Foraging", 0x00AA00, StatMap.of(Stat.STRENGTH, 0.2, Stat.FORAGING_FORTUNE, 1), 0, List.of(
		"Chopping logs and stems",
		"Logs you placed never pay",
		"Reaching a collection tier")),
	FISHING("Fishing", 0x55FFFF, StatMap.of(Stat.HEALTH, 0.8, Stat.SEA_CREATURE_CHANCE, 0.1, Stat.FISHING_SPEED, 0.5), 0, List.of(
		"Every catch: 40, treasure 100",
		"Sea and lava creatures pay their own XP",
		"Reaching a collection tier")),
	ALCHEMY("Alchemy", 0xFF55FF, StatMap.of(Stat.INTELLIGENCE, 0.5), 1, List.of(
		"Taking brewed potions from a stand",
		"Effects, upgrades and splash pay more",
		"First brew of each kind each day pays double",
		"Reaching a collection tier")),
	ENCHANTING("Enchanting", 0xAA00FF, StatMap.of(Stat.INTELLIGENCE, 0.5, Stat.ABILITY_DAMAGE, 0.1), 0, List.of(
		"Enchanting at a table: 60 per level",
		"Applying enchanted books at an anvil",
		"Disenchanting at a grindstone",
		"Reaching a collection tier"));

	public final String id;
	public final String displayName;
	public final int color;
	/** Stats granted per level; fractions add up and show rounded down. */
	public final StatMap perLevel;
	/** Percent potion duration per level. */
	public final double potionDuration;
	public final List<String> sources;

	Skill(String displayName, int color, StatMap perLevel, double potionDuration, List<String> sources) {
		this.id = name().toLowerCase();
		this.displayName = displayName;
		this.color = color;
		this.perLevel = perLevel;
		this.potionDuration = potionDuration;
		this.sources = sources;
	}

	public static Skill byId(String id) {
		for (Skill skill : values()) {
			if (skill.id.equals(id)) {
				return skill;
			}
		}
		return null;
	}
}
