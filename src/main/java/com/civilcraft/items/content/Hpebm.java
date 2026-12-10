package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.INTELLIGENCE;

import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.signature.Beams;
import net.minecraft.world.item.Items;

/** The High-Power Electron Beam Mk1 to Mk5: channelled staffs whose beam, mana drain and Heat come from {@link Beams}. */
final class Hpebm {
	private Hpebm() {
	}

	static void register() {
		Beams.init();
		mk("hpebm_mk1", "HPEBM Mk1", Rarity.RARE, 1, 20, 80, 0, "orange", "A shoulder emitter that hums at the edge of control.", 43_000);
		mk("hpebm_mk2", "HPEBM Mk2", Rarity.EPIC, 2, 30, 160, 5, "yellow", "Pierces 1 extra target.", 175_000);
		mk("hpebm_mk3", "HPEBM Mk3", Rarity.LEGENDARY, 3, 40, 260, 10, "cyan", "Focus: +10% damage per second channelled on the same target, up to +50%.", 1_000_000);
		mk("hpebm_mk4", "HPEBM Mk4", Rarity.LEGENDARY, 4, 50, 420, 15, "white",
			"Focus. The beam splits where it lands into 2 prongs that hit up to 2 more enemies within 4 blocks for 50%.", 4_000_000);
		mk("hpebm_mk5", "HPEBM Mk5", Rarity.MYTHIC, 4, 60, 480, 20, "violet", "Focus. Prongs hit for 70%.", 4_100_000);

		Costs.of(Recipe.shapeless("hpebm_mk1", 1), "enchanted_redstone", 16, "enchanted_iron", 8, "enchanted_gold", 4, "enchanted_obsidian", 2)
			.gate("collection", "redstone:4").register();
		Costs.of(Recipe.shapeless("hpebm_mk2", 1), "hpebm_mk1", 1, "enchanted_redstone", 64, "enchanted_diamond", 8, "rift_shard", 64, "mire_core", 1)
			.station(Station.ALTAR).gate("collection", "redstone:5").register();
		Costs.of(Recipe.shapeless("hpebm_mk3", 1), "hpebm_mk2", 1, "refined_redstone", 1, "enchanted_diamond", 32, "null_core", 2, "colossus_heartrock", 4)
			.station(Station.ALTAR).gate("collection", "redstone:6").register();
		Costs.of(Recipe.shapeless("hpebm_mk4", 1), "hpebm_mk3", 1, "refined_redstone", 4, "refined_diamond", 1, "riftwalker_heartstone", 1, "wyrm_cinder_heart", 4)
			.station(Station.ALTAR).gate("collection", "redstone:7").register();
		Costs.of(Recipe.shapeless("hpebm_mk5", 1), "hpebm_mk4", 1, "refined_redstone", 8, "refined_gold", 2, "deepsworn_core", 2, "gale_eye", 12)
			.station(Station.ALTAR).gate("slayer", "warden:2").register();
	}

	private static void mk(String id, String name, Rarity rarity, int tier, double damage, double intelligence, double abilityDamage, String colour, String special, long cost) {
		Beams.Spec spec = Beams.SPECS.get(id);
		String beam = "Hold use to channel a " + colour + " beam " + spec.range() + " blocks long: " + Math.round(spec.tick()) + " base damage 5 times a second to the first enemy in line, "
			+ Math.round(spec.manaPerSecond()) + " mana and " + Math.round(spec.heatPerSecond()) + " Heat per second. Releasing cools 25 Heat per second; at 100 it overheats, vents and locks for 3s. " + special;
		CustomItem item = CustomItem.of(id, name, ItemKind.STAFF, rarity)
			// Never a spyglass: a client draws one in use at the eye behind a scope, which would hide the beam pose.
			.look(Look.of(Items.BLAZE_ROD).model(id))
			.channelled()
			.stats(DAMAGE, damage, INTELLIGENCE, intelligence, ABILITY_DAMAGE, abilityDamage)
			.ability(Ability.of("Channel Beam", Trigger.RIGHT_CLICK, beam, Beams::start))
			.lore("&7Do not point it at anything you want to keep.");
		if (id.equals("hpebm_mk5")) {
			item.ability(Ability.of("Vent", Trigger.SNEAK_RIGHT_CLICK, "Dump all Heat as a violet shockwave of radius 6 for 20x the tick damage times the Heat fraction.", Beams::vent).cooldown(20));
		}
		item.tier(tier).source(Source.CRAFTED).sell(cost / 4).register();
	}
}
