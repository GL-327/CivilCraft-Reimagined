package com.civilcraft.slayer.family;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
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
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Slime slayer: The Mire King, a house-sized slime in a gold-block crown. */
public final class SlimeSlayer {
	// Belly Flop is 12 ticks of following shadow and 24 after the lock, 36 in all: a person needs a second to clear the circle.
	static final MoveSpec FLOP = new MoveSpec("Belly Flop", 36, 45, 10);
	static final MoveSpec SPIT = new MoveSpec("Gel Spit", 20, 20, 7);
	static final MoveSpec BOG = new MoveSpec("Bog Pull", 30, 25, 15);
	static final MoveSpec QUAKE = new MoveSpec("Royal Quake", 30, 25, 13);
	static final MoveSpec CROWNFALL = new MoveSpec("Crownfall", 24, 60, 25);

	private static final int GEL = 0x62D84E;
	private static final int QUICKSAND = 0xB08A4A;
	private static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
	private static final int LOCK_TICKS = 24;
	private static final double FLOP_RADIUS = 5;
	private static final double SPIT_RADIUS = 2.5;
	private static final int PUDDLE_TICKS = 80;
	private static final double BOG_RADIUS = 8;
	private static final int PULL_TICKS = 40;
	private static final double PULL_SPEED = 0.3;
	private static final double QUAKE_SPEED = 0.4;
	private static final int QUAKE_RINGS = 3;
	private static final int QUAKE_GAP_TICKS = 16;
	private static final int QUAKE_TICKS = 50;
	private static final double CROWN_RADIUS = 4;
	private static final int QUICKSAND_TICKS = 120;
	private static final double PRINCE_SHARE = 0.08;
	private static final int PRINCE_SEEK_TICKS = 300;

	// A size-1 slime at scale 6 stands where a size-6 one would, but vanilla's touch damage (which would stack on the
	// fight's own contact hits) only exists above size 1.
	static final MobType T1_BOSS = MobType.define("mire_king", EntityTypes.SLIME)
		.name("The Mire King").level(20).hp(16_000).damage(Gear.G1_PLUS.raw(11)).defense(0).scale(6.0);

	static final MobType T2_BOSS = MobType.define("mire_king_ii", EntityTypes.SLIME)
		.name("The Mire King II").level(40).hp(60_000).damage(Gear.G2_PLUS.raw(11)).defense(0).scale(6.0);

	// The vanilla touch is off for size-1 slimes too, so the princes bite on a timer.
	static final MobType T1_PRINCE = MobType.define("mire_prince", EntityTypes.SLIME)
		.name("Mire Prince").level(20).hp(T1_BOSS.profile().maxHp() * PRINCE_SHARE).damage(Gear.G1_PLUS.raw(8)).scale(2.2)
		.every(20, SlimeSlayer::bite);

	static final MobType T2_PRINCE = MobType.define("mire_prince_ii", EntityTypes.SLIME)
		.name("Mire Prince II").level(40).hp(T2_BOSS.profile().maxHp() * PRINCE_SHARE).damage(Gear.G2_PLUS.raw(8)).scale(2.2)
		.every(20, SlimeSlayer::bite);

	static final Loot T1_LOOT = Loot.of(
		Loot.drop("mire_gel", 8, 16, 1),
		Loot.drop("enchanted_slime_ball", 1, 1, 1),
		Loot.scaled("bog_pearl", 1, 1, 0.35),
		Loot.rare("mire_core", 0.04));

	static final Loot T2_LOOT = Loot.of(
		Loot.drop("mire_gel", 24, 40, 1),
		Loot.drop("bog_pearl", 2, 3, 1),
		Loot.scaled("mire_core", 1, 1, 0.30),
		Loot.rare("mire_heartstone", 0.03),
		Loot.rare(Slayers.book("conduit", 5), 0.02));

	static final SlayerTier T1 = new SlayerTier(1, Gear.G1_PLUS, 3_000, 100, 25, 800, T1_BOSS, T1_LOOT, MireKing::new);
	static final SlayerTier T2 = new SlayerTier(2, Gear.G2_PLUS, 22_000, 150, 150, 6_000, T2_BOSS, T2_LOOT, MireKing::new);

	private SlimeSlayer() {
	}

