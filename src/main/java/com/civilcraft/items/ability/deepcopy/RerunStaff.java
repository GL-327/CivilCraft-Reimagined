package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Rerun Staff: a bolt strikes the aimed enemy and then strikes the spot it stood on three more times, whether it is still there or not. */
public final class RerunStaff {
	public static final String STAFF = "rerun_staff";

	static final double RANGE = 24;
	static final double FIRST = 2400;
	static final double[] REPLAY = {1600, 1200, 900};
	static final double RADIUS = 2.6;
	static final int WINDUP = 8;
	static final int GAP = 12;
	private static final int SLOW = 35;
	private static final int SLOW_TICKS = 70;

	private RerunStaff() {
	}

	/** Base ability damage of replay {@code index}, counted from 0. */
	public static double replay(int index) {
		return REPLAY[Math.clamp(index, 0, REPLAY.length - 1)];
	}

	public static boolean rerun(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		LivingEntity target = Gear.aimedEnemy(player, RANGE);
		if (target == null) {
			return false;
		}
		Vec3 spot = target.position();
		float yaw = target.getYRot();
		double height = target.getBbHeight();

		// Wind-up: ground marks open under the enemy and a grid scans it.
		Fx.circle(level, spot, RADIUS, Glitch.MAGENTA, WINDUP + GAP * REPLAY.length + 6);
		Glitch.scan(level, spot, 0, RADIUS * 2, RADIUS * 2, Glitch.CYAN, WINDUP + 4);
		Sfx.play(level, spot, SoundEvents.BEACON_POWER_SELECT, 1.0f, 1.8f);

		// Strike: the bolt lands and the enemy is saved where it stands, slowed so the replays can find it.
		Tasks.later(WINDUP, () -> {
			if (!DoubledEdge.alive(player)) {
				return;
			}
			Fx.bolt(level, player.getEyePosition(), target.position().add(0, height * 0.6, 0), Glitch.CYAN, 8);
			if (target.isAlive()) {
				Damage.deal(target, player, Hit.ability(FIRST, 1.0).knockback(0));
				Gear.slow(target, SLOW, SLOW_TICKS);
			}
			Glitch.echo(level, spot, yaw, height, Glitch.MAGENTA, GAP * REPLAY.length + 4);
			Fx.impact(level, spot, 0.5, Glitch.CYAN);
			Sfx.play(level, spot, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.8f);
		});

		// Aftermath: the saved copy hits the spot again, each time a little weaker.
		for (int i = 0; i < REPLAY.length; i++) {
			int index = i;
			Tasks.later(WINDUP + GAP * (i + 1), () -> {
				if (!DoubledEdge.alive(player)) {
					return;
				}
				Glitch.blocks(level, spot, RADIUS * 0.8, index % 2 == 0 ? Glitch.MAGENTA : Glitch.CYAN, 8);
				Fx.bolt(level, spot.add(0.4 * (index - 1), 6, 0.3), spot.add(0, 0.3, 0), Glitch.PALE, 6);
				Damage.area(level, spot, RADIUS, player, Hit.ability(REPLAY[index], 1.0).ignoringIFrames().knockback(0), Gear.enemies(player));
				Fx.ring(level, spot, RADIUS, Glitch.MAGENTA, 10, "ring_cracked");
				Sfx.play(level, spot, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.6f + 0.2f * index);
			});
		}
		Tasks.later(WINDUP + GAP * REPLAY.length + 6, () -> {
			Fx.shards(level, spot, RADIUS, Glitch.CYAN, 12, 16);
			Fx.pillar(level, spot, 5, 0.8, Glitch.MAGENTA, 12);
		});
		return true;
	}
}
