package com.civilcraft.world.rift;

import com.civilcraft.mobs.MobType;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.mobs.boss.Move;
import com.civilcraft.mobs.boss.Moves;
import com.civilcraft.slayer.Kit;
import com.civilcraft.slayer.MoveSpec;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Tether;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.BossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** A rift's mini-boss: two telegraphed moves, a third from tier III, all tuned from the type's table rows. */
final class RiftGuardian extends BossFight {
	private static final double LEASH = 20;
	private static final int FROST = 0x9FE8FF;
	private static final int THORN = 0x4FBF4F;
	private static final int SAND = 0xE6C25A;
	private static final int BRINE = 0x2FB8A8;
	private static final int EMBER = 0xFF7A33;
	private static final int FEN = 0x8BB03C;

	private final RiftTier tier;
	private final List<Mob> totems = new ArrayList<>();
	private int shieldedUntil;
	private int clock;

	RiftGuardian(RiftType type, RiftTier tier, ServerLevel level, Vec3 centre) {
		super(RiftMobs.guardian(type, tier.number()), level, centre, LEASH);
		this.tier = tier;
		basicAttack(tier.raw(12), 1.6);
		enrageAfter(tier.minutes() * 60 * 0.8);
		emerge(40);
		arenaLingers(40);
		barColour(BossEvent.BossBarColor.PURPLE);
		List<MoveSpec> rows = type.moves(tier.number());
		switch (type) {
			case RIMEFROST -> {
				move(lane(rows.get(0), 14, 2, 0.5, FROST, p -> { }));
				move(nova(rows.get(1), 5, FROST, p -> Kit.effect(p, MobEffects.SLOWNESS, 60, 1)));
				if (rows.size() > 2) {
					move(rain(rows.get(2), 6, 2, 6, FROST, 0, p -> { }));
				}
			}
			case THORNWILD -> {
				move(rows.get(0).tune(Moves.charge(rows.get(0).name(), 16, 3, raw(rows.get(0)), 1.2, 0)));
				move(rain(rows.get(1), 3, 2, 3, THORN, 0, p -> Kit.root(p, 30)));
				if (rows.size() > 2) {
					move(wall(rows.get(2)));
				}
			}
			case SANDGLASS -> {
				move(sandstorm(rows.get(0)));
				move(timeSlip(rows.get(1)));
				if (rows.size() > 2) {
					move(rain(rows.get(2), 3, 3, 5, SAND, 0, p -> Kit.effect(p, MobEffects.SLOWNESS, 80, 3)));
				}
			}
			case TIDEWRACK -> {
				move(lane(rows.get(0), 14, 4, 1.4, BRINE, p -> { }));
				move(undertow(rows.get(1)));
				if (rows.size() > 2) {
					move(rain(rows.get(2), 5, 1.5, 4, BRINE, 0, p -> { }));
				}
			}
			case SCORCHLAND -> {
				move(rain(rows.get(0), 4, 2, 5, EMBER, 0, p -> { }));
				move(rain(rows.get(1), 8, 2, 7, EMBER, 56, p -> { }));
				if (rows.size() > 2) {
					move(heatShield(rows.get(2)));
				}
			}
			case GLOOMFEN -> {
				move(lane(rows.get(0), 18, 1, 0.4, FEN, p -> Kit.effect(p, MobEffects.WEAKNESS, 60, 0)));
				move(spores(rows.get(1)));
				if (rows.size() > 2) {
					move(totems(rows.get(2)));
				}
			}
		}
	}

	private double raw(MoveSpec spec) {
		return tier.raw(spec.percent());
	}

	@Override
	protected double healthScale(int participants) {
		return RiftTier.guardianScale(participants);
	}

	@Override
	protected double damageTakenScale() {
		return clock < shieldedUntil ? 0 : 1;
	}

	@Override
	protected void distributeLoot(Map<UUID, Double> shares, Vec3 at) {
		// The rift pays everyone who took part when it closes.
	}

	@Override
	protected void onTick() {
		clock++;
		if (clock % 20 != 0) {
			return;
		}
		totems.removeIf(t -> !t.isAlive());
		if (!totems.isEmpty()) {
			Damage.heal(boss(), Vitals.maxHp(boss()) * 0.01);
		}
	}

