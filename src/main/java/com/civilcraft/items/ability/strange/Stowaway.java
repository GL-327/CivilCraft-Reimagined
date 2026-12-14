package com.civilcraft.items.ability.strange;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Xf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Stowaway Spear: a rider that does not belong, carved on the shaft. It jumps from the tip to the enemy you look at, lands hard
 * and stays on to jab it. When its mount goes down it hops to the next enemy close by.
 */
public final class Stowaway {
	public static final String SPEAR = "stowaway_spear";

	static final double RANGE = 14;
	static final double LAND = 1.5;
	static final double JAB = 0.35;
	static final int JABS = 5;
	static final int JAB_EVERY = 20;
	static final int HOPS = 2;
	static final double HEAL = 0.015;
	private static final int FLIGHT = 10;
	private static final double HOP_REACH = 8;

	private Stowaway() {
	}

	public static boolean send(AbilityUse use) {
		ServerPlayer player = use.player();
		LivingEntity target = Gear.aimedEnemy(player, RANGE);
		if (target == null) {
			Strange.tell(player, "Nothing to ride");
			return false;
		}
		ServerLevel level = player.level();
		Vec3 tip = player.getEyePosition().add(player.getLookAngle().scale(1.3)).add(0, -0.25, 0);

		// Wind-up: the rider wakes on the shaft as a spark and the tip glows where it sits.
		Fx.burst(level, tip, 0.5, Strange.AMBER, 3, 10, "spark");
		Fx.orb(level, tip, 0.5, Strange.AMBER, 8);
		Sfx.play(level, tip, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.9f, 1.8f);
		Tasks.later(4, () -> hop(player, level, tip, target, HOPS, Damage.meleeBase(player)));
		return true;
	}

	/** One jump in an arc from {@code from} to the enemy, then it rides. */
	private static void hop(ServerPlayer player, ServerLevel level, Vec3 from, LivingEntity target, int hopsLeft, double base) {
		if (!Strange.live(player) || !target.isAlive()) {
			return;
		}
		Vec3 to = Strange.chest(target).add(0, target.getBbHeight() * 0.35, 0);
		Scene arc = Scene.at(level, from).budget(SceneVfx.Kind.COSMETIC, 2);
		var rider = arc.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Strange.AMBER), Xf.at(0, 0, 0).scale(0.7f))),
			Display.BillboardConstraints.CENTER));
		var trail = arc.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("ember", Strange.BONE), Xf.at(0, 0, 0).scale(0.5f))),
			Display.BillboardConstraints.CENTER));
		for (int step = 1; step <= FLIGHT / 2; step++) {
			double t = step / (FLIGHT / 2.0);
			double t0 = Math.max(0, t - 0.15);
			Vec3 p = from.lerp(to, t).add(0, 2.4 * 4 * t * (1 - t), 0).subtract(from);
			Vec3 p0 = from.lerp(to, t0).add(0, 2.4 * 4 * t0 * (1 - t0), 0).subtract(from);
			arc.at(2 * step - 1, () -> {
				arc.tween(rider, Xf.at(p).scale(0.7f), 2);
				arc.tween(trail, Xf.at(p0).scale(0.45f), 2);
			});
		}
		arc.lifetime(FLIGHT + 2).start();
		Sfx.play(level, from, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8f, 1.7f);

		// Strike: it lands on the head and drives in.
		Tasks.later(FLIGHT, () -> {
			if (!Strange.live(player) || !target.isAlive()) {
				return;
			}
			Damage.deal(target, player, Hit.melee(base * LAND).knockback(0).ignoringIFrames());
			Fx.impact(level, target.position(), 0.8, Strange.AMBER);
			Fx.slash(level, Strange.chest(target), Strange.yawTo(from, target.position()), 90, 2.6, Strange.AMBER, 8, "slash_cross");
			Sfx.play(level, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.1f, 1.2f);
			ride(player, level, target, hopsLeft, base);
		});
	}

	/** The rider sits on the host and jabs it on a beat. */
	private static void ride(ServerPlayer player, ServerLevel level, LivingEntity host, int hopsLeft, double base) {
		float top = host.getBbHeight();
		Scene scene = Scene.on(host).budget(SceneVfx.Kind.COSMETIC, 1);
		var rider = scene.add(Displays.billboard(Displays.fullBright(Displays.item(Fx.stack("orb_core", Strange.AMBER), Xf.at(0, top + 0.3, 0).scale(0.7f))),
			Display.BillboardConstraints.CENTER));
		scene.every(4, () -> scene.tween(rider, Xf.at(0, top + 0.3 + 0.1 * Math.sin(scene.age() / 2.0), 0).scale(0.7f), 4));
		scene.start();
		int[] jabs = {JABS};
		Tasks.Handle[] beat = {null};
		beat[0] = Tasks.every(JAB_EVERY, () -> {
			if (!Strange.live(player)) {
				scene.stop();
				beat[0].cancel();
				return;
			}
			if (!host.isAlive()) {
				scene.stop();
				beat[0].cancel();
				LivingEntity next = hopsLeft > 0 ? Gear.nearestEnemy(player, host.position(), HOP_REACH) : null;
				if (next != null) {
					Fx.burst(level, Strange.chest(host), 0.8, Strange.AMBER, 3, 12, "spark");
					hop(player, level, host.position().add(0, top, 0), next, hopsLeft - 1, base);
				}
				return;
			}
			Damage.deal(host, player, Hit.melee(base * JAB).knockback(0).ignoringIFrames());
			Gear.slow(host, 25, JAB_EVERY + 10);
			Damage.heal(player, Vitals.maxHp(player) * HEAL);
			Fx.burst(level, Strange.chest(host), 0.6, Strange.AMBER, 3, 10, "spark");
			Sfx.play(level, host.position(), SoundEvents.NOTE_BLOCK_BIT.value(), 0.6f, 1.0f + 0.1f * (JABS - jabs[0]));
			if (--jabs[0] <= 0) {
				// Aftermath: it climbs back down and runs to the shaft.
				scene.stop();
				beat[0].cancel();
				Fx.beam(level, Strange.chest(host), player.getEyePosition(), Strange.AMBER, 6);
				Fx.burst(level, player.getEyePosition(), 0.6, Strange.AMBER, 4, 12, "spark");
			}
		});
	}
}
