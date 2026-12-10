package com.civilcraft.slayer.family;

import com.civilcraft.core.Ids;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.slayer.Body;
import com.civilcraft.slayer.Gear;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.slayer.SlayerFamily;
import com.civilcraft.slayer.SlayerFight;
import com.civilcraft.slayer.SlayerTier;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Warden slayer: The Deepsworn, a sculk-armoured warden with a glowing resonator. */
public final class WardenSlayer {
	static final MoveSpec LANCE = new MoveSpec("Sonic Lance", 24, 50, 10);
	static final MoveSpec STOMP = new MoveSpec("Seismic Stomp", 20, 35, 9);
	static final MoveSpec ECHO = new MoveSpec("Echo Hunt", 30, 40, 24);
	static final MoveSpec BLOOM = new MoveSpec("Sculk Bloom", 30, 10, 15);
	static final MoveSpec CASCADE = new MoveSpec("Resonance Cascade", 30, 30, 20);
	static final MoveSpec CALLS = new MoveSpec("The Deep Calls", 36, 60, 0);

	private static final int SCULK = 0x0D8F8F;
	private static final int LOW_Y = -20;
	private static final int RING_III = 3;
	private static final double WARDEN_KILL_CHARGE = 20;
	private static final double TIERED_CHARGE = 3;
	private static final double DEEP_COMMON_CHANCE = 0.02;
	private static final double LANCE_LENGTH = 20;
	private static final int FURY_LANCES = 3;
	private static final int LANCE_GAP_TICKS = 12;
	private static final double STOMP_RADIUS = 5;
	private static final double LAUNCH = 0.75;
	private static final int HUNT_TICKS = 120;
	private static final int HUNT_BEAT_TICKS = 4;
	private static final int HUNT_CHARGE_GAP_TICKS = 48;
	private static final int HUNT_CHARGE_WINDUP_TICKS = 16;
	private static final double HUNT_CHARGE_LENGTH = 16;
	private static final int BLOOM_PATCHES = 4;
	private static final double BLOOM_RADIUS = 3;
	private static final int BLOOM_TICKS = 120;
	private static final int DARKNESS_TICKS = 40;
	private static final int SHELLS = 3;
	private static final int SHELL_GAP_TICKS = 20;
	private static final int SHELL_TICKS = 45;
	private static final double SHELL_SPEED = 0.4;
	private static final int CALL_TICKS = 160;
	private static final int CALL_GAP_TICKS = 56;
	private static final int CALL_FOLLOW_TICKS = 24;
	private static final double CALL_RADIUS = 4;
	private static final double SINK_DEPTH = 6;

	static final MobType T1_BOSS = MobType.define("deepsworn", EntityTypes.WARDEN)
		.name("The Deepsworn").level(40).hp(90_000).damage(Gear.G3.raw(12)).defense(20).scale(1.3);

