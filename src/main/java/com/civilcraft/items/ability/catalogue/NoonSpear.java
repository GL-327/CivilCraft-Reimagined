package com.civilcraft.items.ability.catalogue;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** N-40-SB "Noon Spear": a ray of sunlight stood up straight. It goes through everything in a line, then comes back along it. */
public final class NoonSpear {
	public static final String ID = "n_40_sb";

	static final double LENGTH = 26;
	static final double WIDTH = 0.9;
	static final int WINDUP = 12;
	static final int RETURN_AFTER = 10;
	static final double FIRST_HITS = 6;
	static final double PIERCE_BONUS = 0.1;
	static final double MAX_BONUS = 0.6;
	static final double RETURN_HITS = 3;
	static final int BURN_TICKS = 60;
	private static final int GOLD = 0xFFC83A;
	private static final int WHITE = 0xFFF4C8;

	private NoonSpear() {
	}

	/** Weapon hits dealt to the enemy that is {@code index}th in line (0 is the nearest): 10% more for each one pierced before it, up to 60%. */
	public static double firstPass(int index) {
		return FIRST_HITS * (1 + Math.min(MAX_BONUS, PIERCE_BONUS * index));
	}

	public static boolean noon(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 look = player.getLookAngle();
		Vec3 from = player.getEyePosition().add(0, -0.35, 0).add(look.scale(0.8));
		Vec3 to = from.add(look.scale(LENGTH));
		Vec3 ground = player.position();
		Telegraph.line(level, new Vec3(from.x, ground.y + 0.1, from.z), new Vec3(to.x, ground.y + 0.1, to.z), WIDTH * 2.6, WINDUP, GOLD);
		Fx.orb(level, from.add(look.scale(0.8)), 1.0, GOLD, WINDUP);
		Fx.circle(level, ground, 2.4, GOLD, WINDUP + 4);
		Fx.pillar(level, ground, 4, 1.0, WHITE, WINDUP);
		Sfx.risingChime(level, ground, 4, 3, 0.8f);
		Cat.later(player, WINDUP, () -> strike(player, level, from, to));
		return true;
	}

	private static void strike(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 to) {
		Fx.beam(level, from, to, GOLD, 10);
		Fx.orb(level, from, 1.2, WHITE, 6);
		Sfx.play(level, from, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.8f);
		Sfx.play(level, from, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.9f);
		double base = Damage.meleeBase(player);
		List<LivingEntity> line = Gear.along(player, from, to, WIDTH);
		line.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
		for (int i = 0; i < line.size(); i++) {
			LivingEntity enemy = line.get(i);
			Damage.deal(enemy, player, Hit.melee(base * firstPass(i)).knockback(0.1));
			enemy.setRemainingFireTicks(BURN_TICKS);
			Fx.burst(level, enemy.position().add(0, 1, 0), 1.2, WHITE, 6, 8, "ember");
		}
		Fx.impact(level, to, 1.4, GOLD);
		Cat.later(player, RETURN_AFTER, () -> {
			Fx.beam(level, to, from, WHITE, 6);
			Fx.ring(level, to, 4, GOLD, 12, "ring_double");
			Sfx.play(level, to, SoundEvents.BEACON_DEACTIVATE, 1.2f, 1.6f);
			for (LivingEntity enemy : Gear.along(player, from, to, WIDTH + 0.4)) {
				Damage.deal(enemy, player, Hit.melee(base * RETURN_HITS).knockback(0).ignoringIFrames());
				Fx.burst(level, enemy.position().add(0, 1, 0), 1.0, GOLD, 4, 7, "spark");
			}
		});
	}
}
