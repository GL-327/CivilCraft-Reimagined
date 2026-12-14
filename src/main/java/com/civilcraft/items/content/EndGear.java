package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.end.EndAbilities;
import com.civilcraft.world.end.End;
import com.civilcraft.world.end.EndMobs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The End batch: what comes off the things that live out there and what the anchors are built from, and the armour, weapons
 * and supplies made of it. Chorusgrown is for moving and living off kills, Voidcaller is for reading the void and Plugwarden is
 * for holding the line against it. Anchorsteel, worked from bolts and pith, is the metal of all three.
 */
final class EndGear {
	private static final ItemKind[] KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAMES = {"Hood", "Vest", "Leggings", "Boots"};
	private static final String[] HEAVY_NAMES = {"Helm", "Cuirass", "Greaves", "Boots"};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private EndGear() {
	}

	static void register() {
		EndAbilities.init();
		materials();
		armour();
		weapons();
		tools();
		relics();
		supplies();
		ItemTags.file("Unpoured survey | Recovered matter", "hollow_shard", "chorus_pith", "anchor_bolt", "seam_glass", "wrights_nail", "plug_scale", "plug_heart");
		ItemTags.file("Unpoured survey | Field-fabricated plate", End.CHORUSGROWN, End.VOIDCALLER, End.PLUGWARDEN, "anchorsteel");
		ItemTags.file("Unpoured survey | Field-fabricated arms", "chorus_thorn", "hollow_lantern", "anchor_pike", "anchor_maul", "seal_breaker", "seamfinders_pick");
		ItemTags.file("Unpoured survey | Carried kit", End.TETHER, EndAbilities.SEAL, "tether_flask", "wrights_summons");
	}

	private static void materials() {
		material("hollow_shard", "Hollow Shard", Rarity.UNCOMMON, Items.AMETHYST_SHARD, 60, "&7A piece of nothing with an edge. It is cold on one side only.");
		material("chorus_pith", "Chorus Pith", Rarity.UNCOMMON, Items.POPPED_CHORUS_FRUIT, 45, "&7The dry core of a chorus stalk. It springs back.");
		material("anchor_bolt", "Anchor Bolt", Rarity.RARE, Items.IRON_NUGGET, 220, "&7What a shulker holds its shell shut with. It does not rust and it does not move.");
		material("seam_glass", "Seam Glass", Rarity.RARE, Items.PRISMARINE_SHARD, 500, "&7End stone fused where the pour ran thin. You can see the far side of things through it.");
		material("wrights_nail", "Wright's Nail", Rarity.EPIC, Items.IRON_INGOT, 4_000, "&7The Voidwright built platforms with these. Every one points at the next.");
		material("plug_scale", "Plug Scale", Rarity.EPIC, Items.DRAGON_BREATH, 7_500, "&7Off the lid itself. It is warm and it hums when the anchors are near.");
		material("plug_heart", "Plug Heart", Rarity.LEGENDARY, Items.NETHER_STAR, 40_000, "&7What the Plug was built round. It is still holding something shut.");
		material("anchorsteel", "Anchorsteel", Rarity.RARE, Items.NETHERITE_SCRAP, 900, "&7Bolts and pith worked together. It bends once and then it holds.");
		Costs.of(Recipe.shapeless("anchorsteel", 1), "anchor_bolt", 4, "chorus_pith", 8, "hollow_shard", 2).register();
	}