	/** A straight lane toward the target, hit when the marker fills. */
	private Move lane(MoveSpec spec, double length, double width, double knockback, int colour, Consumer<ServerPlayer> effect) {
		return spec.move((fight, target, windup) -> {
			Vec3 from = fight.boss().position();
			Vec3 to = from.add(Kit.flat(target.position().subtract(from)).scale(length));
			fight.face(to);
			fight.cue(SoundEvents.EVOKER_PREPARE_ATTACK, 0.8f);
			Telegraph marker = Telegraph.line(fight.level(), from, to, width, windup, colour);
			fight.mark(marker, () -> {
				Beam.fire(fight.level(), from.add(0, 1.2, 0), to.add(0, 1, 0), Beam.Options.DEFAULT.withColour(colour));
				fight.hit(marker, raw(spec), knockback, from).forEach(effect);
			});
		}).range(0, length);
	}

	/** A ring around the boss that hits everyone inside it. */
	private Move nova(MoveSpec spec, double radius, int colour, Consumer<ServerPlayer> effect) {
		return spec.move((fight, target, windup) -> {
			Vec3 at = fight.boss().position();
			fight.cue(SoundEvents.WARDEN_SONIC_CHARGE, 1f);
			Telegraph marker = Telegraph.circle(fight.level(), at, radius, windup, colour);
			fight.mark(marker, () -> {
				Sfx.circle(fight.level(), at.add(0, 0.3, 0), radius, ParticleTypes.SNOWFLAKE, 40);
				fight.hit(marker, raw(spec), 0.8, at).forEach(effect);
			});
		}).range(0, radius + 4);
	}

	/**
	 * {@code count} circles around the target, all telegraphed at once; {@code spreadTicks} staggers their landing over
	 * that many ticks, so a rain falls one after another instead of together.
	 */
	private Move rain(MoveSpec spec, int count, double radius, double spread, int colour, int spreadTicks, Consumer<ServerPlayer> effect) {
		return spec.move((fight, target, windup) -> {
			ServerLevel level = fight.level();
			fight.cue(SoundEvents.EVOKER_CAST_SPELL, 0.8f);
			for (int i = 0; i < count; i++) {
				double angle = level.getRandom().nextDouble() * Math.PI * 2;
				double reach = i == 0 ? 0 : level.getRandom().nextDouble() * spread;
				Vec3 spot = Kit.ground(level, target.getX() + Math.cos(angle) * reach, target.getZ() + Math.sin(angle) * reach, target.getY());
				int delay = windup + (count > 1 ? spreadTicks * i / (count - 1) : 0);
				Telegraph marker = Telegraph.circle(level, spot, radius, delay, colour);
				fight.mark(marker, () -> {
					Sfx.burst(level, spot.add(0, 0.5, 0), ParticleTypes.CLOUD, 12, 0.1);
					fight.hit(marker, raw(spec), 0.5, spot).forEach(effect);
				});
			}
		});
	}