	static void register() {
		Slayers.register(SlayerFamily.of(Family.SLIME, "Slime")
			.boss("The Mire King")
			.colour(GEL, BossEvent.BossBarColor.GREEN)
			.icon(Items.SLIME_BALL)
			.combat(5)
			.common("mire_gel")
			.tiers(T1, T2));
	}

	static List<MoveSpec> specs(int tier) {
		return tier == 1 ? List.of(FLOP, SPIT, BOG) : List.of(FLOP, SPIT, BOG, QUAKE, CROWNFALL);
	}

	private static void bite(Mob prince) {
		Player victim = prince.level().getNearestPlayer(prince, prince.getBbWidth() / 2 + 1.6);
		if (victim != null && !victim.isCreative() && !victim.isSpectator() && prince.hasLineOfSight(victim)) {
			Damage.deal(victim, prince, Hit.mob(Mobs.profile(prince).damage()));
		}
	}

	/** Ground that slows whoever stands in it. It is a telegraph only so that it hugs the terrain; nothing fires at its end. */
	private static void puddle(BossFight fight, Vec3 spot, double radius, int ticks, int colour, int slowness) {
		Telegraph marker = fight.mark(Telegraph.circle(fight.level(), spot, radius, ticks, colour), () -> {
		});
		for (int t = 1; t < ticks; t += 10) {
			fight.after(t, () -> {
				for (ServerPlayer player : fight.present()) {
					if (marker.contains(player.position())) {
						Kit.effect(player, MobEffects.SLOWNESS, 25, slowness);
					}
				}
			});
		}
	}

	static final class MireKing extends SlayerFight {
		private final MobType prince;

		MireKing(SlayerTier tier, ServerLevel level, Vec3 centre) {
			super(tier, level, centre);
			boolean second = tier.number() >= 2;
			prince = second ? T2_PRINCE : T1_PRINCE;
			// Softer than the catalog's 14%: in bot fights this was the one tier-one boss that killed a geared player in under a minute.
			basicAttack(pct(11), 1.7);

			use(FLOP, raw -> bellyFlop(raw).range(0, 24));
			use(SPIT, raw -> gelSpit(raw).range(3, 26));
			use(BOG, raw -> bogPull(raw).range(0, BOG_RADIUS));
			phase(0.75, this::split);
			phase(0.5, this::split);
			if (second) {
				use(QUAKE, raw -> royalQuake(raw).range(0, 14));
				Move crown = use(CROWNFALL, raw -> crownfall(raw).range(0, 24).fromPhase(4));
				phase(0.3, () -> castNext(crown));
			}
			phase(0.25, this::split);
		}

		@Override
		protected void dress() {
			Body body = Body.on(boss())
				.block(GOLD, 0, 3.25, 0, 2.3f, 0.45f, 2.3f)
				.block(GOLD, 0.9, 3.7, 0.9, 0.45f, 0.7f, 0.45f)
				.block(GOLD, -0.9, 3.7, 0.9, 0.45f, 0.7f, 0.45f)
				.block(GOLD, 0.9, 3.7, -0.9, 0.45f, 0.7f, 0.45f)
				.block(GOLD, -0.9, 3.7, -0.9, 0.45f, 0.7f, 0.45f)
				.block(Blocks.CONCRETE.red().defaultBlockState(), 0, 3.3, 1.17, 0.4f, 0.4f, 0.1f);
			if (tier().number() >= 2) {
				BlockState diamond = Blocks.DIAMOND_BLOCK.defaultBlockState();
				body.block(diamond, 0.9, 4.2, 0.9, 0.3f, 0.3f, 0.3f)
					.block(diamond, -0.9, 4.2, 0.9, 0.3f, 0.3f, 0.3f)
					.block(diamond, 0.9, 4.2, -0.9, 0.3f, 0.3f, 0.3f)
					.block(diamond, -0.9, 4.2, -0.9, 0.3f, 0.3f, 0.3f);
			}
			body.start();
			onCleanup(body::stop);
		}

