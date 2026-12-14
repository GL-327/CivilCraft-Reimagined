package com.civilcraft.items.ability.wreckage;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Closing Charge: plants a charge where you look. After a short wait it draws every enemy in the room into one point, crushes
 * what it has gathered and seals the point under a dome for five seconds. What was inside cannot walk out.
 */
public final class Closer {
	public static final String BLADE = "closing_charge";

	static final double REACH = 22;
	static final double PULL = 9;
	static final double SEAL = 4.0;
	static final int WIND = 30;
	static final int DRAW = 10;
	static final int HOLD = 100;
	static final double CRUSH = 3.2;
	static final double SQUEEZE = 0.4;
	private static final int SQUEEZE_EVERY = 10;

	private Closer() {
	}

	/** Weapon hits dealt to everything gathered, when the charge closes. */
	public static double crush() {
		return CRUSH;
	}

	/** Weapon hits dealt to everything inside the seal, every half second. */
	public static double squeeze() {
		return SQUEEZE;
	}

	public static boolean plant(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity aimed = Gear.aimedEnemy(player, REACH);
		Vec3 point = aimed != null ? aimed.position() : Hue.ground(player, Hue.aim(player, REACH).add(0, 0.6, 0), 10);
		double base = Damage.meleeBase(player);
		Vec3 core = point.add(0, 0.9, 0);

		// Wind-up: the charge sits on the ground and its reach is drawn round it. The room starts to lean towards it.
		Telegraph.circle(level, point, PULL, WIND + DRAW, Hue.HAZARD);
		Fx.circle(level, point, PULL, Hue.HAZARD, WIND + DRAW);
		Fx.orb(level, core, 0.45, Hue.VIOLET, WIND + DRAW);
		Fx.ring(level, point, 2.2, Hue.RED, WIND, "ring_dotted");
		Sfx.play(level, point, SoundEvents.WARDEN_SONIC_CHARGE, 1.4f, 0.8f);
		Tasks.Handle lean = Tasks.every(6, () -> {
			Fx.burst(level, core, PULL * 0.8, Hue.STEEL, 6, 14, "shard");
			Sfx.play(level, point, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 0.5f);
			for (LivingEntity enemy : Gear.nearby(level, point, PULL, Gear.enemies(player))) {
				Gear.slow(enemy, 25, 12);
			}
		});

		// Strike: everything in reach is drawn in over half a second.
		Tasks.later(WIND, () -> {
			lean.cancel();
			Fx.pillar(level, point, 7, 0.9, Hue.VIOLET, DRAW + 6);
			Sfx.play(level, point, SoundEvents.END_PORTAL_SPAWN, 1.4f, 0.7f);
			Tasks.Handle draw = Tasks.every(1, () -> {
				for (LivingEntity enemy : Gear.nearby(level, point, PULL * 1.1, Gear.enemies(player))) {
					if (Gear.resistsControl(enemy)) {
						continue;
					}
					Vec3 toward = new Vec3(point.x - enemy.getX(), 0, point.z - enemy.getZ());
					double distance = toward.length();
					if (distance < 0.8) {
						continue;
					}
					Vec3 pull = toward.normalize().scale(Math.min(1.3, distance * 0.3 + 0.2));
					enemy.setDeltaMovement(pull.x, Math.max(enemy.getDeltaMovement().y, 0.04), pull.z);
				}
			});
			Tasks.later(DRAW, draw::cancel);
		});

		// Follow-through: it closes. Whatever was gathered is crushed and a dome comes down over the point.
		Tasks.later(WIND + DRAW, () -> {
			List<LivingEntity> held = new ArrayList<>(Gear.nearby(level, point, SEAL, Gear.enemies(player)));
			Fx.impact(level, point, 2.2, Hue.VIOLET);
			Fx.burst(level, core, 2.0, Hue.WHITE, 14, 16, "star4");
			Fx.dome(level, point, SEAL, Hue.RIM, HOLD);
			Fx.ring(level, point, SEAL, Hue.HAZARD, 16, "ring_double");
			Sfx.play(level, point, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.6f);
			Sfx.play(level, point, SoundEvents.BEACON_ACTIVATE, 1.2f, 0.5f);
			Damage.area(level, point, SEAL, player, Hit.melee(base * CRUSH).knockback(0).ignoringIFrames(), Gear.enemies(player));
			Tasks.Handle seal = Tasks.every(4, () -> keep(level, point, held));
			Tasks.Handle squeeze = Tasks.every(SQUEEZE_EVERY, () -> {
				for (LivingEntity enemy : Damage.area(level, point, SEAL, player, Hit.melee(base * SQUEEZE).knockback(0).ignoringIFrames(), Gear.enemies(player))) {
					Fx.burst(level, Hue.chest(enemy), 0.6, Hue.RIM, 3, 8, "spark");
				}
			});

			// Aftermath: the dome lifts. The ground stays cracked for a moment and the pieces of the charge fall away.
			Tasks.later(HOLD, () -> {
				seal.cancel();
				squeeze.cancel();
				Fx.crack(level, point, SEAL, Hue.STEEL, 40);
				Fx.shards(level, point, SEAL * 0.8, Hue.STEEL, 10, 24);
				Fx.ring(level, point, SEAL * 1.4, Hue.VIOLET, 18, "ring_cracked");
				Sfx.play(level, point, SoundEvents.BEACON_DEACTIVATE, 1.2f, 0.6f);
				Sfx.play(level, point, SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.0f, 0.5f);
			});
		});
		return true;
	}

	/** Puts anything that was gathered and has drifted towards the edge back inside the seal. */
	private static void keep(ServerLevel level, Vec3 point, List<LivingEntity> held) {
		for (LivingEntity enemy : held) {
			if (!enemy.isAlive() || Gear.resistsControl(enemy)) {
				continue;
			}
			Vec3 out = new Vec3(enemy.getX() - point.x, 0, enemy.getZ() - point.z);
			double distance = out.length();
			if (distance <= SEAL - 0.3) {
				continue;
			}
			Vec3 back = point.add(out.normalize().scale(SEAL - 0.9));
			if (level.noCollision(enemy.getBoundingBox().move(back.x - enemy.getX(), 0, back.z - enemy.getZ()))) {
				enemy.teleportTo(back.x, enemy.getY(), back.z);
				enemy.setDeltaMovement(0, 0, 0);
				Fx.burst(level, Hue.chest(enemy), 0.6, Hue.RIM, 4, 8, "spark");
			}
		}
	}
}
