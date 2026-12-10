package com.civilcraft.items.ability.reatom;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Smokestep Dirk: you come apart into smoke, go through everything on the line ahead of you and finish rebuilding behind the
 * last of it. Each enemy you passed through is cut once and slowed. You mend a little for every one.
 */
public final class Passage {
	public static final String DIRK = "smokestep_dirk";

	static final double REACH = 10;
	static final double WIDTH = 1.0;
	static final double HITS = 1.6;
	static final int SLOW = 30;
	static final double MEND = 0.02;
	static final double MOST_MEND = 0.10;
	private static final double LEAST = 2.5;
	private static final int WIND = 5;

	private Passage() {
	}

	/** The share of maximum health the dash gives back for {@code passed} enemies. */
	public static double mend(int passed) {
		return Math.min(MOST_MEND, MEND * passed);
	}

	public static boolean pass(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, look.y * 0.25, look.z);
		Vec3 dir = flat.lengthSqr() < 1e-4 ? look : flat.normalize();
		Vec3 from = player.position();
		Vec3 to = Smoke.slide(level, player, dir, REACH);
		if (to.distanceTo(from) < LEAST) {
			Smoke.tell(player, "&cNo room to pass");
			return false;
		}
		List<LivingEntity> passed = Gear.along(player, from.add(0, 1, 0), to.add(0, 1, 0), WIDTH);
		passed.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(from)));
		double each = Damage.meleeBase(player) * HITS;

		// Wind-up: you go grey and loose and the ground marks where you left.
		Fx.afterimage(player, Smoke.SMOKE, 24);
		Fx.circle(level, from, 1.6, Smoke.ASH, WIND + 10);
		Smoke.puff(level, from.add(0, 1, 0), 0.9, 10);
		Sfx.play(level, from, SoundEvents.PHANTOM_FLAP, 1.0f, 0.6f);
		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, WIND + 6, 0, false, false));
		int points = (int) Math.ceil(from.distanceTo(to) / 2.0);
		for (int i = 1; i <= points; i++) {
			Vec3 spot = from.add(to.subtract(from).scale(i / (double) points)).add(0, 1, 0);
			Tasks.later(Math.min(WIND, i), () -> Fx.burst(level, spot, 0.5, Smoke.SMOKE, 3, 12, "smoke_puff"));
		}

		// Strike: the smoke arrives on the far side and every enemy on the line is cut as it passes.
		Tasks.later(WIND, () -> {
			if (player.isRemoved() || !player.isAlive()) {
				return;
			}
			player.teleportTo(to.x, to.y, to.z);
			player.resetFallDistance();
			int cut = 0;
			for (LivingEntity enemy : passed) {
				if (!enemy.isAlive() || !Damage.deal(enemy, player, Hit.melee(each).ignoringIFrames().knockback(0))) {
					continue;
				}
				cut++;
				Gear.slow(enemy, SLOW, 60);
				Fx.slash(level, Smoke.chest(enemy), player.getYRot(), 25, 2.6, Smoke.CLEAN, 8, "slash_thin");
				Smoke.puff(level, Smoke.chest(enemy), 0.8, 6);
			}
			Damage.heal(player, Vitals.maxHp(player) * mend(cut));
			Sfx.play(level, to, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.6f);

			// Aftermath: you finish rebuilding where you stopped.
			Smoke.rebuilt(level, to);
			Fx.impact(level, to, 0.5, Smoke.EMBER);
		});
		return true;
	}
}
