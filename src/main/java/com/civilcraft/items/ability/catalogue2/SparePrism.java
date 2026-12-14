package com.civilcraft.items.ability.catalogue2;

import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Spare Rainbow: one rainbow that was kept whole and went solid. Drawn, it splits the light into seven rays and each does its own thing. */
public final class SparePrism {
	public static final String ID = "n_47_rb";

	static final double RANGE = 26;
	static final double WIDTH = 0.7;
	static final int FAN = 12;
	static final int WINDUP = 8;
	static final int GAP = 2;
	static final double RAY_HITS = 1.3;
	private static final int[] COLOURS = {0xFF4A3C, 0xFF9A3C, 0xFFE14A, 0x58E070, 0x4AA8FF, 0x5A4AE0, 0xC05CF0};
	private static final int WHITE = 0xFFFFFF;

	private SparePrism() {
	}

	public static boolean volley(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = use.level();
		Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(1.3)).add(0, -0.25, 0);
		// Wind-up: a bead of white light gathers at the prism.
		Fx.orb(level, hand, 0.8, WHITE, WINDUP + 2);
		Shelf.flash(level, hand, "prism_rays", WHITE, 3.2, WINDUP + 6);
		Fx.circle(level, player.position(), 2.2, COLOURS[4], WINDUP + 4);
		Sfx.risingChime(level, hand, 4, 2, 0.8f);
		for (int i = 0; i < COLOURS.length; i++) {
			int ray = i;
			Cat.later(player, WINDUP + GAP * i, () -> fire(player, level, ray));
		}
		// Aftermath: the rings the rays leave are all that stays.
		Cat.later(player, WINDUP + GAP * COLOURS.length + 2, () -> {
			for (int i = 0; i < COLOURS.length; i++) {
				Fx.ring(level, player.position(), 1.6 + 0.6 * i, COLOURS[i], 14, "ring_clean");
			}
			Fx.burst(level, hand, 2.4, WHITE, 12, 16, "star4");
		});
		return true;
	}

	/** One of the seven rays, fired at an angle across the fan with the colour's own effect on what it crosses. */
	private static void fire(ServerPlayer player, ServerLevel level, int ray) {
		Vec3 eye = player.getEyePosition();
		double offset = (ray - 3) * FAN;
		Vec3 dir = player.getLookAngle().yRot((float) Math.toRadians(-offset));
		Vec3 from = eye.add(dir.scale(0.8)).add(0, -0.3, 0);
		Vec3 far = eye.add(dir.scale(RANGE));
		BlockHitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 to = wall.getType() == HitResult.Type.MISS ? far : wall.getLocation();
		int colour = COLOURS[ray];
		Fx.beam(level, from, to, colour, 8);
		Fx.burst(level, to, 1.0, colour, 4, 10, "spark");
		Sfx.play(level, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 0.7f + 0.12f * ray);
		for (LivingEntity enemy : Gear.along(player, from, to, WIDTH)) {
			Damage.deal(enemy, player, Hit.ranged(Damage.meleeBase(player) * RAY_HITS).knockback(0));
			effect(player, enemy, ray, colour);
		}
	}

	private static void effect(ServerPlayer player, LivingEntity enemy, int ray, int colour) {
		Fx.burst(player.level(), Shelf.chest(enemy), 1.0, colour, 4, 10, "star4");
		switch (ray) {
			case 0 -> enemy.igniteForSeconds(4);
			case 1 -> Cat.lift(enemy, 0.5);
			case 2 -> Cat.mark(enemy, 20, 80);
			case 3 -> Damage.heal(player, Vitals.maxHp(player) * 0.02);
			case 4 -> Gear.slow(enemy, 45, 60);
			case 5 -> Cat.blind(enemy, 40);
			default -> {
				Vec3 pull = player.position().subtract(enemy.position());
				if (pull.horizontalDistance() > 3) {
					Shelf.shove(enemy, new Vec3(pull.x, 0, pull.z).normalize().scale(0.9).add(0, 0.2, 0));
				}
			}
		}
	}
}
