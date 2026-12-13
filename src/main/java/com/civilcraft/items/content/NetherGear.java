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
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.world.nether.Heat;
import com.civilcraft.world.nether.Nether;
import com.civilcraft.world.nether.NetherMobs;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The nether batch: what comes off the things that live in the heat, and the armour, weapons and supplies made from it.
 * Three sets answer the three things the place does to a player. Kilnplate takes the heat, Soulwick turns what is in
 * the soul sand and feeds on kills, Warpstride is for not being where the blow lands.
 */
final class NetherGear {
	private static final ItemKind[] KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAMES = {"Helm", "Cuirass", "Greaves", "Boots"};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** How much of a set's main material each piece takes, and how many Furnace Cores. */
	private static final int[] BULK = {24, 40, 32, 20};
	private static final int[] CORES = {2, 4, 3, 2};

	private NetherGear() {
	}

	static void register() {
		materials();
		armour();
		weapons();
		tools();
		relics();
		supplies();
		ItemTags.file("Thermal survey | Recovered matter", "kiln_scale", "soul_ash", "warp_filament", "razor_tusk", "furnace_core", "kiln_heart");
		ItemTags.file("Thermal survey | Field-fabricated plate", Nether.KILNPLATE, Nether.SOULWICK, Nether.WARPSTRIDE);
		ItemTags.file("Thermal survey | Field-fabricated arms", "kiln_cleaver", "soulwick_staff", "basalt_maul", "warp_fang", "tusk_lance", "furnace_pick");
		ItemTags.file("Thermal survey | Carried kit", Nether.COIL, "bastion_seal", Nether.VEIL, "coolant_flask", "kiln_summons");
	}

	private static void materials() {
		material("kiln_scale", "Kiln Scale", Rarity.UNCOMMON, Items.BLAZE_POWDER, 40, "&7It flakes off whatever lives in the fire. It is still warm.");
		material("soul_ash", "Soul Ash", Rarity.UNCOMMON, Items.GUNPOWDER, 40, "&7Grey and very fine. It drifts toward whoever holds it.");
		material("warp_filament", "Warp Filament", Rarity.UNCOMMON, Items.PRISMARINE_SHARD, 55, "&7A thread that is never quite where your fingers close.");
		material("razor_tusk", "Razor Tusk", Rarity.UNCOMMON, Items.BONE, 45, "&7Worn to an edge on basalt.");
		material("furnace_core", "Furnace Core", Rarity.RARE, Items.MAGMA_CREAM, 400, "&7The marked ones carry one. It ticks as it cools.");
		material("kiln_heart", "Kiln Heart", Rarity.LEGENDARY, Items.NETHER_STAR, 12_000, "&7What the Stoker was built round. It has not gone out.");
	}