		/** A shadow trails the target for 20 ticks, locks, and the King arcs high and lands on it. */
		private Move bellyFlop(double raw) {
			return Move.of(FLOP.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				int follow = windup - LOCK_TICKS;
				fight.cue(SoundEvents.SLIME_JUMP, 0.5f);
				for (int t = 1; t < follow; t += 2) {
					fight.after(t, () -> {
						Vec3 under = Kit.ground(level, target.getX(), target.getZ(), target.getY());
						Sfx.circle(level, under.add(0, 0.15, 0), FLOP_RADIUS, ParticleTypes.SQUID_INK, 40);
					});
				}
				fight.after(follow, () -> {
					Vec3 from = boss.position();
					Vec3 spot = Kit.ground(level, target.getX(), target.getZ(), target.getY());
					Telegraph marker = Telegraph.circle(level, spot, FLOP_RADIUS, LOCK_TICKS, Kit.RED);
					Sfx.play(level, spot, SoundEvents.SLIME_SQUISH, 1.5f, 0.5f);
					int flight = LOCK_TICKS - 2;
					double height = 6 + from.distanceTo(spot) * 0.25;
					for (int i = 1; i <= flight; i++) {
						double t = (double) i / flight;
						Vec3 point = from.lerp(spot, t).add(0, height * 4 * t * (1 - t), 0);
						fight.after(i, () -> boss.teleportTo(point.x, point.y, point.z));
					}
					fight.mark(marker, () -> {
						fight.hit(marker, raw, 1.2, spot);
						Shockwave.ring(level, spot, FLOP_RADIUS + 1, Shockwave.Options.DEFAULT);
						Sfx.play(level, spot, SoundEvents.SLIME_DEATH_SMALL, 2f, 0.4f);
					});
				});
			}).recovery(0.8);
		}