	private static void material(String id, String name, Rarity rarity, Item base, long sell, String lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity).look(Look.of(base).model(id)).lore(lore)
			.source(id.equals("anchorsteel") ? Source.CRAFTED : Source.MOB_DROP).tier(id.equals("anchorsteel") ? 4 : 3).sell(sell).register();
	}

	private static void armour() {
		pieces(End.CHORUSGROWN, "Chorusgrown", 0x8A5AA0, "&7Plum and cream cloth that grows back where it is cut.", false,
			new int[][] {{140, 80}, {220, 125}, {185, 105}, {120, 70}}, new Object[][] {{SPEED, 8, CRIT_CHANCE, 5}, {SPEED, 12, CRIT_CHANCE, 8}, {SPEED, 10, CRIT_CHANCE, 6}, {SPEED, 14, CRIT_CHANCE, 4}},
			"chorus_pith", new int[] {24, 40, 32, 20}, "hollow_shard", new int[] {4, 6, 5, 3}, new int[] {2, 3, 3, 2}, (i, item) -> i != 1 ? item
				: item.ability(Ability.of("Sprout", Trigger.ON_KILL, "With the whole set worn, a kill heals 6% of your health and gives +25 Speed for 5 s.", EndAbilities::sprout)));
		ArmorSet.of(End.CHORUSGROWN, "Chorusgrown")
			.bonus(2, "+15 Speed. Thinning builds a little slower.", SPEED, 15)
			.bonus(4, "Sprout: your kills feed you. See the Vest.", CRIT_DAMAGE, 45)
			.register();

		pieces(End.VOIDCALLER, "Voidcaller", 0x2E2A5A, "&7Dark cloth with a thread of lilac light that leans toward open space.", false,
			new int[][] {{120, 65}, {185, 100}, {155, 85}, {100, 55}}, new Object[][] {{INTELLIGENCE, 130}, {INTELLIGENCE, 200}, {INTELLIGENCE, 165}, {INTELLIGENCE, 105}},
			"hollow_shard", new int[] {10, 16, 13, 8}, "seam_glass", new int[] {2, 4, 3, 2}, new int[] {8, 12, 10, 6}, (i, item) -> item);
		ArmorSet.of(End.VOIDCALLER, "Voidcaller")
			.bonus(2, "+10% ability damage. Thinning builds a little slower.", ABILITY_DAMAGE, 10)
			.bonus(4, "Hollow Weave: in the End your mana comes back and you gain +120 Intelligence.", ABILITY_DAMAGE, 20)
			.passive(4, EndAbilities::hollowWeave)
			.register();

		pieces(End.PLUGWARDEN, "Plugwarden", 0x5A3A7A, "&7Violet plate with a dark seam down the middle. It is warm.", true,
			new int[][] {{190, 140}, {300, 215}, {250, 180}, {165, 120}}, new Object[][] {{STRENGTH, 25}, {STRENGTH, 40}, {STRENGTH, 32}, {STRENGTH, 22}},
			"plug_scale", new int[] {4, 6, 5, 3}, "anchorsteel", new int[] {6, 10, 8, 5}, new int[] {4, 6, 5, 3}, (i, item) -> item);
		ArmorSet.of(End.PLUGWARDEN, "Plugwarden")
			.bonus(2, "Thinning builds a good deal slower.", DEFENSE, 30)
			.bonus(4, "Held Fast: thinning cannot build on you. In the End you gain +150 Defense.", DEFENSE, 60)
			.passive(4, EndAbilities::heldFast)
			.register();
	}

	/**
	 * The four pieces of a set. Each piece takes its share of {@code bulk}, of {@code second} and of the vanilla-or-custom
	 * {@code third} item, by the counts in the arrays.
	 */
	private static void pieces(String set, String name, int colour, String lore, boolean heavy, int[][] base, Object[][] extra, String bulk, int[] bulkCounts,
			String second, int[] secondCounts, int[] thirdCounts, java.util.function.BiFunction<Integer, CustomItem, CustomItem> finish) {
		String third = set.equals(End.PLUGWARDEN) ? "anchor_bolt" : set.equals(End.CHORUSGROWN) ? "anchorsteel" : "chorus_pith";
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECES[i];
			Object[] stats = new Object[4 + extra[i].length];
			stats[0] = HEALTH;
			stats[1] = base[i][0];
			stats[2] = DEFENSE;
			stats[3] = base[i][1];
			System.arraycopy(extra[i], 0, stats, 4, extra[i].length);
			finish.apply(i, CustomItem.of(id, name + " " + (heavy ? HEAVY_NAMES[i] : PIECE_NAMES[i]), KINDS[i], Rarity.EPIC)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, colour).worn(set).model(id))
				.stats(stats)
				.set(set)
				.lore(lore)
				.tier(heavy ? 5 : 4).source(Source.CRAFTED).sell(heavy ? 40_000 : 18_000)).register();
			Costs.of(Recipe.shapeless(id, 1), bulk, bulkCounts[i], second, secondCounts[i], third, thirdCounts[i]).register();
		}
	}

	private static void weapons() {
		CustomItem.of("chorus_thorn", "Chorus Thorn", ItemKind.DAGGER, Rarity.EPIC)
			.look(Look.of(Items.DIAMOND_SWORD).model("chorus_thorn"))
			.stats(DAMAGE, 150, STRENGTH, 70, CRIT_CHANCE, 22, SPEED, 12)
			.ability(Ability.of("Bloom Step", Trigger.RIGHT_CLICK, "Steps you to where you look, up to 10 blocks off. A bloom is left where you stood and goes off a moment later for 60% of an ability hit.",
				EndAbilities::bloomStep).mana(40).cooldown(6))
			.lore("&7Curved like a stalk that bent toward you. It grows a little if you leave it.")
			.tier(4).source(Source.CRAFTED).sell(26_000).register();
		Costs.of(Recipe.shapeless("chorus_thorn", 1), "chorus_pith", 24, "hollow_shard", 12, "anchorsteel", 2, "minecraft:ender_pearl", 4).register();

		CustomItem.of("hollow_lantern", "Hollow Lantern", ItemKind.STAFF, Rarity.EPIC)
			.look(Look.of(Items.BLAZE_ROD).model("hollow_lantern"))
			.stats(DAMAGE, 100, INTELLIGENCE, 260, ABILITY_DAMAGE, 30)
			.ability(Ability.of("Pull Down", Trigger.RIGHT_CLICK, "The ground where you look, up to 16 blocks off, opens. Everything near the middle falls toward it and is Gapped for 5 s.",
				EndAbilities::pullDown).mana(70).cooldown(7))
			.lore("&7A cage of anchor bolts round a light that is not there. It is lit anyway.")
			.tier(4).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless("hollow_lantern", 1), "hollow_shard", 32, "seam_glass", 4, "anchorsteel", 3, "minecraft:end_rod", 8).register();

		CustomItem.of("anchor_pike", "Anchor Pike", ItemKind.SPEAR, Rarity.EPIC)
			.look(Look.of(Items.IRON_SWORD).model("anchor_pike"))
			.stats(DAMAGE, 170, STRENGTH, 85, FEROCITY, 25)
			.ability(Ability.of("Pin", Trigger.ON_HIT, "Holds the target where it stands for 1.5 s. Bosses are only slowed.", EndAbilities::pin))
			.lore("&7A shulker's bolt on a long haft. What it goes into stays put.")
			.tier(4).source(Source.CRAFTED).sell(24_000).register();
		Costs.of(Recipe.shapeless("anchor_pike", 1), "anchor_bolt", 24, "anchorsteel", 4, "chorus_pith", 16, "minecraft:end_rod", 2).register();

		CustomItem.of("anchor_maul", "Anchor Maul", ItemKind.AXE, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_AXE).model("anchor_maul"))
			.stats(DAMAGE, 250, STRENGTH, 115)
			.attackSpeed(0.8)
			.ability(Ability.of("Drop Anchor", Trigger.RIGHT_CLICK, "A slam that drags everything within 5 blocks toward you and holds it for 2 s. Bosses are slowed instead.",
				EndAbilities::dropAnchor).mana(70).cooldown(9))
			.lore("&7A purpur block on a haft of bolts. It is a good deal heavier than it looks.")
			.tier(4).source(Source.CRAFTED).sell(28_000).register();
		Costs.of(Recipe.shapeless("anchor_maul", 1), "anchor_bolt", 32, "anchorsteel", 6, "seam_glass", 4, "minecraft:purpur_block", 32).register();

		CustomItem.of("seal_breaker", "Seal Breaker", ItemKind.SWORD, Rarity.LEGENDARY)
			.look(Look.of(Items.NETHERITE_SWORD).model("seal_breaker"))
			.stats(DAMAGE, 330, STRENGTH, 160, CRIT_DAMAGE, 70, FEROCITY, 15)
			.attackSpeed(0.9)
			.ability(Ability.of("Unseam", Trigger.RIGHT_CLICK, "A wide cut for 220% of a hit. Everything it touches is Gapped for 5 s and takes 15% more from everyone.",
				EndAbilities::unseam).mana(65).cooldown(5))
			.lore("&7A blade that is mostly a gap with an edge on it.")
			.tier(5).source(Source.CRAFTED).sell(120_000).register();
		Costs.of(Recipe.shapeless("seal_breaker", 1), "plug_scale", 12, "plug_heart", 1, "anchorsteel", 10, "wrights_nail", 4).register();
	}

	private static void tools() {
		CustomItem.of("seamfinders_pick", "Seamfinder's Pick", ItemKind.PICKAXE, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_PICKAXE).model("seamfinders_pick"))
			.stats(MINING_SPEED, 300, MINING_FORTUNE, 120)
			.ability(Ability.of("Edge Sense", Trigger.PASSIVE, "+100 Mining Fortune while you hold it in the End.", EndAbilities::edgeSense))
			.lore("&7Glass-tipped. It rings when the stone is thin.")
			.tier(4).source(Source.CRAFTED).sell(22_000).register();
		Costs.of(Recipe.shapeless("seamfinders_pick", 1), "seam_glass", 6, "anchorsteel", 4, "hollow_shard", 16, "minecraft:stick", 2).register();
	}

	private static void relics() {
		relic(End.TETHER, "Tether Line", Rarity.RARE, Items.LEAD, 6_000, "&7A cord with a hook at each end and nothing to hook. Thinning builds 30% slower and the End's hazards hit a quarter softer.",
			new Object[] {HEALTH, 50}, 4, "chorus_pith", 24, "anchorsteel", 2, "minecraft:end_rod", 8);
		relic(EndAbilities.SEAL, "Plug Seal", Rarity.EPIC, Items.HEART_OF_THE_SEA, 30_000, "&7A disc of scale with the lid's own mark on it. You hit the Plug and the Voidwright 12% harder.",
			new Object[] {STRENGTH, 30, MAGIC_FIND, 10}, 5, "plug_scale", 6, "anchorsteel", 4, "wrights_nail", 2);
	}

	private static void relic(String id, String name, Rarity rarity, Item base, long sell, String lore, Object[] stats, int tier, Object... cost) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity).look(Look.of(base).model(id)).stats(stats).lore(lore).tier(tier).source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
	}

	private static void supplies() {
		CustomItem.of("tether_flask", "Tether Flask", ItemKind.CONSUMABLE, Rarity.UNCOMMON)
			.look(Look.of(Items.GLASS_BOTTLE).model("tether_flask"))
			.ability(Ability.of("Drink", Trigger.RIGHT_CLICK, "Takes 60 thinning off you and halves what you gain for 3 minutes. Uses one.", EndAbilities::drinkTether).cooldown(2))
			.lore("&7Something that stays where it is put, in a bottle. Pack more than you think.")
			.tier(4).source(Source.CRAFTED).sell(120).register();
		Costs.of(Recipe.shapeless("tether_flask", 1), "chorus_pith", 4, "hollow_shard", 1, "minecraft:glass_bottle", 1).register();

		CustomItem.of("wrights_summons", "Wright's Summons", ItemKind.CONSUMABLE, Rarity.EPIC)
			.look(Look.of(Items.ENDER_EYE).model("wrights_summons"))
			.ability(Ability.of("Call", Trigger.RIGHT_CLICK, "In the End, calls the Voidwright to where you stand. Uses one.", use -> {
				if (!EndMobs.summon(use.player())) {
					return false;
				}
				if (!use.player().isCreative()) {
					use.stack().shrink(1);
				}
				return true;
			}).cooldown(5))
			.lore("&7A crate of shards packed to be noticed by whatever builds out here.")
			.tier(4).source(Source.CRAFTED).sell(5_000).register();
		Costs.of(Recipe.shapeless("wrights_summons", 1), "hollow_shard", 16, "anchor_bolt", 8, "seam_glass", 4, "minecraft:ender_eye", 2).register();
	}
}
