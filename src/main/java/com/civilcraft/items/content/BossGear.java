package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.signature.Galeshear;
import com.civilcraft.items.ability.signature.LivingStone;
import com.civilcraft.items.ability.signature.PrismBolt;
import com.civilcraft.items.ability.signature.Wyrmbreath;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** World boss gear (the Colossus Bulwark set, Galeshear Bow, Cinderwake Greatsword) and the incursion's Riftbinder Staff. */
final class BossGear {
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};

	private BossGear() {
	}

	static void register() {
		LivingStone.init();
		Galeshear.init();
		Wyrmbreath.init();
		PrismBolt.init();
		colossus();
		galeshear();
		cinderwake();
		riftbinder();
	}

	private static void colossus() {
		String[] ids = {"colossus_helmet", "colossus_chestplate", "colossus_leggings", "colossus_boots"};
		String[] names = {"Colossus Crown-Stone", "Colossus Bulwark", "Colossus Pillars", "Colossus Footings"};
		double[][] stats = {{123, 88, 6, 4}, {179, 128, 10, 6}, {146, 104, 8, 5}, {112, 80, 6, 5}};
		int[][] cost = {{4, 1, 16, 32}, {6, 1, 24, 48}, {5, 1, 20, 40}, {3, 1, 12, 24}};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.LEGENDARY)
				.look(Look.of(NETHERITE[i]).armor(ArmorLook.NETHERITE).trim("shaper", "iron").worn(LivingStone.SET))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], CRIT_DAMAGE, stats[i][3])
				.set(LivingStone.SET)
				.lore("&7Cut from the ridge after it sat back down.")
				.tier(3).source(Source.BOSS).sell(150_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "colossus_heartrock", cost[i][0], "refined_iron", cost[i][1], "enchanted_obsidian", cost[i][2], "enchanted_cobblestone", cost[i][3])
				.gate("collection", "obsidian:6").register();
		}
		ArmorSet.of(LivingStone.SET, "Colossus Bulwark")
			.bonus(Gear.FULL_SET, "Living Stone: standing still for 1s roots you in a shell of stone: +25% defense and no knockback, and allies within 6 blocks gain +10% defense. Moving breaks it.")
			.passive(Gear.FULL_SET, LivingStone::passive)
			.register();
	}

	private static void galeshear() {
		CustomItem.of("galeshear_bow", "Galeshear Bow", ItemKind.BOW, Rarity.LEGENDARY)
			.look(Look.of(Items.BOW).tint(0xCFF3FF).glint())
			.stats(DAMAGE, 260, STRENGTH, 100, CRIT_CHANCE, 5, CRIT_DAMAGE, 40, SPEED, 10)
			.ability(Ability.of("Tailwind", Trigger.PASSIVE, "Fully charged arrows turn up to 5 degrees per tick toward the nearest enemy in a 20 degree cone.", Gear::onEvents))
			.ability(Ability.of("Tailwind", Trigger.ON_KILL, "Kills give +20 speed for 4s.", Galeshear::rush))
			.ability(Ability.of("Cyclone Shot", Trigger.PASSIVE, "Every 5th fully charged shot launches a tornado that travels 12 blocks over 3s, pulls in non-boss enemies and deals 40% of the arrow's damage every 0.5s.", Gear::onEvents))
			.lore("&7The wind has opinions about where your arrows go.")
			.tier(3).source(Source.BOSS).sell(325_000).register();
		Costs.of(Recipe.shapeless("galeshear_bow", 1), "marshal_longbow", 1, "gale_eye", 12, "enchanted_string", 32, "enchanted_sugar_cane", 16)
			.station(Station.ALTAR).gate("collection", "string:6").register();
	}

	private static void cinderwake() {
		CustomItem.of("cinderwake_greatsword", "Cinderwake Greatsword", ItemKind.SWORD, Rarity.LEGENDARY)
			.look(Look.of(Items.NETHERITE_SWORD).model("cinderwake_greatsword"))
			.stats(DAMAGE, 450, STRENGTH, 180, CRIT_CHANCE, 5, CRIT_DAMAGE, 50)
			.ability(Ability.of("Wyrmbreath Arc", Trigger.RIGHT_CLICK, "A 120 degree cone of flame 6 blocks long for 2.5x weapon damage. The ground inside burns for 3s, dealing 10% of the hit every 0.5s.", Wyrmbreath::arc).mana(100).cooldown(10))
			.ability(Ability.of("Cinderwake", Trigger.PASSIVE, "+10% damage to burning targets.", Gear::onEvents))
			.lore("&7Still too hot to hold by the wrong end.")
			.tier(4).source(Source.BOSS).sell(1_400_000).register();
		Costs.of(Recipe.shapeless("cinderwake_greatsword", 1), "wyrm_cinder_heart", 12, "refined_gold", 2, "gilded_core", 6, "magma_scale", 128)
			.station(Station.ALTAR).gate("slayer", "piglin:5").register();
	}

	private static void riftbinder() {
		CustomItem.of("riftbinder_staff", "Riftbinder Staff", ItemKind.STAFF, Rarity.EPIC)
			.look(Look.of(Items.BLAZE_ROD).model("riftbinder_staff"))
			.stats(DAMAGE, 60, INTELLIGENCE, 170, ABILITY_DAMAGE, 5)
			.ability(Ability.of("Prism Bolt", Trigger.RIGHT_CLICK, "A six-coloured beam 20 blocks long hits the first enemy for 900 base ability damage and chains to 2 more within 5 blocks for 50%.", PrismBolt::cast).mana(45).cooldown(0.75))
			.ability(Ability.of("Rift Attuned", Trigger.PASSIVE, "+15% damage to incursion mobs and rift guardians.", Gear::onEvents))
			.lore("&7Six shards that will not stay apart.")
			.tier(2).source(Source.EVENT).sell(20_000).register();
		Costs.of(Recipe.shapeless("riftbinder_staff", 1), "rift_shard", 128, "rime_crystal", 2, "thorn_bloom", 2, "sandglass_grain", 2, "wrack_pearl", 2, "scorch_glass", 2, "gloom_spore", 2)
			.gate("collection", "rift_shard:4").register();
	}
}
