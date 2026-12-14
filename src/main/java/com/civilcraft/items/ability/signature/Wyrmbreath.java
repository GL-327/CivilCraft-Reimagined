package com.civilcraft.items.ability.signature;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Cinderwake Greatsword: a cone of dragon fire that leaves the ground burning. */
public final class Wyrmbreath {
	public static final String SWORD = "cinderwake_greatsword";

	private static final int ORANGE = 0xFF5A1F;
	private static final double RANGE = 6;
	private static final double HALF_ANGLE = 60;
	private static final int BURN_TICKS = 60;
	private static final int BURN_PERIOD = 10;
	private static final double HIT = 2.5;
	private static final double BURN_SHARE = 0.10;

	private Wyrmbreath() {
	}

	public static void init() {
		DamageEvents.BEFORE_HIT.register(strike -> {
			ServerPlayer player = strike.player();
			if (player != null && strike.victim().isOnFire() && Gear.weaponForm(player, SWORD) > 0) {
				strike.addPercent(10);
			}
		});
	}

	public static boolean arc(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 origin = player.position();
		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
		Gear.slash(player, ORANGE, 5.5, 120);
		Erupt.spikes(level, origin.add(flat.scale(3.5)), 2.5, 9, Blocks.MAGMA_BLOCK.defaultBlockState(), Erupt.Options.DEFAULT);
		Sfx.play(level, origin, SoundEvents.BLAZE_SHOOT.value(), 1.2f, 0.6f);
		Sfx.play(level, origin, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.8f, 1.2f);
		double hit = Damage.meleeBase(player) * HIT;
		for (LivingEntity enemy : Gear.coneHit(player, RANGE, HALF_ANGLE, HIT, 0.8, null)) {
			enemy.igniteForSeconds(4);
		}
		Telegraph ground = Telegraph.cone(level, origin, flat, HALF_ANGLE * 2, RANGE, BURN_TICKS, ORANGE);
		Tasks.Handle burn = Tasks.every(BURN_PERIOD, () -> {
			if (!player.isAlive() && !player.isRemoved()) {
				return;
			}
			for (LivingEntity enemy : Gear.nearby(level, origin, RANGE, Gear.enemies(player))) {
				if (ground.contains(enemy.position())) {
					Damage.deal(enemy, player, Hit.melee(hit * BURN_SHARE).crits(false).ignoringIFrames().knockback(0));
					enemy.igniteForSeconds(2);
					Sfx.burst(level, enemy.position().add(0, 0.3, 0), ParticleTypes.FLAME, 4, 0.05);
				}
			}
		});
		Tasks.later(BURN_TICKS, burn::cancel);
		return true;
	}
}
