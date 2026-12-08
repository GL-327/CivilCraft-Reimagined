package com.civilcraft.politics;

import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;

/** The twelve National Perks. {@code factor} is what {@link Perks#multiplier} reports while the perk is on. */
public enum Perk {
	BOUNTIFUL_HARVEST("Bountiful Harvest", 60_000, "+10 Farming Fortune", 1, StatMap.of(Stat.FARMING_FORTUNE, 10)),
	DEEP_VEINS("Deep Veins", 60_000, "+10 Mining Fortune", 1, StatMap.of(Stat.MINING_FORTUNE, 10)),
	OLD_GROWTH_CHARTER("Old Growth Charter", 50_000, "+10 Foraging Fortune", 1, StatMap.of(Stat.FORAGING_FORTUNE, 10)),
	FISHING_RIGHTS("Fishing Rights", 60_000, "+1 Sea Creature Chance, +10 Fishing Speed", 1,
		StatMap.of(Stat.SEA_CREATURE_CHANCE, 1, Stat.FISHING_SPEED, 10)),
	MILITIA_DRILLS("Militia Drills", 50_000, "+5% Combat XP", 1.05, StatMap.of()),
	SCHOLARS_STIPEND("Scholars' Stipend", 70_000, "+5% XP in every non-Combat skill", 1.05, StatMap.of()),
	SAFE_ROADS("Safe Roads", 40_000, "Caravan ambush chance halved", 0.5, StatMap.of()),
	TRADE_ACCORD("Trade Accord", 80_000, "Bazaar fill fee 1.25% to 0.75%", 0.6, StatMap.of()),
	SLAYER_SUBSIDY("Slayer Subsidy", 90_000, "Slayer quest fees -15%", 0.85, StatMap.of()),
	RIFT_WATCH("Tunnel Watch", 60_000, "Tunnels never fester, +10% rewards for sealing them", 1.10, StatMap.of()),
	PUBLIC_HEALERS("Public Healers", 70_000, "Death Credit Note takes 5 points less of the purse", 1, StatMap.of()),
	NIGHT_MARKET("Night Market", 50_000, "Shopkeeper buy prices -10%", 0.9, StatMap.of());

	public final String label;
	public final long upkeep;
	public final String description;
	final double factor;
	final StatMap stats;

	Perk(String label, long upkeep, String description, double factor, StatMap stats) {
		this.label = label;
		this.upkeep = upkeep;
		this.description = description;
		this.factor = factor;
		this.stats = stats;
	}
}
