package com.civilcraft.settlement;

import org.jspecify.annotations.Nullable;

/**
 * What a citizen does, by the workstation they stand at. The perk is what each citizen adds for the whole settlement,
 * up to a cap; the settlement's other systems ask {@link Perks} for the total.
 */
public enum Job {
	FARMER("minecraft:composter", "Farmer", 5, 20, "crops in the claim grow %d%% faster"),
	SMITH("minecraft:smithing_table", "Smith", 5, 20, "Reforge Anvil fees in town %d%% lower"),
	APOTHECARY("minecraft:brewing_stand", "Apothecary", 10, 30, "potions brewed in the claim last %d%% longer"),
	SCRIBE("minecraft:lectern", "Scribe", 2, 10, "custom enchant anvil fees in the claim %d%% lower"),
	CARTOGRAPHER("minecraft:cartography_table", "Cartographer", 5, 15, "caravan payouts %d%% higher"),
	FISHER("minecraft:barrel", "Fisher", 2, 10, "+%d Fishing Speed for members in the claim"),
	SMELTER("minecraft:blast_furnace", "Smelter", 10, 30, "furnaces in the claim smelt %d%% faster"),
	COOK("minecraft:smoker", "Cook", 10, 30, "food eaten in the claim gives %d%% more saturation"),
	MASON("minecraft:stonecutter", "Mason", 1, 5, "%d%% more appeal"),
	FLETCHER("minecraft:fletching_table", "Fletcher", 10, 30, "%d%% chance arrows are not used up in the claim"),
	WEAVER("minecraft:loom", "Weaver", 5, 15, "%d%% more Trade Goods"),
	ARMORER("minecraft:grindstone", "Armorer", 5, 15, "+%d Defense for members in the claim");

	public final String block;
	public final String label;
	public final int perCitizen;
	public final int cap;
	private final String perk;

	Job(String block, String label, int perCitizen, int cap, String perk) {
		this.block = block;
		this.label = label;
		this.perCitizen = perCitizen;
		this.cap = cap;
		this.perk = perk;
	}

	public static @Nullable Job at(String block) {
		for (Job job : values()) {
			if (job.block.equals(block)) {
				return job;
			}
		}
		return null;
	}

	/** The total perk of this many citizens with this job. */
	public int total(long citizens) {
		return (int) Math.min(cap, citizens * perCitizen);
	}

	public String perkText(int total) {
		return perk.formatted(total);
	}
}
