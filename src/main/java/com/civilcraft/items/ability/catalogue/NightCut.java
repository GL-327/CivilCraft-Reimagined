package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Night Cut: the blade is a slice of night sky, and the cut leaves a strip of it lying on the ground. */
public final class NightCut {
	public static final String ID = "n_22_ns";

	static final double LENGTH = 11;
	static final double HALF_WIDTH = 1.6;
	static final int WINDUP = 10;
	static final int LASTS = 160;
	static final int PULSE = 10;
	static final double CUT_HITS = 3;
	static final double PULSE_HITS = 0.7;
	static final int SLOW = 40;
	private static final int NIGHT = 0x7C8CFF;
	private static final int DARK = 0x3B3F9E;
	private static final int STAR = 0xF2F4FF;

	private NightCut() {
	}

	/** Weapon hits the strip deals over its whole life to something that never leaves it. */
	public static double stripHits() {
		return PULSE_HITS * (LASTS / PULSE);
	}

	public static boolean cut(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 flat = Cat.flat(player);
		Vec3 from = player.position().add(flat.scale(1.2));
		Vec3 to = player.position().add(flat.scale(LENGTH));
		Telegraph.line(level, from, to, HALF_WIDTH * 2, WINDUP, DARK);
		Gear.slash(player, NIGHT, 4.5, 150);
		Fx.circle(level, player.position(), 2.2, NIGHT, WINDUP + 4);
		Sfx.play(level, player.position(), SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), 1.0f, 0.5f);
		Cat.later(player, WINDUP, () -> strike(player, level, from, to, flat));
		return true;
	}

	private static void strike(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 to, Vec3 flat) {
		Vec3 mid = from.add(to).scale(0.5);
		float yaw = Cat.yawOf(flat);
		Fx.slash(level, mid.add(0, 1.2, 0), yaw, 0, 7, NIGHT, 10, "slash_heavy");
		Fx.slash(level, mid.add(0, 1.4, 0), yaw, 90, 6, STAR, 8, "slash_cross");
		Fx.pillar(level, to, 5, 0.9, DARK, 12);
		Sfx.play(level, mid, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3f, 0.5f);
		Vec3 lift = new Vec3(0, 0.6, 0);
		double base = Damage.meleeBase(player);
		for (LivingEntity enemy : Gear.along(player, from.add(lift), to.add(lift), HALF_WIDTH)) {
			Damage.deal(enemy, player, Hit.melee(base * CUT_HITS).knockback(0.2));
			Cat.blind(enemy, 40);
		}
		Vec3 span = to.subtract(from);
		for (int i = 0; i <= 3; i++) {
			Vec3 spot = from.add(span.scale(i / 3.0));
			Fx.crack(level, spot, 2.6, DARK, LASTS);
			Fx.burst(level, spot.add(0, 0.4, 0), 1.6, STAR, 6, 14, "star4");
		}
		Tasks.Handle[] pulse = new Tasks.Handle[1];
		pulse[0] = Tasks.every(PULSE, () -> {
			if (!Cat.on(player)) {
				pulse[0].cancel();
				return;
			}
			for (LivingEntity enemy : Gear.along(player, from.add(lift), to.add(lift), HALF_WIDTH)) {
				Damage.deal(enemy, player, Hit.melee(base * PULSE_HITS).knockback(0).crits(false).ignoringIFrames());
				Gear.slow(enemy, SLOW, 25);
				Cat.blind(enemy, 25);
			}
			Vec3 spot = from.add(span.scale(Math.random()));
			Fx.burst(level, spot.add(0, 0.3, 0), 1.2, STAR, 3, 12, "star4");
		});
		Tasks.later(LASTS, () -> {
			pulse[0].cancel();
			Fx.burst(level, mid.add(0, 0.5, 0), LENGTH * 0.45, NIGHT, 14, 14, "wisp");
		});
	}
}
