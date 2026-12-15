package com.civilcraft.items.content;

import com.civilcraft.echest.BackpackDrops;
import com.civilcraft.economy.CreditNotes;
import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import net.minecraft.world.item.Items;

/** Items of the coin economy. */
final class EconomyItems {
	private EconomyItems() {
	}

	static void register() {
		CustomItem.of(CreditNotes.ID, "Credit Note", ItemKind.CONSUMABLE, Rarity.COMMON)
			.look(Look.of(Items.PAPER).tint(0xE8E0C0))
			.ability(Ability.of("Redeem", Trigger.RIGHT_CLICK, "Turn the note into coins in your purse.", CreditNotes::use))
			.stack(1)
			.source(Source.EVENT)
			.register();
		CustomItem.of(BackpackDrops.ID, "Dropped Backpack", ItemKind.CONSUMABLE, Rarity.COMMON)
			.look(Look.of(Items.LEATHER).model(BackpackDrops.ID))
			.ability(Ability.of("Loot", Trigger.RIGHT_CLICK, "Open it and take what is inside.", BackpackDrops::use))
			.stack(1)
			.source(Source.EVENT)
			.register();
	}
}