	/** A row of thorns across the path between the boss and its target. */
	private Move wall(MoveSpec spec) {
		return spec.move((fight, target, windup) -> {
			Vec3 from = fight.boss().position();
			Vec3 toward = Kit.flat(target.position().subtract(from));
			double distance = Math.max(3, from.distanceTo(target.position()) * 0.6);
			Vec3 middle = from.add(toward.scale(distance));
			Vec3 side = Kit.rotate(toward, Math.PI / 2).scale(5);
			fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.9f);
			Telegraph marker = Telegraph.line(fight.level(), middle.subtract(side), middle.add(side), 1.5, windup, THORN);
			fight.mark(marker, () -> {
				Sfx.line(fight.level(), middle.subtract(side), middle.add(side), ParticleTypes.COMPOSTER, 0.5);
				fight.hit(marker, raw(spec), 0.5, from);
			});
		});
	}

	/** Four pulses of sand over two seconds inside a cone. */
	private Move sandstorm(MoveSpec spec) {
		return spec.move((fight, target, windup) -> {
			Vec3 from = fight.boss().position();
			Vec3 direction = Kit.flat(target.position().subtract(from));
			fight.face(from.add(direction));
			fight.cue(SoundEvents.SAND.breakSound().orElseThrow().value(), 0.6f);
			Telegraph marker = Telegraph.cone(fight.level(), from, direction, 70, 8, windup, SAND);
			fight.mark(marker, () -> {
				for (int i = 0; i < 4; i++) {
					fight.after(i * 10, () -> {
						Sfx.line(fight.level(), from.add(0, 1, 0), from.add(direction.scale(8)).add(0, 1, 0), ParticleTypes.CLOUD, 0.6);
						fight.hit(marker, raw(spec), 0.2, from, true);
					});
				}
			});
		}).range(0, 8);
	}

	/** A chain to the target; when it snaps they are put back where they stood when the chain was thrown. */
	private Move timeSlip(MoveSpec spec) {
		return spec.move((fight, target, windup) -> {
			Mob boss = fight.boss();
			Vec3 earlier = target.position();
			fight.cue(SoundEvents.CHAIN.placeSound().orElseThrow().value(), 0.5f);
			Tether chain = Tether.link(boss, target, Tether.Options.CHAIN);
			fight.onCleanup(chain::stop);
			fight.after(windup, () -> {
				chain.stop();
				if (target.isAlive() && boss.distanceTo(target) < 32 && Damage.deal(target, boss, Hit.mob(fight.damage(raw(spec))).knockback(0))) {
					target.teleportTo(earlier.x, earlier.y, earlier.z);
					Sfx.burst(fight.level(), earlier.add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 30, 0.2);
				}
			});
		}).range(4, 32);
	}

	/** A pool of water around the boss that drags everyone in and then crushes them. */
	private Move undertow(MoveSpec spec) {
		return spec.move((fight, target, windup) -> {
			Mob boss = fight.boss();
			Vec3 at = boss.position();
			fight.cue(SoundEvents.ELDER_GUARDIAN_AMBIENT, 0.8f);
			Telegraph marker = Telegraph.circle(fight.level(), at, 6, windup, BRINE);
			fight.mark(marker, () -> {
				for (ServerPlayer player : fight.present()) {
					if (marker.contains(player.position())) {
						Vec3 pull = Kit.flat(at.subtract(player.position())).scale(1.1);
						player.setDeltaMovement(pull.x, 0.3, pull.z);
						player.needsSync = true;
					}
				}
				fight.hit(marker, raw(spec), 0, at);
			});
		}).range(0, 10);
	}

	/** The Matriarch is immune for five seconds and scorches everything within three blocks. */
	private Move heatShield(MoveSpec spec) {
		return spec.move((fight, target, windup) -> {
			Vec3 at = fight.boss().position();
			fight.cue(SoundEvents.BLAZE_AMBIENT, 0.6f);
			Telegraph marker = Telegraph.circle(fight.level(), at, 3, windup, EMBER);
			fight.mark(marker, () -> {
				shieldedUntil = clock + 100;
				for (int i = 0; i < 5; i++) {
					fight.after(i * 20, () -> {
						Vec3 now = fight.boss().position();
						Sfx.sphere(fight.level(), now.add(0, 1, 0), 3, ParticleTypes.FLAME, 40);
						for (ServerPlayer player : fight.present()) {
							if (player.position().distanceToSqr(now) <= 9) {
								Damage.deal(player, fight.boss(), Hit.mob(fight.damage(raw(spec))).knockback(0).ignoringIFrames());
							}
						}
					});
				}
			});
		}).range(0, 8);
	}

	/** A cloud on the target that hurts every second for five. */
	private Move spores(MoveSpec spec) {
		return spec.tune(Moves.pool(spec.name(), 4, 5, raw(spec))).range(0, 24);
	}

	/** Three totems with 2% of the guardian's HP each; while any stands she mends. */
	private Move totems(MoveSpec spec) {
		return spec.move((fight, target, windup) -> {
			ServerLevel level = fight.level();
			fight.cue(SoundEvents.EVOKER_PREPARE_SUMMON, 0.7f);
			for (int i = 0; i < 3; i++) {
				double angle = Math.PI * 2 * i / 3 + level.getRandom().nextDouble();
				Vec3 spot = Kit.ground(level, fight.centre().x + Math.cos(angle) * 10, fight.centre().z + Math.sin(angle) * 10, fight.centre().y);
				Telegraph marker = Telegraph.circle(level, spot, 1.2, windup, FEN);
				fight.mark(marker, () -> {
					Mob totem = Mobs.spawn(MobType.byId(RiftMobs.TOTEM), level, spot, fight.owner());
					totem.setNoAi(true);
					Mobs.setMaxHp(totem, Vitals.maxHp(fight.boss()) * 0.02);
					totem.setHealth(totem.getMaxHealth());
					totems.add(totem);
				});
			}
		}).when(fight -> totems.isEmpty());
	}
}
