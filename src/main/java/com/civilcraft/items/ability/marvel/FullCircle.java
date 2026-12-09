package com.civilcraft.items.ability.marvel;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Sfx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Weightless Greatsword: one sweep all the way round. It hits hardest when it has only one thing to hit. */
public final class FullCircle {
	public static final String SWORD = "weightless_greatsword";

	static final double RADIUS = 6;
	static final double MOST = 5;
	static final double LEAST = 2.5;
	static final double STEP = 0.5;
	private static final double LIFT = 0.6;
	private static final int PALE = 0xE8E4FF;

	private FullCircle() {
	}

	/** Weapon hits dealt to each enemy: 5 to a lone enemy, half a hit less for each extra one, never under 2.5. */
	public static double multiplier(int enemies) {
		return Math.max(LEAST, MOST - STEP * Math.max(0, enemies - 1));
	}

	public static boolean sweep(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		List<LivingEntity> near = Gear.nearby(level, player.position(), RADIUS, Gear.enemies(player));
		Hit hit = Hit.melee(Damage.meleeBase(player) * multiplier(near.size())).knockback(0.4);
		Gear.slash(player, PALE, RADIUS, 360);
		Sfx.play(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.5f);
		Sfx.circle(level, player.position().add(0, 1, 0), RADIUS, ParticleTypes.END_ROD, 32);
		for (LivingEntity enemy : Damage.area(level, player.position(), RADIUS, player, hit, Gear.enemies(player))) {
			if (!Gear.resistsControl(enemy)) {
				enemy.push(0, LIFT, 0);
				enemy.needsSync = true;
			}
		}
		return true;
	}
}
