package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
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
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Craftable gear, specialty armor sets, relics, minions, spawners and movement tools built from the expanded
 * wild mob drops.
 */
final class WildDropGear {
	private static final ItemKind[] ARMOR_KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] PIECE_NAMES = {"helmet", "chestplate", "leggings", "boots"};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};

	private WildDropGear() {
	}

	static void register() {
		movement();
		weapons();
		armorSets();
		relics();
		automation();
	}

	private static void movement() {
		// Tier 1 Grappling Hook: early accessible launch mobility.
		CustomItem.of("grappling_hook", "Grappling Hook", ItemKind.FISHING_ROD, Rarity.UNCOMMON)
			.look(Look.of(Items.FISHING_ROD).model("briarhook").glint())
			.stats(SPEED, 8)
			.ability(Ability.of("Grapple", Trigger.RIGHT_CLICK, "Pull yourself forward and upward along your view.", use -> {
				ServerPlayer p = use.player();
				Vec3 dir = p.getLookAngle();
				p.setDeltaMovement(dir.x * 1.45, Math.max(0.55, dir.y * 1.1 + 0.45), dir.z * 1.45);
				p.connection.send(new ClientboundSetEntityMotionPacket(p));
				p.resetFallDistance();
				Sfx.play(p.level(), p.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0f, 1.25f);
				Sfx.burst(p.level(), p.position().add(0, 0.5, 0), ParticleTypes.CLOUD, 8, 0.1);
				return true;
			}).cooldown(2.0))
			.lore("&7Light line and chitin hook for crossing hills fast.")
			.tier(1).source(Source.CRAFTED).sell(1_200).register();
		Recipe.shaped("grappling_hook", 1, "  C", " SC", "S I")
			.with('C', "chitin_plate", 2).with('S', "minecraft:string", 4).with('I', "minecraft:iron_ingot", 2).register();

		// Tier 1 Stride Boots: accessible early movement boots.
		CustomItem.of("stride_boots", "Stride Boots", ItemKind.BOOTS, Rarity.UNCOMMON)
			.look(Look.of(Items.LEATHER_BOOTS).armor(ArmorLook.LEATHER, 0x3A8C6E).worn("hermes_shoes").model("hermes_shoes"))
			.stats(HEALTH, 30, DEFENSE, 28, SPEED, 24)
			.ability(Ability.of("Swift Stride", Trigger.PASSIVE, "Grants Jump Boost I while worn.", use -> {
				use.player().addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 0, true, false, false));
				return true;
			}))
			.lore("&7Springy soles stitched with chitin and bone.")
			.tier(1).source(Source.CRAFTED).sell(1_500).register();
		Recipe.shaped("stride_boots", 1, "C C", "M M")
			.with('C', "chitin_plate", 3).with('M', "tainted_marrow", 3).register();

		// Tier 2 Riftstep Blade: AOTE-style 8-block blink sword.
		CustomItem.of("riftstep_blade", "Riftstep Blade", ItemKind.SWORD, Rarity.RARE)
			.look(Look.of(Items.DIAMOND_SWORD).model("rift_katana").glint())
			.stats(DAMAGE, 72, STRENGTH, 42, SPEED, 12, INTELLIGENCE, 35)
			.ability(Ability.of("Riftstep", Trigger.RIGHT_CLICK, "Blink 8 blocks forward and gain Speed II for 3 s.", use -> {
				ServerPlayer p = use.player();
				Vec3 target = safeBlinkTarget(p, 8.0);
				if (target == null) {
					return false;
				}
				ServerLevel level = p.level();
				Sfx.burst(level, p.position().add(0, 1, 0), ParticleTypes.PORTAL, 14, 0.2);
				p.teleportTo(target.x, target.y, target.z);
				p.resetFallDistance();
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, true, false, false));
				Sfx.play(level, target, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.3f);
				Sfx.burst(level, target.add(0, 1, 0), ParticleTypes.PORTAL, 14, 0.2);
				return true;
			}).mana(35).cooldown(1.5))
			.lore("&7Cuts a short step through open air.")
			.tier(2).source(Source.CRAFTED).sell(9_500).register();
		Recipe.shaped("riftstep_blade", 1, "V", "F", "E")
			.with('V', "void_sinew", 6).with('F', "feral_crystal", 4).with('E', "minecraft:ender_pearl", 4).register();

		// Tier 2 Skyglider Cloak: armored glider chestplate (real MC 26.3 DataComponents.GLIDER!).
		CustomItem.of("skyglider_cloak", "Skyglider Cloak", ItemKind.CHESTPLATE, Rarity.RARE)
			.look(Look.of(Items.LEATHER_CHESTPLATE).armor(ArmorLook.LEATHER, 0x7BAED4).worn("whitebird").wings().model("whitebird_chestplate").glint())
			.stats(HEALTH, 60, DEFENSE, 65, SPEED, 20)
			.ability(Ability.of("Thermal Lift", Trigger.PASSIVE, "Glides like an Elytra with real armor protection.", use -> true))
			.lore("&7Armored wings spun from spectral cloth and storm air.")
			.tier(2).source(Source.CRAFTED).sell(12_000).register();
		Recipe.shaped("skyglider_cloak", 1, "P S", "PCP", "D D")
			.with('P', "minecraft:phantom_membrane", 4).with('S', "storm_core", 2)
			.with('C', "feral_crystal", 4).with('D', "spectral_dust", 6).register();

		// Tier 3 Hookshot Launcher: high-velocity grapple with slow-falling cushion.
		CustomItem.of("hookshot_launcher", "Hookshot Launcher", ItemKind.FISHING_ROD, Rarity.EPIC)
			.look(Look.of(Items.FISHING_ROD).model("thatchers_hook").glint())
			.stats(SPEED, 16)
			.ability(Ability.of("Hookshot", Trigger.RIGHT_CLICK, "Launch far along your view with brief Slow Falling.", use -> {
				ServerPlayer p = use.player();
				Vec3 dir = p.getLookAngle();
				p.setDeltaMovement(dir.x * 2.1, Math.max(0.85, dir.y * 1.45 + 0.55), dir.z * 2.1);
				p.connection.send(new ClientboundSetEntityMotionPacket(p));
				p.resetFallDistance();
				p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, true, false, false));
				Sfx.play(p.level(), p.position(), SoundEvents.WIND_CHARGE_THROW, 1.0f, 1.2f);
				Sfx.burst(p.level(), p.position().add(0, 0.5, 0), ParticleTypes.GUST, 3, 0.1);
				return true;
			}).mana(15).cooldown(1.2))
			.lore("&7Storm-charged reel that clears whole valleys.")
			.tier(3).source(Source.CRAFTED).sell(18_000).register();
		Recipe.shaped("hookshot_launcher", 1, "SVS", "VGV", " R ")
			.with('S', "storm_core", 3).with('V', "void_sinew", 4)
			.with('G', "grappling_hook", 1).with('R', "raider_steel", 4).register();

		// Tier 2 Wayfarer Charm: movement relic.
		CustomItem.of("wayfarer_charm", "Wayfarer Charm", ItemKind.RELIC, Rarity.RARE)
			.look(Look.of(Items.COMPASS).model("rift_lodestar").glint())
			.stats(SPEED, 15, INTELLIGENCE, 15, HEALTH_REGEN, 5)
			.lore("&7Keeps your stride light across long roads.")
			.tier(2).source(Source.CRAFTED).sell(6_000).register();
		Recipe.shaped("wayfarer_charm", 1, " F ", "SCS", " F ")
			.with('F', "frost_shard", 4).with('S', "storm_core", 2).with('C', "feral_crystal", 3).register();

		// Tier 1 Field Waystone: placeable fast-travel anchor.
		CustomItem.of("field_waystone", "Field Waystone", ItemKind.STATION, Rarity.RARE)
			.look(Look.of(Items.COMPASS).model("wrack_lantern").glint())
			.lore("&7Place on the ground to create a permanent", "&7fast travel waypoint for /warp.")
			.tier(1).source(Source.CRAFTED).sell(2_500).register();
		Recipe.shaped("field_waystone", 1, " A ", "IEI", "BFB")
			.with('A', "minecraft:amethyst_shard", 4).with('I', "minecraft:iron_ingot", 4)
			.with('E', "minecraft:ender_pearl", 2).with('B', "minecraft:stone_bricks", 4)
			.with('F', "feral_essence", 8).register();
	}

	private static void weapons() {
		// Tier 1 Marrow Spear (real MC 26.3 Spear!).
		CustomItem.of("marrow_spear", "Marrow Spear", ItemKind.SPEAR, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_SPEAR).model("reed_spear"))
			.stats(DAMAGE, 42, STRENGTH, 22, CRIT_CHANCE, 6)
			.lore("&7Long bone-tipped spear forged from wild undead.")
			.tier(1).source(Source.CRAFTED).sell(1_800).register();
		Recipe.shaped("marrow_spear", 1, "  M", " I ", "S  ")
			.with('M', "tainted_marrow", 4).with('I', "minecraft:iron_ingot", 3).with('S', "minecraft:stick", 2).register();

		// Tier 1 Chitin Fang Dagger.
		CustomItem.of("chitin_fang_dagger", "Chitin Fang", ItemKind.DAGGER, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_SWORD).model("brood_fang"))
			.stats(DAMAGE, 38, STRENGTH, 20, CRIT_CHANCE, 12, CRIT_DAMAGE, 25, FEROCITY, 8)
			.ability(Ability.of("Venom Nick", Trigger.ON_HIT, "Poisons targets for 3 s.", use -> {
				if (use.context().target() != null) {
					use.context().target().addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
					return true;
				}
				return false;
			}).cooldown(2.0))
			.lore("&7Fast twin-edged fang cut from spider chitin.")
			.tier(1).source(Source.CRAFTED).sell(2_200).register();
		Recipe.shaped("chitin_fang_dagger", 1, "A", "C", "S")
			.with('A', "apex_fang", 2).with('C', "chitin_plate", 4).with('S', "minecraft:stick", 1).register();

		// Tier 2 Cinder Halberd (real Spear!).
		CustomItem.of("cinder_halberd", "Cinder Halberd", ItemKind.SPEAR, Rarity.RARE)
			.look(Look.of(Items.DIAMOND_SPEAR).model("warlord_halberd").glint())
			.stats(DAMAGE, 78, STRENGTH, 48, CRIT_DAMAGE, 20)
			.ability(Ability.of("Searing Thrust", Trigger.ON_HIT, "Ignites enemies for 4 s.", use -> {
				if (use.context().target() != null) {
					use.context().target().igniteForSeconds(4);
					return true;
				}
				return false;
			}).cooldown(1.5))
			.lore("&7Heavy polearm quenched in ember cinder.")
			.tier(2).source(Source.CRAFTED).sell(8_500).register();
		Recipe.shaped("cinder_halberd", 1, " ER", " RE", "S  ")
			.with('E', "ember_cinder", 6).with('R', "raider_steel", 4).with('S', "minecraft:blaze_rod", 2).register();

		// Tier 2 Frostbite Bow.
		CustomItem.of("frostbite_bow", "Frostbite Bow", ItemKind.BOW, Rarity.RARE)
			.look(Look.of(Items.BOW).model("floe_bow").glint())
			.stats(DAMAGE, 66, STRENGTH, 34, CRIT_CHANCE, 10, CRIT_DAMAGE, 28)
			.ability(Ability.of("Chill Shot", Trigger.ON_HIT, "Slows targets for 3 s on arrow impact.", use -> {
				if (use.context().target() != null) {
					use.context().target().addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
					return true;
				}
				return false;
			}))
			.lore("&7Stiff limbs glazed in wild frost shards.")
			.tier(2).source(Source.CRAFTED).sell(7_500).register();
		Recipe.shaped("frostbite_bow", 1, " FD", "F S", " FD")
			.with('F', "frost_shard", 5).with('D', "spectral_dust", 3).with('S', "minecraft:string", 4).register();

		// Tier 2 Blast Hammer.
		CustomItem.of("blast_hammer", "Blast Maul", ItemKind.AXE, Rarity.RARE)
			.look(Look.of(Items.MACE).model("blockjaw_maul").glint())
			.stats(DAMAGE, 86, STRENGTH, 55, DEFENSE, 20)
			.ability(Ability.of("Shockwave", Trigger.RIGHT_CLICK, "Slam the ground, blasting nearby enemies for 140 ability damage.", use -> {
				ServerPlayer p = use.player();
				var hit = Damage.area(p.level(), p.position(), 5.0, p, Hit.ability(140, 0.6).knockback(0.6), e -> e instanceof Enemy);
				Sfx.play(p.level(), p.position(), SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.1f);
				Sfx.burst(p.level(), p.position().add(0, 0.5, 0), ParticleTypes.EXPLOSION, 4, 0.2);
				return !hit.isEmpty();
			}).mana(45).cooldown(6.0))
			.lore("&7Packs volatile blast cores behind raider steel.")
			.tier(2).source(Source.CRAFTED).sell(9_000).register();
		Recipe.shaped("blast_hammer", 1, "RBR", "RBR", " S ")
			.with('R', "raider_steel", 4).with('B', "blast_core", 4).with('S', "minecraft:stick", 2).register();

		// Tier 2 Stormcaller Staff.
		CustomItem.of("stormcaller_staff", "Stormcaller Staff", ItemKind.STAFF, Rarity.RARE)
			.look(Look.of(Items.BREEZE_ROD).model("gale_staff").glint())
			.stats(DAMAGE, 40, INTELLIGENCE, 135, ABILITY_DAMAGE, 14)
			.ability(Ability.of("Call Bolt", Trigger.RIGHT_CLICK, "Strike the nearest enemy in front for 180 ability damage.", use -> {
				ServerPlayer p = use.player();
				Vec3 look = p.getLookAngle();
				LivingEntity best = null;
				double bestDist = 16;
				for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), ent -> ent instanceof Enemy && ent.isAlive())) {
					Vec3 to = e.getEyePosition().subtract(p.getEyePosition());
					double d = to.length();
					if (d < bestDist && to.normalize().dot(look) > 0.82) {
						best = e;
						bestDist = d;
					}
				}
				if (best == null) {
					return false;
				}
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(p.level(), EntitySpawnReason.EVENT);
				if (bolt != null) {
					bolt.snapTo(best.getX(), best.getY(), best.getZ());
					bolt.setVisualOnly(true);
					p.level().addFreshEntity(bolt);
				}
				Damage.area(p.level(), best.position(), 3.2, p, Hit.ability(180, 1.0), e -> e instanceof Enemy);
				return true;
			}).mana(55).cooldown(3.0))
			.lore("&7Draws lightning out of clear skies.")
			.tier(2).source(Source.CRAFTED).sell(10_000).register();
		Recipe.shaped("stormcaller_staff", 1, "S", "D", "C")
			.with('S', "storm_core", 4).with('D', "spectral_dust", 6).with('C', "feral_crystal", 4).register();

		// Tier 3 Abyssal Trident Spear (real Spear!).
		CustomItem.of("abyssal_trident_spear", "Abyssal Pike", ItemKind.SPEAR, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_SPEAR).model("holdopen_pike").glint())
			.stats(DAMAGE, 118, STRENGTH, 70, CRIT_CHANCE, 12, CRIT_DAMAGE, 35, FEROCITY, 12)
			.lore("&7Scaled deep-water pike that drives straight through heavy hide.")
			.tier(3).source(Source.CRAFTED).sell(24_000).register();
		Recipe.shaped("abyssal_trident_spear", 1, " PA", " AP", "S  ")
			.with('A', "abyssal_scale", 8).with('P', "primal_ichor", 4).with('S', "marrow_spear", 1).register();

		// Tier 3 Withered Greatsword.
		CustomItem.of("withered_greatsword", "Withered Claymore", ItemKind.SWORD, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_SWORD).model("cinderwake_greatsword").glint())
			.stats(DAMAGE, 132, STRENGTH, 82, CRIT_DAMAGE, 42, FEROCITY, 10)
			.ability(Ability.of("Soul Drain", Trigger.ON_HIT, "Inflicts Wither II and heals 4% of your max HP.", use -> {
				if (use.context().target() != null) {
					use.context().target().addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
					Damage.heal(use.player(), com.civilcraft.stats.Vitals.maxHp(use.player()) * 0.04);
					return true;
				}
				return false;
			}).cooldown(3.0))
			.lore("&7Forged around a blackened heart that refuses to cool.")
			.tier(3).source(Source.CRAFTED).sell(32_000).register();
		Recipe.shaped("withered_greatsword", 1, " W ", "PAP", " F ")
			.with('W', "withered_heart", 3).with('P', "primal_ichor", 5)
			.with('A', "apex_fang", 6).with('F', "feral_crystal", 6).register();
	}

	private static void armorSets() {
		// 1. Chitin Brawler Set (Brawling Specialty - Tier 1/2)
		String[] cIds = {"chitin_helmet", "chitin_chestplate", "chitin_leggings", "chitin_boots"};
		String[] cNames = {"Chitin Helm", "Chitin Carapace", "Chitin Greaves", "Chitin Boots"};
		int[][] cStats = {{45, 32, 14, 4, 12, 4}, {65, 48, 20, 5, 18, 6}, {55, 40, 17, 4, 15, 5}, {40, 28, 13, 3, 12, 4}};
		for (int i = 0; i < 4; i++) {
			CustomItem.of(cIds[i], cNames[i], ARMOR_KINDS[i], Rarity.UNCOMMON)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, 0x3C2A4D).worn("broodsilk").model("broodsilk_" + PIECE_NAMES[i]))
				.stats(HEALTH, cStats[i][0], DEFENSE, cStats[i][1], STRENGTH, cStats[i][2], CRIT_CHANCE, cStats[i][3], CRIT_DAMAGE, cStats[i][4], FEROCITY, cStats[i][5])
				.set("chitin_brawler")
				.lore("&7Light layered plates built for aggressive melee fights.")
				.tier(1).source(Source.CRAFTED).sell(3_200).register();
			Costs.of(Recipe.shapeless(cIds[i], 1), "chitin_plate", 10 + i * 2, "apex_fang", 2 + (i == 1 ? 2 : 0)).register();
		}
		ArmorSet.of("chitin_brawler", "Chitin Brawler")
			.bonus(4, "Predator's Edge: relentless offensive focus.", STRENGTH, 25, CRIT_DAMAGE, 20, FEROCITY, 10)
			.register();

		// 2. Spectral Arcanist Set (Mage Specialty - Tier 2)
		String[] sIds = {"spectral_helmet", "spectral_chestplate", "spectral_leggings", "spectral_boots"};
		String[] sNames = {"Spectral Cowl", "Spectral Vestments", "Spectral Trousers", "Spectral Slippers"};
		int[][] sStats = {{55, 34, 65, 5}, {80, 50, 95, 7}, {68, 42, 80, 6}, {50, 30, 60, 4}};
		for (int i = 0; i < 4; i++) {
			CustomItem.of(sIds[i], sNames[i], ARMOR_KINDS[i], Rarity.RARE)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, 0x2E5C7A).worn("nullweave").model("nullweave_" + PIECE_NAMES[i]))
				.stats(HEALTH, sStats[i][0], DEFENSE, sStats[i][1], INTELLIGENCE, sStats[i][2], ABILITY_DAMAGE, sStats[i][3])
				.set("spectral_arcanist")
				.lore("&7Woven with spectral dust to hold deep mana reserves.")
				.tier(2).source(Source.CRAFTED).sell(7_500).register();
			Costs.of(Recipe.shapeless(sIds[i], 1), "spectral_dust", 12 + i * 2, "frost_shard", 6, "feral_crystal", 2).register();
		}
		ArmorSet.of("spectral_arcanist", "Spectral Arcanist")
			.bonus(4, "Arcane Well: deepens spell power and mana.", INTELLIGENCE, 90, ABILITY_DAMAGE, 12)
			.register();

		// 3. Raider Bulwark Set (Tank Specialty - Tier 2/3)
		String[] rIds = {"raider_helmet", "raider_chestplate", "raider_leggings", "raider_boots"};
		String[] rNames = {"Raider Greathelm", "Raider Cuirass", "Raider Legplates", "Raider Sabatons"};
		int[][] rStats = {{90, 75, 6}, {135, 115, 9}, {110, 95, 7}, {80, 68, 5}};
		for (int i = 0; i < 4; i++) {
			CustomItem.of(rIds[i], rNames[i], ARMOR_KINDS[i], Rarity.RARE)
				.look(Look.of(IRON[i]).armor(ArmorLook.IRON).worn("warplate").model("warplate_" + PIECE_NAMES[i]))
				.stats(HEALTH, rStats[i][0], DEFENSE, rStats[i][1], HEALTH_REGEN, rStats[i][2])
				.set("raider_bulwark")
				.lore("&7Thick riveted plates hammered to shrug off heavy blows.")
				.tier(2).source(Source.CRAFTED).sell(10_500).register();
			Costs.of(Recipe.shapeless(rIds[i], 1), "raider_steel", 10 + i * 2, "blast_core", 3, "tainted_marrow", 8).register();
		}
		ArmorSet.of("raider_bulwark", "Raider Bulwark")
			.bonus(4, "Iron Wall: hardened protection and steady recovery.", DEFENSE, 95, HEALTH, 110, HEALTH_REGEN, 15)
			.register();
	}

	private static void relics() {
		CustomItem.of("apex_tooth_charm", "Apex Tooth Charm", ItemKind.RELIC, Rarity.UNCOMMON)
			.look(Look.of(Items.GHAST_TEAR).model("feral_tooth").glint())
			.stats(STRENGTH, 10, CRIT_CHANCE, 3)
			.lore("&7Strung from a fierce wild predator's tooth.")
			.tier(1).source(Source.CRAFTED).sell(2_500).register();
		Recipe.shaped("apex_tooth_charm", 1, " S ", "MAM", " A ")
			.with('S', "minecraft:string", 4).with('M', "tainted_marrow", 4).with('A', "apex_fang", 4).register();

		CustomItem.of("ember_heart_charm", "Ember Heart Charm", ItemKind.RELIC, Rarity.RARE)
			.look(Look.of(Items.MAGMA_CREAM).model("ember_locket").glint())
			.stats(HEALTH, 25, DEFENSE, 18, HEALTH_REGEN, 6)
			.lore("&7Keeps your blood warm in bitter fights.")
			.tier(2).source(Source.CRAFTED).sell(6_500).register();
		Recipe.shaped("ember_heart_charm", 1, " E ", "ECE", " E ")
			.with('E', "ember_cinder", 5).with('C', "feral_crystal", 3).register();

		CustomItem.of("abyssal_pearl_charm", "Abyssal Pearl Charm", ItemKind.RELIC, Rarity.RARE)
			.look(Look.of(Items.HEART_OF_THE_SEA).model("bobber_charm").glint())
			.stats(FISHING_SPEED, 12, SEA_CREATURE_CHANCE, 3, MAGIC_FIND, 6)
			.lore("&7Cool pearl prized by anglers and treasure hunters.")
			.tier(2).source(Source.CRAFTED).sell(8_000).register();
		Recipe.shaped("abyssal_pearl_charm", 1, " F ", "ASA", " F ")
			.with('F', "frost_shard", 4).with('A', "abyssal_scale", 5).with('S', "feral_crystal", 2).register();

		CustomItem.of("primal_crest_charm", "Primal Crest Charm", ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(Items.NETHER_STAR).model("abyssal_heart").glint())
			.stats(STRENGTH, 15, DEFENSE, 22, INTELLIGENCE, 30, MAGIC_FIND, 8)
			.lore("&7Condenses wild strength from across the rings.")
			.tier(3).source(Source.CRAFTED).sell(24_000).register();
		Recipe.shaped("primal_crest_charm", 1, " P ", "VWK", " P ")
			.with('P', "primal_ichor", 4).with('V', "void_sinew", 4)
			.with('W', "withered_heart", 2).with('K', "storm_core", 2).register();
	}

	private static void automation() {
		// 5 Craftable Skill Minions (Tier I, upgradeable up to Tier V in-world)
		minionItem("mining_minion", "Mining Minion", Items.IRON_PICKAXE, "blackstone_pickaxe", "minecraft:iron_pickaxe", "minecraft:cobblestone", 16);
		minionItem("farming_minion", "Farming Minion", Items.IRON_HOE, "blackstone_hoe", "minecraft:iron_hoe", "minecraft:wheat", 16);
		minionItem("foraging_minion", "Foraging Minion", Items.IRON_AXE, "blackstone_axe", "minecraft:iron_axe", "minecraft:oak_log", 16);
		minionItem("fishing_minion", "Fishing Minion", Items.FISHING_ROD, "tidecaller_rod", "minecraft:fishing_rod", "minecraft:cod", 8);
		minionItem("combat_minion", "Combat Minion", Items.IRON_SWORD, "blackstone_sword", "minecraft:iron_sword", "feral_essence", 16);

		// 8 Craftable Containment Mob Spawners
		spawnerItem("mob_spawner_zombie", "Zombie Spawner", "tainted_marrow", 8);
		spawnerItem("mob_spawner_skeleton", "Skeleton Spawner", "minecraft:bone", 16);
		spawnerItem("mob_spawner_spider", "Spider Spawner", "chitin_plate", 8);
		spawnerItem("mob_spawner_creeper", "Creeper Spawner", "blast_core", 6);
		spawnerItem("mob_spawner_enderman", "Enderman Spawner", "void_sinew", 6);
		spawnerItem("mob_spawner_blaze", "Blaze Spawner", "ember_cinder", 8);
		spawnerItem("mob_spawner_slime", "Slime Spawner", "minecraft:slime_ball", 16);
		spawnerItem("mob_spawner_piglin", "Piglin Spawner", "raider_steel", 6);
	}

	private static void minionItem(String id, String name, Item icon, String model, String toolId, String matId, int count) {
		CustomItem.of(id, name, ItemKind.STATION, Rarity.RARE)
			.look(Look.of(icon).model(model).glint())
			.lore("&7Place on the ground to automate resources", "&7and Skill XP, even while offline!", "&8Upgradeable to Tier V and free to pick up.")
			.tier(1).source(Source.CRAFTED).sell(4_000).register();
		Recipe.shaped(id, 1, "MMM", "MTM", "FRF")
			.with('M', matId, Math.max(1, count / 4)).with('T', toolId, 1)
			.with('F', "feral_essence", 4).with('R', "minecraft:redstone", 4).register();
	}

	private static void spawnerItem(String id, String name, String coreMat, int count) {
		CustomItem.of(id, name, ItemKind.STATION, Rarity.EPIC)
			.look(Look.of(Items.TRIAL_KEY).model("flat/drius_core").glint())
			.lore("&7Place to spawn leveled mobs for 60% Combat XP", "&7and full wild drops! Upgradeable to Tier V.", "&8Free to pick up anytime.")
			.tier(2).source(Source.CRAFTED).sell(8_000).register();
		Recipe.shaped(id, 1, "BIB", "FCF", "BIB")
			.with('B', "minecraft:iron_bars", 4).with('I', "minecraft:iron_ingot", 4)
			.with('F', "feral_crystal", 2).with('C', coreMat, count).register();
	}

	/** Walks forward in small steps and returns the farthest safe standable position up to {@code maxDist}. */
	private static Vec3 safeBlinkTarget(ServerPlayer player, double maxDist) {
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 dir = player.getLookAngle().normalize();
		Vec3 lastSafe = null;
		for (double d = 1.0; d <= maxDist; d += 0.5) {
			Vec3 candidate = start.add(dir.scale(d));
			BlockPos feet = BlockPos.containing(candidate.x, candidate.y, candidate.z);
			BlockPos head = feet.above();
			if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
				&& level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
				lastSafe = candidate;
			} else {
				break;
			}
		}
		return lastSafe;
	}
}