	private static void material(String id, String name, Rarity rarity, Item base, long sell, String lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity).look(Look.of(base).model(id)).lore(lore).source(Source.MOB_DROP).sell(sell).register();
	}

	private static void armour() {
		pieces(Nether.KILNPLATE, "Kilnplate", 0x8A3A36, "&7Brick-red plate that drinks heat and gives none back.",
			new int[][] {{150, 110}, {240, 170}, {200, 140}, {130, 95}}, new Object[][] {{STRENGTH, 20}, {STRENGTH, 32}, {STRENGTH, 26}, {STRENGTH, 18}},
			"kiln_scale", "ember_cinder", 8, (i, item) -> item);
		ArmorSet.of(Nether.KILNPLATE, "Kilnplate")
			.bonus(2, "Heat builds 40% slower. Vents and embers hit half as hard.")
			.bonus(4, "Kiln-Fed: heat cannot build on you and fire does not burn you. In the Nether you gain +50 Strength.", DEFENSE, 60)
			.passive(4, player -> {
				player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
				Buffs.set(player, "kiln_fed", Nether.in(player), StatMap.of(STRENGTH, 50), Nether.KILNPLATE);
			})
			.register();

		pieces(Nether.SOULWICK, "Soulwick", 0x2E3A4C, "&7Dark cloth with a cold light sewn into the hem.",
			new int[][] {{110, 60}, {170, 95}, {145, 80}, {95, 50}}, new Object[][] {{INTELLIGENCE, 110}, {INTELLIGENCE, 170}, {INTELLIGENCE, 140}, {INTELLIGENCE, 90}},
			"soul_ash", "spectral_dust", 8, (i, item) -> i != 1 ? item
				: item.ability(Ability.of("Wick", Trigger.ON_KILL, "With the whole set worn, a kill gives back 8% of your mana and +30 Intelligence for 8 s.", use -> {
					ServerPlayer player = use.player();
					if (Gear.setForm(player, Nether.SOULWICK) == 0) {
						return false;
					}
					Mana.restore(player, Mana.max(player) * 0.08);
					Buffs.give(player, "soulwick_wick", StatMap.of(INTELLIGENCE, 30), 160);
					return true;
				})));
		ArmorSet.of(Nether.SOULWICK, "Soulwick")
			.bonus(2, "The wail in the soul sand passes over you. Heat builds a little slower.")
			.bonus(4, "Wick: your kills feed your mana. See the Cuirass.", ABILITY_DAMAGE, 15)
			.register();

		pieces(Nether.WARPSTRIDE, "Warpstride", 0x1C7C78, "&7Teal shell over something that will not hold still.",
			new int[][] {{120, 75}, {190, 115}, {160, 95}, {105, 65}}, new Object[][] {{SPEED, 10, CRIT_CHANCE, 6}, {SPEED, 14, CRIT_CHANCE, 9}, {SPEED, 12, CRIT_CHANCE, 8}, {SPEED, 16, CRIT_CHANCE, 5}},
			"warp_filament", "minecraft:ender_pearl", 4, (i, item) -> i != 3 ? item
				: item.ability(Ability.of("Sidestep", Trigger.ON_DAMAGED, "With the whole set worn, a blow sends you a few blocks back from what struck you and gives Speed II for 3 s.", use -> {
					ServerPlayer player = use.player();
					LivingEntity source = use.context().target();
					if (source == null || Gear.setForm(player, Nether.WARPSTRIDE) == 0) {
						return false;
					}
					Vec3 away = player.position().subtract(source.position()).multiply(1, 0, 1);
					if (away.lengthSqr() < 1e-4) {
						return false;
					}
					Vec3 to = player.position().add(away.normalize().scale(5));
					ServerLevel level = player.level();
					BlockPos spot = BlockPos.containing(to);
					if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir() || level.getBlockState(spot.below()).isAir()) {
						return false;
					}
					Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.PORTAL, 16, 0.3);
					player.teleportTo(to.x, to.y, to.z);
					player.resetFallDistance();
					player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, false));
					Sfx.play(level, to, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 1.5f);
					return true;
				}).cooldown(8)));
		ArmorSet.of(Nether.WARPSTRIDE, "Warpstride")
			.bonus(2, "+15 Speed. Heat builds a little slower.", SPEED, 15)
			.bonus(4, "Sidestep: a blow moves you out from under the next one. See the Boots.", CRIT_DAMAGE, 40)
			.register();
	}

	/**
	 * The four pieces of a set. {@code base} is Health and Defense for each piece and {@code extra} the stats on top.
	 * A piece costs its share of {@code bulk}, Furnace Cores and {@code more} of {@code binder}.
	 */
	private static void pieces(String set, String name, int colour, String lore, int[][] base, Object[][] extra, String bulk, String binder, int more,
			BiFunction<Integer, CustomItem, CustomItem> finish) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECES[i];
			Object[] stats = new Object[4 + extra[i].length];
			stats[0] = HEALTH;
			stats[1] = base[i][0];
			stats[2] = DEFENSE;
			stats[3] = base[i][1];
			System.arraycopy(extra[i], 0, stats, 4, extra[i].length);
			finish.apply(i, CustomItem.of(id, name + " " + PIECE_NAMES[i], KINDS[i], Rarity.EPIC)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, colour).worn(set).model(id))
				.stats(stats)
				.set(set)
				.lore(lore)
				.tier(3).source(Source.CRAFTED).sell(9_000)).register();
			Costs.of(Recipe.shapeless(id, 1), bulk, BULK[i], "furnace_core", CORES[i], binder, more).register();
		}
	}

	private static void weapons() {
		CustomItem.of("kiln_cleaver", "Kiln Cleaver", ItemKind.SWORD, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_SWORD).model("kiln_cleaver"))
			.stats(DAMAGE, 190, STRENGTH, 95, CRIT_DAMAGE, 40)
			.ability(Ability.of("Sear", Trigger.ON_HIT, "Sets the target alight. One already burning takes a quarter of the hit again.", use -> {
				LivingEntity target = use.context().target();
				if (target == null) {
					return false;
				}
				boolean burning = target.isOnFire();
				target.igniteForSeconds(4);
				if (burning) {
					Damage.deal(target, use.player(), Hit.ability(use.context().amount() * 0.25, 0).ignoringIFrames());
				}
				return true;
			}))
			.ability(Ability.of("Vent", Trigger.RIGHT_CLICK, "A wave of heat in front of you for 160% of a hit. What it touches burns.", use -> {
				ServerPlayer player = use.player();
				Gear.slash(player, 0xFF6A1E, 6, 110);
				for (LivingEntity hit : Gear.coneHit(player, 6, 55, 1.6, 0.4, null)) {
					hit.igniteForSeconds(5);
				}
				Sfx.play(player.level(), player.position(), SoundEvents.FIRECHARGE_USE, 0.9f, 0.7f);
				return true;
			}).mana(45).cooldown(4))
			.lore("&7Forged hot and never quenched. The edge still glows.")
			.tier(3).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless("kiln_cleaver", 1), "kiln_scale", 48, "furnace_core", 6, "kiln_heart", 1, "minecraft:blaze_rod", 8).register();

		CustomItem.of("soulwick_staff", "Soulwick Staff", ItemKind.STAFF, Rarity.EPIC)
			.look(Look.of(Items.BLAZE_ROD).model("soulwick_staff"))
			.stats(DAMAGE, 90, INTELLIGENCE, 220, ABILITY_DAMAGE, 25)
			.ability(Ability.of("Soul Lance", Trigger.RIGHT_CLICK, "A cold line through everything in front of you, 24 blocks long.", use -> {
				ServerPlayer player = use.player();
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition();
				Vec3 end = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(24)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
				for (LivingEntity hit : Gear.along(player, eye, end, 0.8)) {
					Damage.deal(hit, player, Hit.ability(420, 1.0));
				}
				Beam.fire(level, eye.add(0, -0.3, 0), end, new Beam.Options(0x5CE0F0, 0.3f, 8, true));
				Sfx.play(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 0.6f);
				return true;
			}).mana(60).cooldown(1.5))
			.lore("&7A ring of bone on a charred pole. The light in it leans toward the living.")
			.tier(3).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless("soulwick_staff", 1), "soul_ash", 48, "furnace_core", 6, "kiln_heart", 1, "minecraft:ghast_tear", 2).register();

		CustomItem.of("basalt_maul", "Basalt Maul", ItemKind.AXE, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_AXE).model("basalt_maul"))
			.stats(DAMAGE, 240, STRENGTH, 110)
			.attackSpeed(0.8)
			.ability(Ability.of("Eruption", Trigger.RIGHT_CLICK, "The ground where you are looking, up to 12 blocks off, breaks open and throws what stands on it.", use -> {
				ServerPlayer player = use.player();
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition();
				Vec3 at = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(12)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
				Telegraph.circle(level, at, 4, 10, 0xFF6A1E).onFire(() -> {
					Erupt.spikes(level, at, 4, 10, Blocks.BASALT.defaultBlockState(), new Erupt.Options(2.8f, 1.0f, 14, 8));
					Sfx.play(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.6f);
					for (LivingEntity hit : Damage.area(level, at, 4, player, Hit.ability(520, 0.6).knockback(1.0), Gear.enemies(player))) {
						hit.igniteForSeconds(3);
					}
				});
				return true;
			}).mana(70).cooldown(8))
			.lore("&7A column of basalt on a crimson haft. It is heavier than it should be.")
			.tier(3).source(Source.CRAFTED).sell(28_000).register();
		Costs.of(Recipe.shapeless("basalt_maul", 1), "kiln_scale", 32, "razor_tusk", 16, "furnace_core", 8, "minecraft:basalt", 64).register();

		CustomItem.of("warp_fang", "Warp Fang", ItemKind.DAGGER, Rarity.EPIC)
			.look(Look.of(Items.DIAMOND_SWORD).model("warp_fang"))
			.stats(DAMAGE, 120, STRENGTH, 60, CRIT_CHANCE, 18, SPEED, 15)
			.ability(Ability.of("Warp Step", Trigger.RIGHT_CLICK, "Puts you behind the enemy you are looking at, up to 14 blocks off, with +25 Crit Chance and +80 Crit Damage for 3 s.", use -> {
				ServerPlayer player = use.player();
				LivingEntity target = Gear.aimedEnemy(player, 14);
				if (target == null) {
					return false;
				}
				ServerLevel level = player.level();
				Vec3 look = target.getLookAngle();
				Vec3 behind = target.position().subtract(look.x * 1.5, 0, look.z * 1.5);
				BlockPos spot = BlockPos.containing(behind);
				if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()) {
					behind = target.position();
				}
				Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.PORTAL, 16, 0.3);
				player.teleportTo(behind.x, behind.y, behind.z);
				player.resetFallDistance();
				Buffs.give(player, "warp_step", StatMap.of(CRIT_CHANCE, 25, CRIT_DAMAGE, 80), 60);
				Sfx.play(level, behind, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.4f);
				return true;
			}).mana(35).cooldown(5))
			.lore("&7Curved, and hard to keep your eyes on.")
			.tier(3).source(Source.CRAFTED).sell(24_000).register();
		Costs.of(Recipe.shapeless("warp_fang", 1), "warp_filament", 32, "furnace_core", 4, "minecraft:ender_pearl", 8).register();

		CustomItem.of("tusk_lance", "Tusk Lance", ItemKind.SPEAR, Rarity.RARE)
			.look(Look.of(Items.IRON_SWORD).model("tusk_lance"))
			.stats(DAMAGE, 135, STRENGTH, 70, FEROCITY, 20)
			.ability(Ability.of("Gore", Trigger.ON_HIT, "Shoves the target back and slows it by 30% for 2 s.", use -> {
				LivingEntity target = use.context().target();
				if (target == null) {
					return false;
				}
				Gear.slow(target, 30, 40);
				Damage.knockback(target, use.player().position(), 0.6);
				return true;
			}))
			.lore("&7A hoglin's tusk on a long shaft. It was already sharp.")
			.tier(2).source(Source.CRAFTED).sell(6_000).register();
		Costs.of(Recipe.shapeless("tusk_lance", 1), "razor_tusk", 24, "kiln_scale", 8, "minecraft:stick", 2).register();
	}

	private static void tools() {
		CustomItem.of("furnace_pick", "Furnace Pick", ItemKind.PICKAXE, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_PICKAXE).model("furnace_pick"))
			.stats(MINING_SPEED, 280, MINING_FORTUNE, 110)
			.ability(Ability.of("Home Ground", Trigger.PASSIVE, "+100 Mining Fortune while you hold it in the Nether.", use -> {
				if (!Nether.in(use.player())) {
					return false;
				}
				Buffs.give(use.player(), "home_ground", StatMap.of(MINING_FORTUNE, 100), 30);
				return true;
			}))
			.lore("&7It bites into netherrack as if it were going home.")
			.tier(3).source(Source.CRAFTED).sell(20_000).register();
		Costs.of(Recipe.shapeless("furnace_pick", 1), "kiln_scale", 32, "furnace_core", 6, "minecraft:ancient_debris", 2, "minecraft:stick", 2).register();
	}

	private static void relics() {
		relic(Nether.COIL, "Coolant Coil", Rarity.RARE, Items.COPPER_INGOT, 2_500, "&7Copper wound round a sliver of ice that has not melted yet. Heat builds 30% slower.",
			new Object[] {HEALTH, 40}, "minecraft:packed_ice", 16, "minecraft:copper_ingot", 8, "kiln_scale", 8);
		relic("bastion_seal", "Bastion Seal", Rarity.EPIC, Items.GOLD_NUGGET, 8_000, "&7Gold stamped with a mark the piglins still step aside for.",
			new Object[] {STRENGTH, 25, MAGIC_FIND, 8}, "razor_tusk", 16, "minecraft:gold_block", 4, "furnace_core", 4);
		relic(Nether.VEIL, "Ash Veil", Rarity.RARE, Items.PAPER, 3_000, "&7Grey cloth for over the mouth. Vents, embers, wails and spores hit half as hard.",
			new Object[] {INTELLIGENCE, 40}, "soul_ash", 24, "warp_filament", 8, "minecraft:string", 8);
	}

	private static void relic(String id, String name, Rarity rarity, Item base, long sell, String lore, Object[] stats, Object... cost) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity).look(Look.of(base).model(id)).stats(stats).lore(lore).tier(2).source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
	}

	private static void supplies() {
		CustomItem.of("coolant_flask", "Coolant Flask", ItemKind.CONSUMABLE, Rarity.UNCOMMON)
			.look(Look.of(Items.GLASS_BOTTLE).model("coolant_flask"))
			.ability(Ability.of("Drink", Trigger.RIGHT_CLICK, "Takes 60 heat off you and halves what you gain for 3 minutes. Uses one.", use -> {
				ServerPlayer player = use.player();
				Heat.cool(player, 60, 3_600);
				player.clearFire();
				Sfx.play(player.level(), player.position(), SoundEvents.FIRE_EXTINGUISH, 0.6f, 1.4f);
				if (!player.isCreative()) {
					use.stack().shrink(1);
				}
				return true;
			}).cooldown(2))
			.lore("&7Snowmelt in a stoppered bottle. Pack more than you think.")
			.tier(1).source(Source.CRAFTED).sell(30).register();
		Costs.of(Recipe.shapeless("coolant_flask", 1), "minecraft:snowball", 4, "minecraft:glass_bottle", 1).register();

		CustomItem.of("kiln_summons", "Kiln Summons", ItemKind.CONSUMABLE, Rarity.EPIC)
			.look(Look.of(Items.NETHER_BRICK).model("kiln_summons"))
			.ability(Ability.of("Call", Trigger.RIGHT_CLICK, "In the Nether, calls the Stoker to where you stand. Uses one.", use -> {
				if (!NetherMobs.summon(use.player())) {
					return false;
				}
				if (!use.player().isCreative()) {
					use.stack().shrink(1);
				}
				return true;
			}).cooldown(5))
			.lore("&7A crate of what the marked ones carry, packed to be noticed.")
			.tier(3).source(Source.CRAFTED).sell(4_000).register();
		Costs.of(Recipe.shapeless("kiln_summons", 1), "furnace_core", 8, "kiln_scale", 32, "soul_ash", 16, "minecraft:blaze_rod", 4).register();
	}
}
