package com.civilcraft.items;

import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Classifies custom armour pieces by their build specialty so players can browse armour by role
 * (Brawling, Mage, Tank, Ranger, Mining, Farming, Foraging, Fishing).
 */
public enum ArmorSpecialty {
	BRAWLING("Brawling & Melee", Items.NETHERITE_SWORD, "Strength, crit and close-range combat"),
	MAGE("Mage & Arcane", Items.BLAZE_ROD, "Intelligence, mana and ability power"),
	TANK("Tank & Defense", Items.SHIELD, "High health, defense and survivability"),
	RANGER("Ranger & Mobility", Items.FEATHER, "Speed, archery, gliding and agility"),
	MINING("Mining", Items.IRON_PICKAXE, "Mining speed and mining fortune"),
	FARMING("Farming", Items.GOLDEN_HOE, "Farming fortune and crop harvest"),
	FORAGING("Foraging", Items.IRON_AXE, "Foraging fortune and timber work"),
	FISHING("Fishing", Items.FISHING_ROD, "Sea creature chance and fishing speed");

	public final String label;
	public final Item icon;
	public final String about;

	ArmorSpecialty(String label, Item icon, String about) {
		this.label = label;
		this.icon = icon;
		this.about = about;
	}

	/** Determines the primary specialty of a custom armour piece from its own stats, set bonuses and theme. */
	public static ArmorSpecialty of(CustomItem item) {
		StatMap total = new StatMap();
		total.addAll(item.stats());
		StringBuilder text = new StringBuilder(item.id()).append(' ').append(item.name()).append(' ');
		for (String line : item.lore()) {
			text.append(line).append(' ');
		}
		for (Ability ability : item.abilities()) {
			text.append(ability.name()).append(' ').append(ability.description()).append(' ');
		}
		if (item.set() != null) {
			ArmorSet set = Sets.find(item.set());
			if (set != null) {
				text.append(set.id()).append(' ').append(set.name()).append(' ');
				for (CustomItem piece : set.pieces()) {
					total.addAll(piece.stats());
				}
				for (ArmorSet.Bonus bonus : set.bonuses()) {
					total.addAll(bonus.stats(false));
					text.append(bonus.description(false)).append(' ');
				}
			}
		}
		String lower = text.toString().toLowerCase(Locale.ROOT);

		// Gathering specialties take priority whenever the piece/set carries dedicated gathering stats.
		double mining = total.get(Stat.MINING_FORTUNE) * 2.0 + total.get(Stat.MINING_SPEED);
		double farming = total.get(Stat.FARMING_FORTUNE) * 2.5;
		double foraging = total.get(Stat.FORAGING_FORTUNE) * 2.5;
		double fishing = total.get(Stat.SEA_CREATURE_CHANCE) * 10.0 + total.get(Stat.FISHING_SPEED) * 2.0;

		if (mining >= 10 || lower.contains("miner") || lower.contains("seamwarden") || lower.contains("quarry") || lower.contains("spelunk")) {
			if (mining >= farming && mining >= foraging && mining >= fishing) {
				return MINING;
			}
		}
		if (farming >= 10 || lower.contains("harvester") || lower.contains("farmer") || lower.contains("thatch") || lower.contains("crop") || lower.contains("grower")) {
			if (farming >= mining && farming >= foraging && farming >= fishing) {
				return FARMING;
			}
		}
		if (foraging >= 10 || lower.contains("canopy") || lower.contains("timber") || lower.contains("lumber") || lower.contains("forester") || lower.contains("bark")) {
			if (foraging >= mining && foraging >= farming && foraging >= fishing) {
				return FORAGING;
			}
		}
		if (fishing >= 10 || lower.contains("angler") || lower.contains("tideborn") || lower.contains("tidewater") || lower.contains("fisher") || lower.contains("sea creature")) {
			return FISHING;
		}

		// Combat & Mobility specialties scored from stats and thematic keywords.
		double brawling = total.get(Stat.STRENGTH) * 2.5 + total.get(Stat.CRIT_DAMAGE) * 1.5
			+ total.get(Stat.CRIT_CHANCE) * 4.0 + total.get(Stat.FEROCITY) * 4.0 + total.get(Stat.DAMAGE) * 2.0;
		double mage = total.get(Stat.INTELLIGENCE) * 1.6 + total.get(Stat.ABILITY_DAMAGE) * 6.0;
		double ranger = total.get(Stat.SPEED) * 3.0;
		if (lower.contains("bow") || lower.contains("arrow") || lower.contains("glide") || lower.contains("wing")
			|| lower.contains("hermes") || lower.contains("stride") || lower.contains("scout") || lower.contains("vane")) {
			ranger += 80;
		}
		if (lower.contains("mana") || lower.contains("arcane") || lower.contains("spell") || lower.contains("mage")
			|| lower.contains("crystal") || lower.contains("rift") && mage > 0) {
			mage += 50;
		}
		if (lower.contains("melee") || lower.contains("brawl") || lower.contains("berserk") || lower.contains("slayer")
			|| lower.contains("warlord") || lower.contains("striker") || lower.contains("fury")) {
			brawling += 40;
		}

		double maxOffensive = Math.max(brawling, Math.max(mage, ranger));
		// Pure Health / Defense sets (or tank-focused sets where defense dominates) go into Tank.
		double tank = total.get(Stat.HEALTH) * 0.25 + total.get(Stat.DEFENSE) * 0.55;
		if (lower.contains("redoubt") || lower.contains("bulwark") || lower.contains("sentinel") || lower.contains("bastion")
			|| lower.contains("ironbark") || lower.contains("guardian") || lower.contains("warden") || lower.contains("plate")) {
			tank += 60;
		}

		if (maxOffensive < 25 || (tank > maxOffensive * 1.35 && brawling < 60 && mage < 80 && ranger < 80)) {
			return TANK;
		}
		if (mage >= brawling && mage >= ranger) {
			return MAGE;
		}
		if (ranger >= brawling && ranger >= mage) {
			return RANGER;
		}
		return BRAWLING;
	}
}