		/** Three globs land around the target; each leaves a slowing puddle behind. */
		private Move gelSpit(double raw) {
			return Move.of(SPIT.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				fight.cue(SoundEvents.SLIME_ATTACK, 0.6f);
				for (int i = 0; i < 3; i++) {
					double angle = level.getRandom().nextDouble() * Math.PI * 2;
					double reach = i == 0 ? 0 : 2.5 + level.getRandom().nextDouble() * 2;
					Vec3 spot = Kit.ground(level, target.getX() + Math.cos(angle) * reach, target.getZ() + Math.sin(angle) * reach, target.getY());
					Telegraph marker = Telegraph.circle(level, spot, SPIT_RADIUS, windup, GEL);
					Meteor.Options glob = new Meteor.Options(windup - 3, 12, 3, 0.9f, Blocks.SLIME_BLOCK.defaultBlockState(), GEL);
					fight.after(1, () -> Meteor.fall(level, spot, glob, () -> {
					}));
					fight.mark(marker, () -> {
						fight.hit(marker, raw, 0.3, spot);
						puddle(fight, spot, SPIT_RADIUS, PUDDLE_TICKS, GEL, 1);
					});
				}
			});
		}

		/**
		 * Everything inside eight blocks is dragged toward the King for two seconds, then whoever is within two blocks of
		 * its skin is hit. The pull is 0.3 blocks a tick, a touch more than a sprint, so only a sprint-jump gets out.
		 */
		private Move bogPull(double raw) {
			return Move.of(BOG.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				Vec3 at = boss.position();
				fight.cue(SoundEvents.SLIME_SQUISH, 0.5f);
				fight.mark(Telegraph.circle(level, at, BOG_RADIUS, windup, GEL), () -> {
					for (int t = 1; t <= PULL_TICKS; t++) {
						int tick = t;
						fight.after(t, () -> {
							for (ServerPlayer player : fight.present()) {
								Vec3 toward = at.subtract(player.position());
								double distance = Math.hypot(toward.x, toward.z);
								if (distance <= BOG_RADIUS && distance > boss.getBbWidth() / 2) {
									Vec3 push = Kit.flat(toward).scale(PULL_SPEED);
									player.setDeltaMovement(push.x, player.getDeltaMovement().y, push.z);
									player.needsSync = true;
								}
							}
							if (tick % 4 == 0) {
								Sfx.circle(level, at.add(0, 0.3, 0), BOG_RADIUS * (1 - (double) tick / PULL_TICKS) + 1, ParticleTypes.ITEM_SLIME, 36);
							}
						});
					}
					fight.after(PULL_TICKS + 1, () -> {
						Sfx.play(level, at, SoundEvents.SLIME_ATTACK, 2f, 0.5f);
						for (ServerPlayer player : fight.present()) {
							if (player.distanceTo(boss) <= boss.getBbWidth() / 2 + 2 && Damage.deal(player, boss, Hit.mob(fight.damage(raw)).knockback(0))) {
								Damage.knockback(player, at, Kit.blocks(4));
							}
						}
					});
				});
			}).recovery(2.4);
		}

		/** The ground shakes in three rings sixteen ticks apart; each is a block high, so each wants its own jump. */
		private Move royalQuake(double raw) {
			return Move.of(QUAKE.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Vec3 at = fight.boss().position();
				fight.cue(SoundEvents.WARDEN_SONIC_CHARGE, 0.7f);
				fight.mark(Telegraph.circle(level, at, 3, windup, GEL), () -> {
					for (int ring = 0; ring < QUAKE_RINGS; ring++) {
						fight.after(ring * QUAKE_GAP_TICKS + 1, () -> {
							Sfx.play(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.6f);
							Shockwave.ring(level, at, 4, Shockwave.Options.DEFAULT);
							Kit.wave(fight, at, QUAKE_SPEED, QUAKE_TICKS, raw, ParticleTypes.ITEM_SLIME, player -> {
							});
						});
					}
				});
			}).recovery(2.5);
		}

		/** The King hops up and the crown comes down on the target, leaving quicksand where it lands. */
		private Move crownfall(double raw) {
			return Move.of(CROWNFALL.name(), (fight, target, windup) -> {
				ServerLevel level = fight.level();
				Mob boss = fight.boss();
				Vec3 base = boss.position();
				Vec3 spot = Kit.ground(level, target.getX(), target.getZ(), target.getY());
				fight.cue(SoundEvents.RAVAGER_ROAR, 0.6f);
				for (int i = 1; i < windup; i++) {
					double lift = 4 * Math.sin(Math.PI * i / windup);
					fight.after(i, () -> boss.teleportTo(base.x, base.y + lift, base.z));
				}
				Meteor.Options crown = new Meteor.Options(windup - 3, 14, 2, 2f, GOLD, 0xFFD24A);
				fight.after(1, () -> Meteor.fall(level, spot, crown, () -> {
				}));
				Telegraph marker = Telegraph.circle(level, spot, CROWN_RADIUS, windup, Kit.RED);
				fight.mark(marker, () -> {
					fight.hit(marker, raw, 1.0, spot);
					Shockwave.ring(level, spot, CROWN_RADIUS + 1, Shockwave.Options.DEFAULT);
					puddle(fight, spot, CROWN_RADIUS, QUICKSAND_TICKS, QUICKSAND, 2);
				});
			}).recovery(0.8);
		}

		/** Two princes break off; any that lives to reach the King after fifteen seconds is absorbed and heals him. */
		private void split() {
			Mob king = boss();
			for (int i = 0; i < 2; i++) {
				double angle = level.getRandom().nextDouble() * Math.PI * 2;
				double reach = king.getBbWidth() / 2 + 1.5;
				Vec3 spot = Kit.ground(level, king.getX() + Math.cos(angle) * reach, king.getZ() + Math.sin(angle) * reach, king.getY());
				Mob mob = Mobs.spawn(prince, level, spot, owner());
				ServerPlayer victim = Kit.nearest(present(), spot);
				if (victim != null) {
					mob.setTarget(victim);
				}
				level.sendParticles(ParticleTypes.ITEM_SLIME, spot.x, spot.y + 1, spot.z, 24, 0.6, 0.6, 0.6, 0.1);
				after(PRINCE_SEEK_TICKS, () -> seek(mob));
			}
			Sfx.play(level, king.position(), SoundEvents.SLIME_DEATH_SMALL, 2f, 0.5f);
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&aThe Mire King split. Kill the princes before they get back.");
			}
		}

		private void seek(Mob mob) {
			if (!mob.isAlive()) {
				return;
			}
			Mob king = boss();
			if (mob.distanceTo(king) > king.getBbWidth() / 2 + 1.5) {
				// Slimes steer by their target, not by pathfinding.
				mob.setTarget(king);
				after(5, () -> seek(mob));
				return;
			}
			Damage.heal(king, Vitals.hp(mob));
			Sfx.play(level, king.position().add(0, 2, 0), SoundEvents.SLIME_SQUISH, 2f, 0.6f);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, king.getX(), king.getY() + 2, king.getZ(), 24, 1, 1, 1, 0.1);
			mob.discard();
			for (ServerPlayer player : present()) {
				Txt.actionBar(player, "&cA prince got back. The King healed.");
			}
		}
	}
}
