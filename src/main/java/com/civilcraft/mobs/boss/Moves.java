package com.civilcraft.mobs.boss;

import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Meteor;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Shockwave;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Tether;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * Ready-made moves for the common attack shapes. Each returns a {@link Move} with sensible timings that the boss
 * can tune further: {@code Moves.slam("Grave Slam", 6, 900).cooldown(9).windup(1.4)}. Damage is HP before the
 * victim's defense; the fight adds its enrage bonus. Every move telegraphs on the ground, plays a wind-up sound and
 * keeps the boss still or moving along the marked path.
 */
public final class Moves {
	public static final int RED = 0xFF3322;
	public static final int ORANGE = 0xFFAA22;
	public static final int PURPLE = 0xB04CFF;

	private Moves() {
	}

	/** Circle around the boss; it hops and slams down as the marker fills. */
	public static Move slam(String name, double radius, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			Vec3 at = boss.position();
			fight.cue(SoundEvents.RAVAGER_ROAR, 0.7f);
			Telegraph marker = Telegraph.circle(fight.level(), at, radius, windup, RED);
			fight.after(windup - 6, () -> boss.setDeltaMovement(0, 0.5, 0));
			fight.mark(marker, () -> {
				fight.hit(marker, damage, 0.9, at);
				Shockwave.ring(fight.level(), at, radius, Shockwave.Options.DEFAULT);
			});
		}).range(0, radius).cooldown(8).windup(1.4);
	}

	/** Ring around the boss with a safe hole in the middle: get in close or get out. */
	public static Move nova(String name, double innerRadius, double outerRadius, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			Vec3 at = fight.boss().position();
			fight.cue(SoundEvents.WARDEN_SONIC_CHARGE, 0.8f);
			Telegraph marker = Telegraph.ring(fight.level(), at, innerRadius, outerRadius, windup, ORANGE);
			fight.mark(marker, () -> {
				fight.hit(marker, damage, 1.0, at);
				Shockwave.ring(fight.level(), at, outerRadius, Shockwave.Options.DEFAULT);
			});
		}).cooldown(12).windup(1.6);
	}

	/** A lane toward the target; when it fills the boss dashes down it. */
	public static Move charge(String name, double length, double width, double damage) {
		return charge(name, length, width, damage, 1.2, 0);
	}

	/**
	 * A charge that stuns the boss for {@code stunSeconds} if the dash ends against a tree or wall; 0 for no stun.
	 * {@code knockback} is the strength passed to {@code Damage.knockback} (about 2.5 blocks per point).
	 */
	public static Move charge(String name, double length, double width, double damage, double knockback, double stunSeconds) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			Vec3 from = boss.position();
			Vec3 direction = flat(target.position().subtract(from));
			Vec3 to = from.add(direction.scale(length));
			fight.face(to);
			fight.cue(SoundEvents.RAVAGER_ROAR, 1.1f);
			Telegraph marker = Telegraph.line(fight.level(), from, to, width, windup, RED);
			fight.mark(marker, () -> {
				fight.hit(marker, damage, knockback, from);
				int steps = 8;
				Vec3 step = direction.scale(length / steps);
				for (int i = 0; i < steps; i++) {
					boolean last = i == steps - 1;
					fight.after(i + 1, () -> {
						boss.move(MoverType.SELF, step);
						fight.level().sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 0.3, boss.getZ(), 4, 0.4, 0.1, 0.4, 0.02);
						if (last && stunSeconds > 0 && boss.horizontalCollision) {
							fight.stun((int) Math.round(stunSeconds * 20));
						}
					});
				}
			});
		}).range(4, length).cooldown(10).windup(1.2).recovery(0.6);
	}

	/** A cone in front of the boss toward the target. */
	public static Move breath(String name, double angleDegrees, double length, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			Vec3 from = boss.position();
			Vec3 direction = flat(target.position().subtract(from));
			fight.face(from.add(direction));
			fight.cue(SoundEvents.ENDER_DRAGON_GROWL, 1.2f);
			Telegraph marker = Telegraph.cone(fight.level(), from, direction, angleDegrees, length, windup, ORANGE);
			fight.mark(marker, () -> {
				fight.hit(marker, damage, 0.6, from);
				Vec3 mouth = from.add(0, boss.getBbHeight() * 0.7, 0);
				double half = Math.toRadians(angleDegrees / 2);
				for (int i = -2; i <= 2; i++) {
					Vec3 ray = rotate(direction, half * i / 2).scale(length);
					Sfx.line(fight.level(), mouth, from.add(ray).add(0, 0.5, 0), ParticleTypes.FLAME, 0.6);
				}
				Sfx.play(fight.level(), from, SoundEvents.BLAZE_SHOOT.value(), 2f, 0.6f);
			});
		}).range(0, length).cooldown(10).windup(1.2);
	}

	/** Meteors on up to {@code count} participants' positions, landing one after another. */
	public static Move barrage(String name, int count, double radius, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			ServerLevel level = fight.level();
			fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.6f);
			List<ServerPlayer> targets = new ArrayList<>(fight.present());
			for (int i = 0; i < count && !targets.isEmpty(); i++) {
				ServerPlayer victim = targets.get(i % targets.size());
				Vec3 spot = victim.position();
				int delay = windup + i * 6;
				Telegraph marker = Telegraph.circle(level, spot, radius, delay, RED);
				int fall = Math.min(Meteor.Options.DEFAULT.ticks(), delay - 2);
				Meteor.Options options = new Meteor.Options(fall, 30, 8, (float) Math.min(2.4, radius * 0.6),
					Meteor.Options.DEFAULT.block(), Meteor.Options.DEFAULT.colour());
				fight.after(delay - fall - 1, () -> Meteor.fall(level, spot, options, () -> {
				}));
				fight.mark(marker, () -> fight.hit(marker, damage, 0.6, spot));
			}
		}).cooldown(14).windup(1.6).recovery(1);
	}

	/** Bolts along lanes toward several participants at once. */
	public static Move volley(String name, int count, double width, double length, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			ServerLevel level = fight.level();
			Vec3 from = boss.position();
			fight.cue(SoundEvents.WITHER_SHOOT, 0.7f);
			List<ServerPlayer> targets = fight.present();
			for (int i = 0; i < count && i < targets.size(); i++) {
				Vec3 direction = flat(targets.get(i).position().subtract(from));
				Vec3 to = from.add(direction.scale(length));
				Telegraph marker = Telegraph.line(level, from, to, width, windup, PURPLE);
				fight.mark(marker, () -> {
					fight.hit(marker, damage, 0.4, from);
					Beam.fire(level, from.add(0, boss.getBbHeight() * 0.6, 0), to.add(0, 1, 0), Beam.Options.DEFAULT.withColour(PURPLE));
				});
			}
		}).range(3, length).cooldown(9).windup(1.2);
	}

	/** {@code count} adds rise from marked spots around the boss; never more than {@code maxAlive} at once. */
	public static Move summon(String name, MobType add, int count, int maxAlive) {
		return Move.of(name, (fight, target, windup) -> {
			ServerLevel level = fight.level();
			Vec3 around = fight.boss().position();
			fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 1f);
			int room = Math.max(0, maxAlive - (Mobs.ownedBy(fight.owner()).size() - 1));
			for (int i = 0; i < Math.min(count, room); i++) {
				double angle = level.getRandom().nextDouble() * Math.PI * 2;
				double distance = 3 + level.getRandom().nextDouble() * 3;
				Vec3 spot = around.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
				Telegraph marker = Telegraph.circle(level, spot, 1.2, windup, PURPLE);
				fight.mark(marker, () -> {
					Mob mob = Mobs.spawn(add, level, spot, fight.owner());
					if (!fight.present().isEmpty()) {
						mob.setTarget(fight.present().get(level.getRandom().nextInt(fight.present().size())));
					}
					level.sendParticles(ParticleTypes.LARGE_SMOKE, spot.x, spot.y + 0.5, spot.z, 20, 0.4, 0.5, 0.4, 0.02);
				});
			}
		}).when(fight -> Mobs.ownedBy(fight.owner()).size() - 1 < maxAlive).cooldown(25).windup(1.5);
	}

	/** The boss crouches, then arcs through the air and lands on the marked spot. */
	public static Move leap(String name, double radius, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			ServerLevel level = fight.level();
			Vec3 from = boss.position();
			Vec3 to = target.position();
			fight.face(to);
			fight.cue(SoundEvents.RAVAGER_ROAR, 0.9f);
			Telegraph marker = Telegraph.circle(level, to, radius, windup, RED);
			int flight = Math.min(12, windup - 4);
			double height = 4 + from.distanceTo(to) * 0.25;
			for (int i = 1; i <= flight; i++) {
				double t = (double) i / flight;
				Vec3 point = from.lerp(to, t).add(0, height * 4 * t * (1 - t), 0);
				fight.after(windup - flight + i, () -> boss.teleportTo(point.x, point.y, point.z));
			}
			fight.mark(marker, () -> {
				fight.hit(marker, damage, 1.0, to);
				Shockwave.ring(level, to, radius + 1, Shockwave.Options.DEFAULT);
			});
		}).range(6, 24).cooldown(12).windup(1.5).recovery(0.5);
	}

	/** Marks the target's spot, then the boss vanishes and reappears there striking. */
	public static Move teleportStrike(String name, double radius, double damage) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			ServerLevel level = fight.level();
			Vec3 to = target.position();
			Sfx.play(level, boss.position(), SoundEvents.ENDERMAN_TELEPORT, 2f, 0.5f);
			fight.cue(SoundEvents.ELDER_GUARDIAN_CURSE, 1.4f);
			Telegraph marker = Telegraph.circle(level, to, radius, windup, PURPLE);
			fight.after(windup - 4, () -> level.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 60, 0.6, 1, 0.6, 0.6));
			fight.mark(marker, () -> {
				boss.teleportTo(to.x, to.y, to.z);
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 80, 0.8, 1, 0.8, 0.1);
				Sfx.play(level, to, SoundEvents.ENDERMAN_TELEPORT, 2f, 0.7f);
				fight.hit(marker, damage, 0.8, to);
			});
		}).range(5, 30).cooldown(14).windup(1.3);
	}

	/** A chain to the target; if they are still in range and in sight when it snaps taut they are dragged in. */
	public static Move tether(String name, double range, double damage, double pull) {
		return tether(name, range, damage, pull, Tether.Options.CHAIN);
	}

	public static Move tether(String name, double range, double damage, double pull, Tether.Options style) {
		return Move.of(name, (fight, target, windup) -> {
			Mob boss = fight.boss();
			fight.cue(SoundEvents.CHAIN.placeSound().orElseThrow().value(), 0.6f);
			Tether chain = Tether.link(boss, target, style);
			fight.onCleanup(chain::stop);
			fight.after(windup, () -> {
				chain.stop();
				if (!target.isAlive() || target.distanceTo(boss) > range || !boss.hasLineOfSight(target)) {
					return;
				}
				Sfx.play(fight.level(), target.position(), SoundEvents.CHAIN.placeSound().orElseThrow().value(), 2f, 1.4f);
				if (Damage.deal(target, boss, Hit.mob(fight.damage(damage)).knockback(0))) {
					Vec3 toward = boss.position().subtract(target.position());
					target.setDeltaMovement(flat(toward).scale(pull).add(0, 0.4, 0));
					target.needsSync = true;
				}
			});
		}).range(5, range).cooldown(15).windup(1.2);
	}

	/** A patch of ground at the target's feet that keeps hurting anyone standing in it. */
	public static Move pool(String name, double radius, double seconds, double damagePerSecond) {
		return Move.of(name, (fight, target, windup) -> {
			ServerLevel level = fight.level();
			Vec3 at = target.position();
			fight.cue(SoundEvents.EVOKER_CAST_SPELL, 0.7f);
			Telegraph marker = Telegraph.circle(level, at, radius, windup, PURPLE);
			fight.mark(marker, () -> {
				int pulses = (int) Math.round(seconds * 2);
				for (int i = 0; i < pulses; i++) {
					// Every 10 ticks: exactly when the previous hit's invulnerability window has run out.
					fight.after(i * 10 + 1, () -> {
						Sfx.circle(level, at.add(0, 0.2, 0), radius * 0.95, ParticleTypes.WITCH, (int) (radius * 10));
						Sfx.circle(level, at.add(0, 0.2, 0), radius * 0.5, ParticleTypes.WITCH, (int) (radius * 5));
						fight.hit(marker, damagePerSecond / 2, 0, at);
					});
				}
			});
		}).range(0, 30).cooldown(18).windup(1.2);
	}

	private static Vec3 flat(Vec3 v) {
		Vec3 horizontal = new Vec3(v.x, 0, v.z);
		return horizontal.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : horizontal.normalize();
	}

	private static Vec3 rotate(Vec3 v, double radians) {
		double cos = Math.cos(radians), sin = Math.sin(radians);
		return new Vec3(v.x * cos - v.z * sin, 0, v.x * sin + v.z * cos);
	}
}
