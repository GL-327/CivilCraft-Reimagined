package com.civilcraft.research;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The shared Foundation Trunk and the 8 Specialization Branches that bloom out of the Specialization Split.
 */
public enum ResearchBranch {
	TRUNK("trunk", "Foundation Spine", "&f", Items.CRAFTING_TABLE, Items.STAINED_GLASS_PANE.white(),
		"Core salvage, pattern pressing and compaction that open every branch"),
	MINING("mining", "Mining & Metallurgy", "&6", Items.IRON_PICKAXE, Items.STAINED_GLASS_PANE.orange(),
		"Pickaxes, mining armor, refined alloys, deep drills and Mining Minions"),
	COMBAT("combat", "Combat & Slayers", "&c", Items.IRON_SWORD, Items.STAINED_GLASS_PANE.red(),
		"Weapons, spears, brawler/tank armor, Mob Spawners, Slayer and Boss gear"),
	FARMING("farming", "Farming & Forestry", "&a", Items.GOLDEN_HOE, Items.STAINED_GLASS_PANE.lime(),
		"Hoes, axes, farming/foraging armor, seasonal gear and Harvest Minions"),
	ARCANA("arcana", "Enchanting & Arcana", "&d", Items.ENCHANTING_TABLE, Items.STAINED_GLASS_PANE.magenta(),
		"Staves, mage sets, custom enchant books, Relics, Rift and M.I.C.A tech"),
	FISHING("fishing", "Fishing & Tides", "&b", Items.FISHING_ROD, Items.STAINED_GLASS_PANE.lightBlue(),
		"Fishing rods, aquatic/thermal armor, Tidewater gear and Fishing Minions"),
	EXPLORATION("exploration", "Exploration & Mobility", "&e", Items.FEATHER, Items.STAINED_GLASS_PANE.yellow(),
		"Grapples, gliders, speed gear, settlements, trade tools and mobility pets"),
	RIFT("rift", "Tunnel Salvage", "&5", Items.AMETHYST_SHARD, Items.STAINED_GLASS_PANE.purple(),
		"What the waves of a tunnel leave behind, and the wrong-shaped gear and lost property built from it"),
	COPIES("copies", "The Copies", "&3", Items.ENDER_EYE, Items.STAINED_GLASS_PANE.cyan(),
		"Mending tunnels for less, finding them on the map and building with what each copy holds");

	public final String id;
	public final String title;
	public final String color;
	public final Item icon;
	public final Item conduitPane;
	public final String summary;

	ResearchBranch(String id, String title, String color, Item icon, Item conduitPane, String summary) {
		this.id = id;
		this.title = title;
		this.color = color;
		this.icon = icon;
		this.conduitPane = conduitPane;
		this.summary = summary;
	}

	public boolean isSpecialization() {
		return this != TRUNK;
	}
}
