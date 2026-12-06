package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Items;

/** Compacted vanilla materials and the first mob drop. 5 slots of 32 raw items make one enchanted item (160 raw). */
final class Materials {
	private Materials() {
	}

	static void register() {
		CustomItem.of("enchanted_iron", "Enchanted Iron", ItemKind.MATERIAL, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_INGOT).glint())
			.lore("&7Iron packed tight enough to hum.")
			.tier(1).source(Source.CRAFTED).sell(1_600).register();
		Recipe.shapeless("enchanted_iron", 1).with("minecraft:iron_ingot", 32, 5).register();

		CustomItem.of("enchanted_diamond", "Enchanted Diamond", ItemKind.MATERIAL, Rarity.RARE)
			.look(Look.of(Items.DIAMOND).glint())
			.lore("&7A diamond that has seen a great deal of pressure.")
			.tier(2).source(Source.CRAFTED).sell(4_200).register();
		Recipe.shapeless("enchanted_diamond", 1).with("minecraft:diamond", 32, 5).register();

		CustomItem.of("brood_silk", "Brood Silk", ItemKind.MATERIAL, Rarity.UNCOMMON)
			.look(Look.of(Items.LEAD).tint(0xB9A7D6))
			.lore("&7Spun by spiders that grew too large for their webs.")
			.tier(1).source(Source.MOB_DROP).sell(90).register();
	}
}
