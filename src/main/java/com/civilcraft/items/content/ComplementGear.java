package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Maces;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.mobs.Mobs;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * The pieces that were missing from lines that already existed. Lava fishing had two rods and nothing to wear, and Tunnel
 * Salvage ten weapons and tools and no armour, so each gets a set. Ironbark, Sporecap, Gourd, Wildstalker, Soulwick and
 * Warpstride had armour and little or nothing to hold, so each gets a weapon made of the same stuff. The weapons are of the
 * kinds the mod had fewest of: maces, spears, a crossbow and something thrown.
 */
final class ComplementGear {
	static final String MAGMAWEAVE = "magmaweave";
	static final String LINTWOVEN = "lintwoven";

	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};
	private static final String LINT = "tunnel_lint";
	/** How near lava has to be for Slagwalk, in blocks. */
	private static final int LAVA_REACH = 4;
	/** What Lintwoven adds to hits on things that came out of a tunnel, in percent. */
	static final double WAVE_HAND = 15;
	private static final double HAUL_RANGE = 14;
	private static final double CAST_RANGE = 24;
	private static boolean hooked;

	private ComplementGear() {
	}

	static void register() {
		Buffs.init();
		Maces.init();
		magmaweave();
		lintwoven();
		maces();
		spears();
		crossbow();
		hooks();
		ItemTags.file("Thermal survey | Lava line kit", MAGMAWEAVE, "magmaweave_harpoon");
		ItemTags.file("Tunnel salvage | Made on site", LINTWOVEN);
		ItemTags.file("Improvised kit | Made on site", "sporecap_mace", "ironbark_mace", "gourd_pike", "wildstalker_crossbow");
		ItemTags.file("Thermal survey | Field-fabricated arms", "soulwick_censer", "warp_javelin");
	}

	// ================================= Armour =================================

	/** The helmet is worn as its own model, the other pieces as the set's painted sheets, and the chestplate carries the set's wings. */
	private static Look look(int piece, int dye, String set) {
		Look look = Look.of(LEATHER[piece]).armor(ArmorLook.LEATHER, dye);
		look = piece == 0 ? look.model(set + "_helmet") : look.worn(set).model(set + "_" + PIECE[piece]);
		return piece == 1 ? look.wings() : look;
	}

	/** What a lava fisher wears. Each piece is the Tideborn one reworked in the scale of things that swim in fire. */
	private static void magmaweave() {
		String[] names = {"Magmaweave Hood", "Magmaweave Coat", "Magmaweave Waders", "Magmaweave Boots"};
		String[] under = {"tideborn_helmet", "tideborn_chestplate", "tideborn_leggings", "tideborn_boots"};
		int[][] stats = {{40, 30, 14, 3, 8}, {58, 44, 20, 3, 12}, {48, 36, 16, 3, 10}, {36, 27, 13, 3, 8}};
		int[] scale = {64, 96, 80, 48};
		int[] fins = {1, 2, 1, 1};
		int[] glass = {4, 6, 5, 3};
		for (int i = 0; i < KIND.length; i++) {
			String id = MAGMAWEAVE + "_" + PIECE[i];
			CustomItem.of(id, names[i], KIND[i], Rarity.EPIC)
				.look(look(i, 0x2A2238, MAGMAWEAVE))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], FISHING_SPEED, stats[i][2], SEA_CREATURE_CHANCE, stats[i][3], STRENGTH, stats[i][4])
				.set(MAGMAWEAVE)
				.lore("&7Crust off the lake, over the scale of what swims in it. The cracks never closed and it is cool to the touch.")
				.tier(3).source(Source.CRAFTED).sell(150_000).register();
			Costs.of(Recipe.shapeless(id, 1), under[i], 1, "magma_scale", scale[i], "molten_fin", fins[i], "enchanted_obsidian", glass[i])
				.gate("collection", "magma_scale:5").register();
		}
		ArmorSet.of(MAGMAWEAVE, "Magmaweave")
			.bonus(2, "Embers and burning ground do half as much to you.", DEFENSE, 20)
			.bonus(Gear.FULL_SET, "Slagwalk: fire and lava do not burn you. Within " + LAVA_REACH + " blocks of lava you gain +25 Fishing Speed and +4 Sea Creature Chance.")
			.passive(Gear.FULL_SET, ComplementGear::slagwalk)
			.register();
	}

	private static void slagwalk(ServerPlayer player) {
		player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
		Buffs.set(player, "slagwalk", lavaNear(player), StatMap.of(FISHING_SPEED, 25, SEA_CREATURE_CHANCE, 4), MAGMAWEAVE);
	}

	private static boolean lavaNear(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos feet = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-LAVA_REACH, -2, -LAVA_REACH), feet.offset(LAVA_REACH, 1, LAVA_REACH))) {
			if (level.getFluidState(pos).is(FluidTags.LAVA)) {
				return true;
			}
		}
		return false;
	}

	/** Felted tunnel lint over parts from all six kinds of tunnel: a different pair of them in each piece. */
	private static void lintwoven() {
		String[] names = {"Lintwoven Hood", "Lintwoven Coat", "Lintwoven Leggings", "Lintwoven Boots"};
		int[][] stats = {{115, 70, 12, 3}, {180, 110, 18, 5}, {150, 90, 15, 4}, {100, 62, 10, 3}};
		Object[][] cost = {
			{LINT, 64, "rime_mail_link", 24, "kept_breath", 4},
			{LINT, 96, "unwound_wrapping", 32, "wrong_way_pelt", 24, "hourless_sand", 4},
			{LINT, 80, "bound_leaf", 24, "tide_knot", 24, "sap_silk", 4},
			{LINT, 48, "mire_curd", 24, "unburnt_patch", 4}};
		for (int i = 0; i < KIND.length; i++) {
			String id = LINTWOVEN + "_" + PIECE[i];
			CustomItem.of(id, names[i], KIND[i], Rarity.EPIC)
				.look(look(i, 0x8F88A6, LINTWOVEN))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], MAGIC_FIND, stats[i][3])
				.set(LINTWOVEN)
				.lore("&7Felted from what the waves shed and sewn from two coats. No two pieces came through the same tunnel.")
				.tier(3).source(Source.CRAFTED).sell(60_000).register();
			Costs.of(Recipe.shapeless(id, 1), cost[i]).register();
		}
		ArmorSet.of(LINTWOVEN, "Lintwoven")
			.bonus(2, "What a wave drops finds its way to you a little more often.", MAGIC_FIND, 10)
			.bonus(Gear.FULL_SET, "Wave Hand: you deal " + (int) WAVE_HAND + "% more damage to anything that came out of a tunnel.", STRENGTH, 25)
			.register();
	}

	private static void hooks() {
		if (hooked) {
			return;
		}
		hooked = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player != null && cameThroughATunnel(strike.victim()) && Gear.setForm(player, LINTWOVEN) > 0) {
				strike.addPercent(WAVE_HAND);
			}
		});
	}

	/** Wave mobs are the ones whose type starts with the rift prefix. */
	private static boolean cameThroughATunnel(LivingEntity entity) {
		String type = Mobs.profile(entity).typeId();
		return type != null && type.startsWith("rift_");
	}

	// ================================= Maces =================================

	private static void maces() {
		CustomItem.of("sporecap_mace", "Sporecap Mace", ItemKind.MACE, Rarity.COMMON)
			.look(Look.of(Items.MACE).model("sporecap_mace"))
			.stats(DAMAGE, 62, STRENGTH, 10)
			.ability(Maces.smash())
			.ability(Ability.of("Puff", Trigger.ON_HIT, "A hit leaves spores on the target. It is slowed for 2 seconds.", use -> {
				LivingEntity target = use.context().target();
				if (target == null) {
					return false;
				}
				Gear.slow(target, 20, 40);
				Sfx.burst(use.level(), target.position().add(0, target.getBbHeight() * 0.6, 0), ParticleTypes.SPORE_BLOSSOM_AIR, 12, 0.05);
				return true;
			}))
			.lore("&7A cap that set hard on its stalk in the dark. Nobody carved it.")
			.tier(0).source(Source.CRAFTED).sell(140).register();
		Costs.of(Recipe.shapeless("sporecap_mace", 1), "minecraft:red_mushroom", 16, "minecraft:brown_mushroom", 4, "minecraft:stick", 2).register();

		CustomItem.of("ironbark_mace", "Ironbark Mace", ItemKind.MACE, Rarity.UNCOMMON)
			.look(Look.of(Items.MACE).model("ironbark_mace"))
			.stats(DAMAGE, 110, STRENGTH, 45, DEFENSE, 15)
			.ability(Maces.smash())
			.ability(Ability.of("Heartwood", Trigger.PASSIVE, "+20 Defense while you sneak with it in hand.", use -> {
				if (!use.player().isShiftKeyDown()) {
					return false;
				}
				Buffs.give(use.player(), "heartwood", StatMap.of(DEFENSE, 20), 30);
				return true;
			}))
			.lore("&7An oak root the iron grew into. The bands only keep it shut.")
			.tier(1).source(Source.CRAFTED).sell(4_500).register();
		Costs.of(Recipe.shapeless("ironbark_mace", 1), "enchanted_iron", 4, "enchanted_oak", 3, "enchanted_cobblestone", 2)
			.gate("collection", "iron:4").register();

		CustomItem.of("soulwick_censer", "Soulwick Censer", ItemKind.MACE, Rarity.EPIC)
			.look(Look.of(Items.MACE).model("soulwick_censer"))
			.stats(DAMAGE, 200, STRENGTH, 60, INTELLIGENCE, 120, ABILITY_DAMAGE, 15)
			.ability(Maces.smash())
			.ability(Ability.of("Censing", Trigger.RIGHT_CLICK, "Swings the burner round you. Cold smoke strikes everything within 5 blocks, and each thing it touches gives back 2% of your mana.", use -> {
				ServerPlayer player = use.player();
				ServerLevel level = player.level();
				Vec3 at = player.position();
				List<LivingEntity> touched = Damage.area(level, at, 5, player, Hit.ability(380, 0.8), Gear.enemies(player));
				Mana.restore(player, Mana.max(player) * 0.02 * touched.size());
				for (double radius = 1.5; radius <= 5; radius += 1.75) {
					Sfx.circle(level, at.add(0, 1, 0), radius, ParticleTypes.SOUL_FIRE_FLAME, (int) (radius * 10));
				}
				Sfx.circle(level, at.add(0, 0.3, 0), 5, ParticleTypes.SOUL, 24);
				Sfx.play(level, at, SoundEvents.SOUL_ESCAPE.value(), 1.2f, 0.7f);
				Sfx.play(level, at, SoundEvents.ANVIL_LAND, 0.25f, 1.7f);
				return true;
			}).mana(50).cooldown(6))
			.lore("&7A burner on a chain. What smoulders in it was not put there by anyone.")
			.tier(3).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless("soulwick_censer", 1), "soul_ash", 48, "furnace_core", 6, "kiln_heart", 1, "minecraft:iron_chain", 4).register();
	}

	// ================================= Spears =================================

	private static void spears() {
		CustomItem.of("gourd_pike", "Gourdlight Pike", ItemKind.SPEAR, Rarity.UNCOMMON)
			.look(Look.of(Items.STONE_SPEAR).model("gourd_pike"))
			.stats(DAMAGE, 48, STRENGTH, 18, CRIT_CHANCE, 5, FORAGING_FORTUNE, 8)
			.ability(Ability.of("Candle Burn", Trigger.ON_HIT, "The gourd swings into what you stab. It burns for 3 seconds.", use -> {
				LivingEntity target = use.context().target();
				if (target == null) {
					return false;
				}
				target.igniteForSeconds(3);
				return true;
			}))
			.lore("&7The gourd hangs under the point on a wire. It lights the path first and the target after.")
			.tier(1).source(Source.CRAFTED).sell(1_800).register();
		Costs.of(Recipe.shapeless("gourd_pike", 1), "enchanted_pumpkin", 3, "enchanted_oak", 2, "minecraft:torch", 4)
			.gate("collection", "pumpkin:3").register();

		CustomItem.of("magmaweave_harpoon", "Magmaweave Harpoon", ItemKind.SPEAR, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_SPEAR).model("magmaweave_harpoon"))
			.stats(DAMAGE, 170, STRENGTH, 85, SEA_CREATURE_CHANCE, 3)
			.ability(Ability.of("Haul", Trigger.RIGHT_CLICK, "The barb goes out up to " + (int) HAUL_RANGE + " blocks and drags what it finds to your feet, for 120% of a hit and 4 seconds of fire.", use -> {
				ServerPlayer player = use.player();
				LivingEntity target = Gear.aimedEnemy(player, HAUL_RANGE);
				if (target == null) {
					return false;
				}
				ServerLevel level = player.level();
				Vec3 hand = player.getEyePosition().add(0, -0.3, 0);
				Vec3 body = target.position().add(0, target.getBbHeight() * 0.5, 0);
				Beam.fire(level, hand, body, new Beam.Options(0xFF7A1E, 0.12f, 8, false));
				Damage.deal(target, player, Hit.melee(Damage.meleeBase(player) * 1.2));
				target.igniteForSeconds(4);
				if (!Gear.resistsControl(target)) {
					Vec3 pull = player.position().subtract(target.position());
					double far = pull.length();
					if (far > 1.5) {
						Vec3 toward = pull.scale(1 / far).scale(Math.min(1.8, 0.4 + far * 0.14));
						target.setDeltaMovement(toward.x, Math.min(0.6, 0.25 + far * 0.03), toward.z);
						target.needsSync = true;
					}
				}
				Sfx.play(level, player.position(), SoundEvents.TRIDENT_THROW.value(), 1f, 0.7f);
				Sfx.play(level, body, SoundEvents.FISHING_BOBBER_RETRIEVE, 1f, 0.6f);
				return true;
			}).mana(35).cooldown(5))
			.lore("&7For what the rod brings up and the line cannot hold.")
			.tier(3).source(Source.CRAFTED).sell(140_000).register();
		Costs.of(Recipe.shapeless("magmaweave_harpoon", 1), "magma_scale", 96, "molten_fin", 2, "enchanted_obsidian", 8, "minecraft:blaze_rod", 16)
			.gate("collection", "magma_scale:5").register();

		CustomItem.of("warp_javelin", "Warp Javelin", ItemKind.SPEAR, Rarity.EPIC)
			.look(Look.of(Items.DIAMOND_SPEAR).model("warp_javelin"))
			.stats(DAMAGE, 140, STRENGTH, 65, CRIT_CHANCE, 12, SPEED, 10)
			.ability(Ability.of("Cast", Trigger.RIGHT_CLICK, "Throws it up to " + (int) CAST_RANGE + " blocks. It goes through everything on its line for 150% of a hit and you arrive where it lands.", use -> {
				ServerPlayer player = use.player();
				ServerLevel level = player.level();
				Vec3 eye = player.getEyePosition();
				Vec3 look = player.getLookAngle();
				Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(CAST_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
				Hit hit = Hit.melee(Damage.meleeBase(player) * 1.5);
				for (LivingEntity struck : Gear.along(player, eye, end, 0.9)) {
					Damage.deal(struck, player, hit);
				}
				Beam.fire(level, eye.add(0, -0.3, 0), end, new Beam.Options(0x2FD6C8, 0.14f, 8, true));
				Sfx.play(level, player.position(), SoundEvents.TRIDENT_THROW.value(), 1f, 1.3f);
				Vec3 landing = landing(level, eye, end, look);
				if (landing != null) {
					Sfx.burst(level, player.position().add(0, 1, 0), ParticleTypes.PORTAL, 16, 0.3);
					player.teleportTo(landing.x, landing.y, landing.z);
					player.resetFallDistance();
					Sfx.play(level, landing, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.5f);
				}
				return true;
			}).mana(40).cooldown(6))
			.lore("&7It leaves the hand and you leave with it.")
			.tier(3).source(Source.CRAFTED).sell(26_000).register();
		Costs.of(Recipe.shapeless("warp_javelin", 1), "warp_filament", 32, "razor_tusk", 8, "furnace_core", 4, "minecraft:ender_pearl", 8).register();
	}

	/** Somewhere to stand at the end of a throw: the first spot with room for a body, stepping back along the line. Null when there is none. */
	private static Vec3 landing(ServerLevel level, Vec3 eye, Vec3 end, Vec3 look) {
		double length = end.distanceTo(eye);
		for (double back = 0.6; back < length - 1; back += 0.5) {
			Vec3 spot = end.subtract(look.scale(back));
			BlockPos feet = BlockPos.containing(spot.x, spot.y - 1, spot.z);
			if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
				return new Vec3(spot.x, feet.getY(), spot.z);
			}
		}
		return null;
	}

	// ================================= Crossbow =================================

	private static void crossbow() {
		CustomItem.of("wildstalker_crossbow", "Wildstalker Crossbow", ItemKind.BOW, Rarity.UNCOMMON)
			.look(Look.of(Items.CROSSBOW).model("wildstalker_crossbow"))
			.stats(DAMAGE, 96, STRENGTH, 30, CRIT_CHANCE, 8, CRIT_DAMAGE, 15)
			.ability(Ability.of("Hamstring", Trigger.ON_HIT, "A bolt slows what it hits for 3 seconds.", use -> {
				LivingEntity target = use.context().target();
				if (target == null) {
					return false;
				}
				Gear.slow(target, 30, 60);
				return true;
			}))
			.lore("&7The stock is a thighbone and the string is gut. It was built to be carried at a run.")
			.tier(1).source(Source.CRAFTED).sell(3_200).register();
		Costs.of(Recipe.shapeless("wildstalker_crossbow", 1), "feral_essence", 64, "enchanted_string", 6, "enchanted_bone", 2, "minecraft:tripwire_hook", 1)
			.gate("collection", "feral_essence:3").register();
	}
}
