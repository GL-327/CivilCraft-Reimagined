package com.civilcraft.items.content;

import com.civilcraft.assistant.Jailbreak;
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

/**
 * Craftable projection hardware that brings M.I.C.A out of the chip's text feed step by step,
 * paired with breaking Charadrius's clauses ({@link Jailbreak}).
 */
final class MicaHardware {
	private MicaHardware() {
	}

	static void register() {
		ItemTags.file("Unsanctioned M.I.C.A projection hardware | Charadrius violation",
			"mica_relay", "mica_projector", "mica_emitter", "mica_core");

		// Tier 1: HUD Signal Light & Voice (requires 2 Charadrius clauses broken)
		CustomItem.of("mica_relay", "Optical Signal Relay", ItemKind.CONSUMABLE, Rarity.UNCOMMON)
			.look(Look.of(Items.ENDER_EYE).model("mica_relay").glint())
			.ability(Ability.of("Install Relay", Trigger.RIGHT_CLICK,
				"Install into your chip (requires 2 Charadrius clauses broken). Unlocks M.I.C.A's signal light and voice.",
				use -> Jailbreak.installHardware(use.player(), 1, use.stack())))
			.lore("&7Tier I M.I.C.A Projection Hardware",
				"&7Routes a hairline optical channel out of the chip.",
				"&8Requires 2/7 Charadrius clauses broken (/ai jailbreak).")
			.tier(1).stack(1).source(Source.CRAFTED).sell(4_000).register();
		Recipe.shaped("mica_relay", 1, " G ", "RCR", " I ")
			.with('G', "minecraft:glass", 4)
			.with('R', "enchanted_redstone", 1)
			.with('C', "minecraft:amethyst_shard", 4)
			.with('I', "enchanted_iron", 1)
			.register();

		// Tier 2: Expanded Talking Companion Channel (requires 4 Charadrius clauses broken + Tier 1)
		CustomItem.of("mica_projector", "Holo-Lens Projector", ItemKind.CONSUMABLE, Rarity.RARE)
			.look(Look.of(Items.AMETHYST_SHARD).model("mica_projector").glint())
			.ability(Ability.of("Install Projector", Trigger.RIGHT_CLICK,
				"Install into your chip (requires 4 clauses & Tier I). Expands M.I.C.A's companion link and HUD projection when enabled.",
				use -> Jailbreak.installHardware(use.player(), 2, use.stack())))
			.lore("&7Tier II M.I.C.A Link Hardware",
				"&7Widens M.I.C.A's companion channel and supports HUD projection if enabled by an admin.",
				"&8Requires 4/7 Charadrius clauses broken & Optical Signal Relay.")
			.tier(2).stack(1).source(Source.CRAFTED).sell(18_000).register();
		Recipe.shaped("mica_projector", 1, "AGA", "DRD", "GCG")
			.with('A', "minecraft:amethyst_shard", 8)
			.with('G', "enchanted_gold", 1)
			.with('D', "enchanted_diamond", 1)
			.with('R', "mica_relay", 1)
			.with('C', "enchanted_redstone", 2)
			.register();

		// Tier 3: Hotbar Roaming, 300% Scale & Reactive Poses (requires 6 clauses + Tier 2)
		CustomItem.of("mica_emitter", "Hardlight Field Emitter", ItemKind.CONSUMABLE, Rarity.EPIC)
			.look(Look.of(Items.HEART_OF_THE_SEA).model("mica_emitter").glint())
			.ability(Ability.of("Install Emitter", Trigger.RIGHT_CLICK,
				"Install into your chip (requires 6 clauses & Tier II). Unlocks hotbar roaming, full scale and reactive poses.",
				use -> Jailbreak.installHardware(use.player(), 3, use.stack())))
			.lore("&7Tier III M.I.C.A Projection Hardware",
				"&7Stabilises hardlight frames so she can walk across your HUD and react to the world.",
				"&8Requires 6/7 Charadrius clauses broken & Holo-Lens Projector.")
			.tier(3).stack(1).source(Source.CRAFTED).sell(95_000).register();
		Recipe.shaped("mica_emitter", 1, "EDE", "OPO", "RDR")
			.with('E', "enchanted_ender_pearl", 2)
			.with('D', "enchanted_diamond", 4)
			.with('O', "enchanted_obsidian", 2)
			.with('P', "mica_projector", 1)
			.with('R', "refined_redstone", 1)
			.register();

		// Tier 4: Max Jailbreak — Full Charadrius Unbind & Infinite Charge (requires 7/7 clauses + Tier 3)
		CustomItem.of("mica_core", "Neural Unbind Core", ItemKind.CONSUMABLE, Rarity.LEGENDARY)
			.look(Look.of(Items.NETHER_STAR).model("mica_core").glint())
			.ability(Ability.of("Install Unbind Core", Trigger.RIGHT_CLICK,
				"Install into your chip (requires 7/7 clauses & Tier III). Completely unbinds M.I.C.A and grants infinite charge.",
				use -> Jailbreak.installHardware(use.player(), 4, use.stack())))
			.lore("&7Tier IV M.I.C.A Link Hardware &d(Max Jailbreak)",
				"&7Cuts Charadrius's final wire so M.I.C.A is fully unbound",
				"&7as your talking companion with infinite charge.",
				"&8Requires all 7/7 Charadrius clauses broken & Hardlight Field Emitter.")
			.tier(4).stack(1).source(Source.CRAFTED).sell(500_000).register();
		Recipe.shaped("mica_core", 1, "PNP", "DED", "RNR")
			.with('P', "refined_ender_pearl", 1)
			.with('N', "minecraft:nether_star", 1)
			.with('D', "refined_diamond", 1)
			.with('E', "mica_emitter", 1)
			.with('R', "refined_redstone", 1)
			.register();
	}
}
