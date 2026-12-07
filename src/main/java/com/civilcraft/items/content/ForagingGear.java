package com.civilcraft.items.content;

import static com.civilcraft.items.content.GatherArmor.v;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.ForageAbilities;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.content.GatherArmor.Piece;
import com.civilcraft.stats.Stat;
import net.minecraft.world.item.Items;

/** The foraging line: two axes and the Canopy set. */
final class ForagingGear {
	private static final Stat[] COLUMNS = {HEALTH, DEFENSE, FORAGING_FORTUNE, SPEED};

	private ForagingGear() {
	}

	static void register() {
		ForageAbilities.init();
		CustomItem.of("splitting_axe", "Splitting Axe", ItemKind.TOOL_AXE, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_AXE))
			.stats(FORAGING_FORTUNE, 25, MINING_SPEED, 40)
			.ability(Ability.of("Fell", Trigger.PASSIVE, "Breaking a log breaks up to 12 connected logs of the same type.", Gear::onEvents).cooldown(2))
			.lore("&7One good swing and the trunk comes apart.")
			.tier(1).source(Source.CRAFTED).sell(3_500).register();
		Costs.of(Recipe.shapeless("splitting_axe", 1), "enchanted_oak", 3, "enchanted_iron", 1, "minecraft:stick", 2)
			.gate("collection", "oak:3").register();

		CustomItem.of("timberfall_axe", "Timberfall Axe", ItemKind.TOOL_AXE, Rarity.RARE)
			.look(Look.of(Items.DIAMOND_AXE).glint())
			.stats(FORAGING_FORTUNE, 65, MINING_SPEED, 100)
			.ability(Ability.of("Fell", Trigger.PASSIVE, "Breaking a log breaks up to 48 connected logs. The felled tree's leaves decay at once and a sapling from the drops is replanted on the stump.",
				Gear::onEvents).cooldown(1))
			.ability(Ability.of("Timber!", Trigger.RIGHT_CLICK, "Hurl the axe in an arc up to 16 blocks. The first log it hits fells that whole tree. The axe returns.",
				ForageAbilities::timber).mana(30).cooldown(20))
			.lore("&7Timber is a verdict, not a warning.")
			.tier(2).source(Source.CRAFTED).sell(23_000).register();
		Costs.of(Recipe.shapeless("timberfall_axe", 1), "splitting_axe", 1, "enchanted_spruce", 12, "enchanted_oak", 12, "enchanted_iron", 4)
			.gate("collection", "spruce:5").register();

		GatherArmor.register("canopy", Rarity.RARE, 2, 50_000, COLUMNS, GatherArmor.looks(GatherArmor.LEATHER, 0x4C7A2C, "wayfinder", "emerald"), "&7Woven from what the forest let go.", "dark_oak:5",
			new Piece("canopy_helmet", "Canopy Hood", v(24, 17, 20, 4), new Object[] {"enchanted_oak", 12, "enchanted_spruce", 12, "enchanted_string", 4}),
			new Piece("canopy_chestplate", "Canopy Jerkin", v(35, 26, 29, 6), new Object[] {"enchanted_oak", 20, "enchanted_spruce", 20, "enchanted_string", 6}),
			new Piece("canopy_leggings", "Canopy Leggings", v(29, 21, 23, 6), new Object[] {"enchanted_oak", 16, "enchanted_spruce", 16, "enchanted_string", 5}),
			new Piece("canopy_boots", "Canopy Boots", v(22, 16, 18, 4), new Object[] {"enchanted_oak", 10, "enchanted_spruce", 10, "enchanted_string", 4}));
		ArmorSet.of("canopy", "Canopy")
			.bonus(Gear.FULL_SET, "Canopy Stride: within 6 blocks of any log +30 Speed and a pair of leaf wings on your back. Every 80 logs broken: Sap Rush, +150 Mining Speed for 10s.")
			.passive(Gear.FULL_SET, ForageAbilities::canopy)
			.register();
	}
}