	static final MobType T2_BOSS = MobType.define("deepsworn_ii", EntityTypes.WARDEN)
		.name("The Deepsworn II").level(60).hp(450_000).damage(Gear.G4.raw(12)).defense(0).scale(1.3);

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("deep_residue", 8, 16, 1),
		Loot.scaled("sculk_tendon", 1, 1, 0.35),
		Loot.rare("deepsworn_core", 0.04));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("deep_residue", 24, 40, 1),
		Loot.drop("sculk_tendon", 2, 3, 1),
		Loot.scaled("deepsworn_core", 1, 1, 0.20),
		Loot.rare("deepsworn_heartstone", 0.02),
		Loot.rare(Slayers.book("fidelity", 5), 0.02));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G3, 50_000, 40, 80, 12_000, T1_BOSS, T1_LOOT, Deepsworn::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G4, 400_000, 60, 400, 60_000, T2_BOSS, T2_LOOT, Deepsworn::new);

	private WardenSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.WARDEN, "Warden")
			.boss("The Deepsworn")
			.colour(SCULK, BossEvent.BossBarColor.BLUE)
			.icon(Items.SCULK_CATALYST)
			.combat(30)
			.requires(3, "piglin")
			.common("deep_residue")
			.kills(WardenSlayer::charge)
			.hint("Kill hostiles in the Deep Dark, or far down from ring III out.")
			.tiers(T1, T2));
	}

	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(LANCE, STOMP, ECHO, BLOOM) : List.of(LANCE, STOMP, ECHO, BLOOM, CASCADE, CALLS);
	}

	/** Any hostile killed in the Deep Dark, or deep underground from ring III out, charges the quest; a warden is worth twenty. */
	static SlayerFamily.Kill charge(LivingEntity mob, MobProfile profile) {
		if (!(mob instanceof Enemy) || !(mob.level() instanceof ServerLevel level)) {
			return null;
		}
		BlockPos at = mob.blockPosition();
		boolean deepDark = level.getBiome(at).is(Biomes.DEEP_DARK);
		boolean deepDown = mob.getY() < LOW_Y && Danger.ring(Danger.distance(level, at)).index() >= RING_III;
		if (!deepDark && !deepDown) {
			return null;
		}
		if (mob.getType() == EntityTypes.WARDEN) {
			return new SlayerFamily.Kill(WARDEN_KILL_CHARGE, 0);
		}
		return profile.tier() > 0 ? new SlayerFamily.Kill(TIERED_CHARGE, 0) : new SlayerFamily.Kill(1, DEEP_COMMON_CHANCE);
	}

	static final class Deepsworn extends SlayerFight {
		private final List<Telegraph> patches = new ArrayList<>();
		private boolean immune;
		private ServerPlayer loudest;
		private Vec3 noiseAt;
		private int loudness;

		Deepsworn(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			basicAttack(pct(12), 1.6);

			use(LANCE, raw -> sonicLance(raw).range(0, LANCE_LENGTH));
			use(STOMP, raw -> seismicStomp(raw).range(0, 8));
			use(ECHO, raw -> echoHunt(raw).range(0, 30));
			use(BLOOM, raw -> sculkBloom(raw).range(0, 26));
			phase(0.5, this::deepSilence);
			if (second) {
				use(CASCADE, raw -> resonanceCascade(raw).range(0, 14));
				Move calls = build(CALLS, this::deepCalls);
				phase(0.25, () -> castNext(calls));
			}
		}

		@Override
		protected void dress() {
			Body body = Body.on(boss())
				.block(Blocks.SCULK.defaultBlockState(), 1.3, 3.2, 0, 0.9f, 0.6f, 1.0f)
				.block(Blocks.SCULK.defaultBlockState(), -1.3, 3.2, 0, 0.9f, 0.6f, 1.0f)
				.block(Blocks.SCULK_CATALYST.defaultBlockState(), 0, 2.4, 0.62, 0.7f, 0.7f, 0.2f)
				.block(Blocks.SCULK.defaultBlockState(), 0, 3.5, -0.7, 0.5f, 1.4f, 0.4f);
			if (tier().number() >= 2) {
				body.block(Blocks.SCULK_SENSOR.defaultBlockState(), 0.8, 4.0, -0.5, 0.5f, 0.5f, 0.5f)
					.block(Blocks.SCULK_SENSOR.defaultBlockState(), -0.8, 4.0, -0.5, 0.5f, 0.5f, 0.5f);
			}
			body.start();
			onCleanup(body::stop);
			after(20, this::anger);
		}

		@Override
		protected double damageTakenScale() {
			return immune ? 0 : 1;
		}

		/** A warden fights whoever it is angry at, so the fight keeps its anger pointed at the nearest participant. */
		private void anger() {
			Warden warden = (Warden) boss();
			ServerPlayer nearest = Kit.nearest(present(), warden.position());
			if (nearest != null && !warden.isNoAi()) {
				warden.increaseAngerAt(nearest, 150, false);
				if (!(warden.getTarget() instanceof ServerPlayer)) {
					warden.setAttackTarget(nearest);
				}
			}
			after(20, this::anger);
		}

		private static Vec3 chest(BossFight fight) {
			return fight.boss().position().add(0, fight.boss().getBbHeight() * 0.65, 0);
		}

		/** One lance; from the second phase three, re-aimed and telegraphed afresh twelve ticks apart. */
		private Move sonicLance(double raw) {
			return Move.of(LANCE.name(), (fight, target, windup) -> {
				int count = fight.phase() >= 2 ? FURY_LANCES : 1;
				for (int i = 0; i < count; i++) {
					fight.after(i * LANCE_GAP_TICKS, () -> lance(fight, target, windup, raw));
				}
			}).recovery(1.4);
		}

		private void lance(BossFight fight, LivingEntity target, int windup, double raw) {
			Mob boss = fight.boss();
			fight.face(target.position());
			fight.cue(SoundEvents.WARDEN_SONIC_CHARGE, 0.8f);
			Kit.fan(fight, boss.position(), target.position(), 1, 0, LANCE_LENGTH, 2, windup, Kit.RED, raw, boss.getBbHeight() * 0.65);
			Sfx.play(level, boss.position(), SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.9f);
		}

		/** Hits hard and throws whoever it catches three blocks up. */
		private Move seismicStomp(double raw) {
			return Move.of(STOMP.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 at = fight.boss().position();
				fight.cue(SoundEvents.WARDEN_ATTACK_IMPACT, 0.7f);
				Telegraph marker = Telegraph.circle(level, at, STOMP_RADIUS, windup, Kit.RED);
				fight.mark(marker, () -> {
					for (ServerPlayer player : fight.hit(marker, raw, 0.5, at)) {
						player.setDeltaMovement(player.getDeltaMovement().x, LAUNCH, player.getDeltaMovement().z);
						player.needsSync = true;
					}
					Shockwave.ring(level, at, STOMP_RADIUS + 1, Shockwave.Options.DEFAULT);
					Sfx.play(level, at, SoundEvents.WARDEN_ATTACK_IMPACT, 2f, 0.5f);
				});
			}).recovery(0.8);
		}

		/**
		 * It listens for six seconds. Sprinting and attacking make noise; every 48 ticks it charges the loudest spot it
		 * heard since the last charge, with sixteen ticks of warning. Stand still and quiet and it charges nothing.
		 */
		private Move echoHunt(double raw) {
			return Move.of(ECHO.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.WARDEN_ROAR, 1.2f);
				Telegraph shriek = Telegraph.ring(level, fight.boss().position(), 1.5, 4, windup, SCULK);
				fight.mark(shriek, () -> {
					loudest = null;
					noiseAt = null;
					loudness = 0;
					for (int t = 0; t < HUNT_TICKS; t += HUNT_BEAT_TICKS) {
						fight.after(t + 1, this::listen);
					}
					for (int t = 0; t < HUNT_TICKS - HUNT_CHARGE_WINDUP_TICKS; t += HUNT_CHARGE_GAP_TICKS) {
						fight.after(t + HUNT_BEAT_TICKS, () -> huntCharge(fight, raw));
					}
				});
			}).recovery((HUNT_TICKS + 8) / 20.0);
		}

		private void listen() {
			for (ServerPlayer player : present()) {
				int noise = player.isSwinging() ? 2 : player.isSprinting() ? 1 : 0;
				if (noise > 0 && noise >= loudness) {
					loudness = noise;
					loudest = player;
					noiseAt = player.position();
				}
			}
		}

		private void huntCharge(BossFight fight, double raw) {
			if (noiseAt == null) {
				return;
			}
			ServerLevel level = fight.level();
			Mob boss = fight.boss();
			Vec3 from = boss.position();
			Vec3 direction = Kit.flat(noiseAt.subtract(from));
			Vec3 to = from.add(direction.scale(HUNT_CHARGE_LENGTH));
			noiseAt = null;
			loudness = 0;
			fight.face(to);
			Sfx.play(level, from, SoundEvents.WARDEN_TENDRIL_CLICKS, 2f, 0.8f);
			Telegraph marker = Telegraph.line(level, from, to, 2, HUNT_CHARGE_WINDUP_TICKS, Kit.RED);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, Kit.blocks(4), from);
				Vec3 step = direction.scale(HUNT_CHARGE_LENGTH / 8);
				for (int i = 1; i <= 8; i++) {
					fight.after(i, () -> {
						boss.move(MoverType.SELF, step);
						level.sendParticles(ParticleTypes.SCULK_SOUL, boss.getX(), boss.getY() + 0.5, boss.getZ(), 4, 0.5, 0.3, 0.5, 0.02);
					});
				}
			});
		}

		/** Four patches of sculk spread near the target and burn whoever stands on them for six seconds. */
		private Move sculkBloom(double raw) {
			return Move.of(BLOOM.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.7f);
				for (int i = 0; i < BLOOM_PATCHES; i++) {
					double angle = level.getRandom().nextDouble() * Math.PI * 2;
					double reach = Math.sqrt(level.getRandom().nextDouble()) * 5;
					Vec3 spot = Kit.ground(level, target.getX() + Math.cos(angle) * reach, target.getZ() + Math.sin(angle) * reach, target.getY());
					fight.mark(Telegraph.circle(level, spot, BLOOM_RADIUS - 0.7, windup, SCULK), () -> patch(fight, spot, raw));
				}
			});
		}

		private void patch(BossFight fight, Vec3 spot, double raw) {
			Telegraph marker = fight.mark(Telegraph.circle(level, spot, BLOOM_RADIUS, BLOOM_TICKS, SCULK), () -> {
			});
			patches.removeIf(p -> p.ticksLeft() == 0);
			patches.add(marker);
			for (int t = 20; t < BLOOM_TICKS; t += 20) {
				fight.after(t, () -> {
					for (ServerPlayer player : fight.present()) {
						if (marker.contains(player.position())) {
							Damage.deal(player, fight.boss(), Hit.mob(fight.damage(raw)).knockback(0));
							Kit.effect(player, MobEffects.DARKNESS, DARKNESS_TICKS, 0);
						}
					}
				});
			}
		}

		private boolean onSculk(ServerPlayer player) {
			for (Telegraph patch : patches) {
				if (patch.ticksLeft() > 0 && patch.contains(player.position())) {
					return true;
				}
			}
			return level.getBlockState(player.blockPosition().below()).is(Blocks.SCULK);
		}

		/** Three shells roll out a second apart. Sneaking as one passes halves it; sculk underfoot doubles it. */
		private Move resonanceCascade(double raw) {
			return Move.of(CASCADE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 at = fight.boss().position().add(0, 1, 0);
				fight.cue(SoundEvents.WARDEN_SONIC_CHARGE, 0.6f);
				fight.mark(Telegraph.circle(level, fight.boss().position(), 3, windup, SCULK), () -> {
					for (int shell = 0; shell < SHELLS; shell++) {
						fight.after(shell * SHELL_GAP_TICKS + 1, () -> shell(fight, at, raw));
					}
				});
			}).recovery(2.4);
		}

		private void shell(BossFight fight, Vec3 at, double raw) {
			ServerLevel level = fight.level();
			Set<UUID> struck = new HashSet<>();
			Sfx.play(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.6f);
			for (int t = 1; t <= SHELL_TICKS; t++) {
				double radius = SHELL_SPEED * t;
				fight.after(t, () -> {
					if (radius * 2 < 6 || (int) (radius * 2.5) % 3 == 0) {
						Sfx.sphere(level, at, radius, ParticleTypes.SCULK_SOUL, (int) (radius * 8) + 12);
					}
					for (ServerPlayer player : fight.present()) {
						double distance = player.position().add(0, 1, 0).distanceTo(at);
						if (Math.abs(distance - radius) <= 1.2 && struck.add(player.getUUID())) {
							double scale = (player.isShiftKeyDown() ? 0.5 : 1) * (onSculk(player) ? 2 : 1);
							Damage.deal(player, fight.boss(), Hit.mob(fight.damage(raw * scale)).knockback(0));
						}
					}
				});
			}
		}

		private void deepSilence() {
			for (ServerPlayer player : present()) {
				Kit.effect(player, MobEffects.DARKNESS, 60, 0);
				Txt.actionBar(player, "&3Deep Silence");
			}
			AttributeInstance speed = boss().getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.addOrReplacePermanentModifier(new AttributeModifier(Ids.of("deep_silence"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		}

		/** The Deepsworn sinks into the ground, untouchable, and three circles follow the target and lock, one after another. */
		private Move deepCalls(double raw) {
			return Move.of(CALLS.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				Vec3 home = boss.position();
				fight.cue(SoundEvents.WARDEN_ROAR, 0.7f);
				immune = true;
				boss.setNoGravity(true);
				boss.noPhysics = true;
				boss.teleportTo(home.x, home.y - SINK_DEPTH, home.z);
				Shockwave.ring(level, home, 4, Shockwave.Options.DEFAULT);
				for (int k = 0; k < 3; k++) {
					fight.after(k * CALL_GAP_TICKS + CALL_FOLLOW_TICKS, () -> lockCircle(fight, target, windup - CALL_FOLLOW_TICKS, raw));
					for (int t = 1; t < CALL_FOLLOW_TICKS; t += 2) {
						fight.after(k * CALL_GAP_TICKS + t, () -> Sfx.circle(level, Kit.ground(level, target.getX(), target.getZ(), target.getY()).add(0, 0.15, 0), CALL_RADIUS, ParticleTypes.SCULK_SOUL, 36));
					}
				}
				fight.after(CALL_TICKS, () -> {
					immune = false;
					boss.noPhysics = false;
					boss.setNoGravity(false);
					boss.teleportTo(home.x, home.y, home.z);
					Shockwave.ring(level, home, 6, Shockwave.Options.DEFAULT);
					Sfx.play(level, home, SoundEvents.WARDEN_EMERGE, 2f, 1f);
				});
			}).recovery((CALL_TICKS - CALLS.windupTicks() + 2) / 20.0);
		}

		private void lockCircle(BossFight fight, LivingEntity target, int ticks, double raw) {
			Vec3 spot = Kit.ground(level, target.getX(), target.getZ(), target.getY());
			Telegraph marker = Telegraph.circle(level, spot, CALL_RADIUS, ticks, Kit.RED);
			Sfx.play(level, spot, SoundEvents.WARDEN_TENDRIL_CLICKS, 2f, 0.6f);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 1.0, spot);
				Beam.sky(level, spot, 10, SCULK);
				Shockwave.ring(level, spot, CALL_RADIUS + 1, Shockwave.Options.DEFAULT);
			});
		}
	}
}
