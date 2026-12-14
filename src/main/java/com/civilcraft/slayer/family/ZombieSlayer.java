package com.civilcraft.slayer.family;

import com.civilcraft.core.Ids;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Zombie slayer: The Grave Tyrant, a rotting giant carrying a gravestone. */
public final class ZombieSlayer {
	static final MoveSpec SLAM = new MoveSpec("Grave Slam", 24, 40, 10);
	static final MoveSpec FURY_SLAM = new MoveSpec("Grave Slam", 24, 40, 7);
	static final MoveSpec BREATH = new MoveSpec("Rot Breath", 20, 6, 12);
	static final MoveSpec RAISE = new MoveSpec("Raise the Dead", 30, 0, 25);
	static final MoveSpec CHARGE = new MoveSpec("Gravecharge", 20, 35, 14);
	static final MoveSpec TOMB = new MoveSpec("Tomb Ring", 30, 50, 18);
	static final MoveSpec RITES = new MoveSpec("Last Rites", 16, 30, 20);

	private static final int ROT = 0x6FA35A;
	private static final int GRAVE_DIRT = 0x6B4A2B;
	private static final int THRALL_CAP = 6;
	private static final int BREATH_PULSES = 4;
	private static final int HUNGER_TICKS = 120;
	private static final int RITES_SPIKES = 3;
	private static final int RITES_GAP_TICKS = 12;

	static final MobType T1_BOSS = MobType.define("grave_tyrant", EntityTypes.ZOMBIE)
		.name("The Grave Tyrant").level(20).hp(8_000).damage(Gear.G1.raw(12)).defense(10).scale(2.5)
		.equip(EquipmentSlot.HEAD, "minecraft:chainmail_helmet")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_shovel");

	static final MobType T2_BOSS = MobType.define("grave_tyrant_ii", EntityTypes.ZOMBIE)
		.name("The Grave Tyrant II").level(40).hp(32_000).damage(Gear.G2.raw(12)).defense(20).scale(2.5)
		.equip(EquipmentSlot.HEAD, "minecraft:iron_helmet")
		.equip(EquipmentSlot.CHEST, "minecraft:chainmail_chestplate")
		.equip(EquipmentSlot.MAINHAND, "minecraft:iron_shovel");

	// The helmet keeps thralls from burning in daylight.
	static final MobType T1_THRALL = MobType.define("grave_thrall", EntityTypes.ZOMBIE)
		.name("Grave Thrall").level(20).hp(300).damage(Gear.G1.raw(8)).scale(1.1)
		.equip(EquipmentSlot.HEAD, "minecraft:leather_helmet");

