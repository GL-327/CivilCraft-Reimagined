package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Items;

/** G1 gathering tools. */
final class Tools {
	private Tools() {
	}

	static void register() {
		CustomItem.of("deepcore_pickaxe", "Deepcore Pickaxe", ItemKind.PICKAXE, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_PICKAXE).tint(0x8FA3B8))
			.stats(MINING_SPEED, 100, MINING_FORTUNE, 25)
			.lore("&7Cuts through stone as if it", "&7had been asked politely.")
			.tier(1).source(Source.CRAFTED).sell(7_000).register();
		Recipe.shaped("deepcore_pickaxe", 1, "XXX", " S ", " S ")
			.with('X', "enchanted_iron", 2).with('S', "minecraft:stick", 8).register();
	}
}
