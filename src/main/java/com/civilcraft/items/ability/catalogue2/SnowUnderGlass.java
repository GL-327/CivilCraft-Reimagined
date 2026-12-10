package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.relic.Relics;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** N-59-SF "Snowfall Under Glass" (relic): one snowfall that has not reached the floor. A kill lets some of it out. */
public final class SnowUnderGlass {
	public static final String ID = "n_59_sf";

	static final double RADIUS = 5;
	static final int SLOW_PERCENT = 45;
	static final int SLOW_TICKS = 60;
	private static final int SNOW = 0xDDF4FF;
	private static boolean ready;

	private SnowUnderGlass() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.MOB_KILLED.register((killer, mob, profile, shares) -> {
			if (killer == null || !killer.isAlive() || !Relics.has(killer, ID)) {
				return;
			}
			ServerLevel level = killer.level();
			Vec3 at = mob.position();
			Fx.burst(level, at.add(0, 1, 0), RADIUS * 0.6, SNOW, 10, 20, "snowflake");
			Fx.ring(level, at, RADIUS, SNOW, 14, "ring_dotted");
			Sfx.play(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.8f);
			for (LivingEntity enemy : Cat.foes(killer, at, RADIUS)) {
				Gear.slow(enemy, SLOW_PERCENT, SLOW_TICKS);
			}
		});
	}
}
