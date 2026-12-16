package com.civilcraft.items.content;

import com.civilcraft.core.death.DeathChoice;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import net.minecraft.world.item.Items;

/** The Restore Point: MFLUX kept a save of every field agent, and this talisman is the stub of yours. */
final class DeathGear {
	private DeathGear() {
	}

	static void register() {
		CustomItem.of(DeathChoice.TALISMAN, "Restore Point", ItemKind.RELIC, Rarity.LEGENDARY)
			.look(Look.of(Items.RECOVERY_COMPASS).glint())
			.lore("&7Carry it when you die to the world and you wake", "&7with everything, free. Then it needs",
				"&f3 h 33 min 33 s 33 ms &7to be ready again.", "&8It does nothing for a death at a player's hand.")
			.ability(Ability.of("Check", Trigger.RIGHT_CLICK, "Says when it is ready.", use -> {
				long left = DeathChoice.talismanLeft(use.player().getUUID());
				Txt.actionBar(use.player(), left == 0 ? "&dRestore Point ready" : "&7Ready in &f" + Txt.time(left / 1000));
				return false;
			}))
			.source(Source.CRAFTED).sell(250_000).register();
		Costs.of(Recipe.shapeless(DeathChoice.TALISMAN, 1), "minecraft:totem_of_undying", 1, "enchanted_gold", 16, "enchanted_diamond", 4,
			"enchanted_ender_pearl", 8, "minecraft:recovery_compass", 1).register();
		ItemTags.file("Field agent issue | Restore on failure", DeathChoice.TALISMAN);
	}
}