	static final MobType T2_THRALL = MobType.define("grave_thrall_ii", EntityTypes.ZOMBIE)
		.name("Grave Thrall II").level(40).hp(500).damage(Gear.G2.raw(8)).scale(1.1)
		.equip(EquipmentSlot.HEAD, "minecraft:leather_helmet");

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("grave_silt", 8, 16, 1),
		Loot.drop("enchanted_rotten_flesh", 1, 2, 1),
		Loot.scaled("rot_tusk", 1, 1, 0.35),
		Loot.rare("grave_core", 0.04),
		Loot.rare("pet_ashen_pup", 0.004));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("grave_silt", 24, 40, 1),
		Loot.drop("rot_tusk", 2, 3, 1),
		Loot.scaled("grave_core", 1, 1, 0.30),
		Loot.rare("tyrant_heartstone", 0.03),
		Loot.rare(Slayers.book("leeching", 3), 0.02),
		Loot.rare("pet_ashen_pup", 0.01));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G1, 2_000, 80, 25, 500, T1_BOSS, T1_LOOT, GraveTyrant::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G2, 15_000, 120, 150, 4_000, T2_BOSS, T2_LOOT, GraveTyrant::new);

	private ZombieSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.ZOMBIE, "Zombie")
			.boss("The Grave Tyrant")
			.colour(ROT, BossEvent.BossBarColor.GREEN)
			.icon(Items.ROTTEN_FLESH)
			.combat(5)
			.common("grave_silt")
			.tiers(T1, T2));
	}

	/** The move table of a tier, for tests. */
	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(SLAM, FURY_SLAM, BREATH, RAISE, CHARGE) : List.of(SLAM, FURY_SLAM, BREATH, RAISE, CHARGE, TOMB, RITES);
	}

	static final class GraveTyrant extends SlayerFight {
		private final MobType thrall;
		private final int thrallCap;

		GraveTyrant(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			thrall = second ? T2_THRALL : T1_THRALL;
			// Second-tier thralls hit hard and take three swings each, so only a full set of four is ever up at once.
			thrallCap = second ? 4 : THRALL_CAP;
			basicAttack(pct(12), 1.6);

			use(SLAM, raw -> Moves.slam(SLAM.name(), 4, raw).range(0, 7).when(fight -> fight.phase() < 2));
			use(FURY_SLAM, raw -> Moves.slam(FURY_SLAM.name(), 4, raw).range(0, 7).fromPhase(2));
			use(BREATH, this::rotBreath);
			use(RAISE, raw -> raiseTheDead());
			use(CHARGE, raw -> Moves.charge(CHARGE.name(), 12, 2, raw, Kit.blocks(5), 1.5));
			phase(0.5, this::rottingFury);
			if (second) {
				use(TOMB, raw -> Moves.nova(TOMB.name(), 3, 8, raw).range(0, 10));
				Move rites = use(RITES, raw -> lastRites(raw).fromPhase(3));
				phase(0.3, () -> castNext(rites));
			}
		}

		@Override
		protected void dress() {
			Body body = Body.on(boss())
				.block(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 1.9, 2.6, 0.9, 1.5f, 2.2f, 0.4f)
				.block(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 1.9, 3.85, 0.9, 1.1f, 0.5f, 0.45f)
				.block(Blocks.BONE_BLOCK.defaultBlockState(), 1.9, 2.8, 1.12, 0.2f, 1.0f, 0.1f)
				.block(Blocks.BONE_BLOCK.defaultBlockState(), 1.9, 3.0, 1.12, 0.7f, 0.2f, 0.1f)
				.block(Blocks.MOSS_BLOCK.defaultBlockState(), -1.2, 4.2, 0, 0.9f, 0.5f, 0.9f)
				.block(Blocks.MOSS_BLOCK.defaultBlockState(), 1.2, 4.2, 0, 0.9f, 0.5f, 0.9f);
			body.start();
			onCleanup(body::stop);
		}

		private void rottingFury() {
			AttributeInstance speed = boss().getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.addOrReplacePermanentModifier(new AttributeModifier(Ids.of("rotting_fury"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&2Rotting Fury. It moves faster now.");
			}
		}

		/** Six percent a pulse for four pulses through the cone, with Hunger on whoever stays in it. */
		private Move rotBreath(double raw) {
			return Move.of(BREATH.name(), (fight, target, windup) -> {
				Mob boss = fight.boss();
				ServerLevel level = fight.level();
				Vec3 from = boss.position();
				Vec3 direction = Kit.flat(target.position().subtract(from));
				fight.face(from.add(direction));
				fight.cue(SoundEvents.ENDER_DRAGON_GROWL, 0.6f);
				Telegraph marker = Telegraph.cone(level, from, direction, 60, 7, windup, ROT);
				fight.mark(marker, () -> {
					Vec3 mouth = from.add(0, boss.getBbHeight() * 0.75, 0);
					for (int pulse = 0; pulse < BREATH_PULSES; pulse++) {
						fight.after(pulse * 10 + 1, () -> {
							for (int i = -1; i <= 1; i++) {
								Vec3 ray = Kit.rotate(direction, Math.toRadians(20) * i).scale(7);
								Sfx.line(level, mouth, from.add(ray).add(0, 0.8, 0), ParticleTypes.SNEEZE, 0.8);
							}
							for (ServerPlayer player : fight.hit(marker, raw, 0.3, from)) {
								Kit.effect(player, MobEffects.HUNGER, HUNGER_TICKS, 1);
							}
						});
					}
				});
			}).range(0, 9).recovery(2.2);
		}

		/** Four graves open on a ring around the boss; whatever is not killed in time keeps walking. */
		private Move raiseTheDead() {
			return Move.of(RAISE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 around = fight.boss().position();
				fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.7f);
				double start = level.getRandom().nextDouble() * Math.PI * 2;
				for (int i = 0; i < 4; i++) {
					double angle = start + i * Math.PI / 2;
					Vec3 spot = Kit.ground(level, around.x + Math.cos(angle) * 6, around.z + Math.sin(angle) * 6, around.y);
					Telegraph marker = Telegraph.circle(level, spot, 1, windup, GRAVE_DIRT);
					fight.mark(marker, () -> {
						if (Mobs.ownedBy(fight.owner()).size() - 1 >= thrallCap) {
							return;
						}
						Mob mob = Mobs.spawn(thrall, level, spot, fight.owner());
						ServerPlayer victim = Kit.nearest(fight.present(), spot);
						if (victim != null) {
							mob.setTarget(victim);
						}
						level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), spot.x, spot.y + 0.3, spot.z, 24, 0.5, 0.4, 0.5, 0.1);
						Sfx.play(level, spot, SoundEvents.GRAVEL.breakSound().orElseThrow().value(), 1.5f, 0.6f);
					});
				}
			}).when(fight -> Mobs.ownedBy(fight.owner()).size() - 1 <= thrallCap - 4);
		}

		/** Spike circles walk from the boss toward each player, one every 12 ticks, while it stands rooted. */
		private Move lastRites(double raw) {
			return Move.of(RITES.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.WITHER_SPAWN, 1.4f);
				for (int step = 0; step < RITES_SPIKES; step++) {
					double along = (step + 1.0) / RITES_SPIKES;
					fight.after(step * RITES_GAP_TICKS, () -> {
						Vec3 from = fight.boss().position();
						for (ServerPlayer player : List.copyOf(fight.present())) {
							Vec3 point = from.lerp(player.position(), along);
							Vec3 spot = Kit.ground(level, point.x, point.z, player.getY());
							Telegraph marker = Telegraph.circle(level, spot, 1.5, windup, Kit.RED);
							fight.mark(marker, () -> {
								fight.hit(marker, raw, 0.5, spot);
								Erupt.spikes(level, spot, 1.4, 7, Blocks.BONE_BLOCK.defaultBlockState(), Erupt.Options.DEFAULT);
							});
						}
					});
				}
			}).recovery(2.2);
		}
	}
}
