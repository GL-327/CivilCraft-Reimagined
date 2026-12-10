package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Items;

/** The two items of settlements: the stone that founds one, and what its citizens make. */
final class SettlementItems {
	private SettlementItems() {
	}

	static void register() {
		// A lodestone is a block item, which cannot be tinted, so the gold colour is left to the glint.
		CustomItem.of("settlement_cornerstone", "Settlement Cornerstone", ItemKind.STATION, Rarity.RARE)
			.look(Look.of(Items.LODESTONE).glint())
			.lore("&7Place it on open ground to found a settlement.",
				"&7At least 400 blocks from spawn and 300 from any other claim.",
				"&7Naming it costs a founding fee of 50,000 coins.")
			.tier(0).source(Source.SHOP).register();

		CustomItem.of("trade_goods", "Trade Goods", ItemKind.MATERIAL, Rarity.UNCOMMON)
			.look(Look.of(Items.BUNDLE).model("flat/trade_goods"))
			.lore("&7Made by the citizens of a settlement.", "&7A caravan carries them to market, where they become coins.")
			.tier(1).source(Source.EVENT).register();
	}
}
