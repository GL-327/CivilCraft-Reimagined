package com.civilcraft.items.ability.deepcopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Doubled Edge: the blade is in two places. You cut along a line and your old position cuts the same line again a moment later. */
public final class DoubledEdge {
	public static final String SWORD = "doubled_edge";

	static final double RANGE = 9;
	static final double FIRST = 3;
	static final double SECOND = 3;
	static final double AGAIN = 1.5;
	static final int WINDUP = 6;
	static final int LAG = 28;
	private static final double WIDTH = 1.3;
	private static final double MIN_RUN = 1.5;
	private static final Vec3 LIFT = new Vec3(0, 0.9, 0);

	private DoubledEdge() {
	}

	/** Weapon hits dealt by the second cut: 3, and half as much again to an enemy the first cut already hit. */
	public static double second(boolean hitBefore) {
		return hitBefore ? SECOND * AGAIN : SECOND;
	}

	public static boolean cut(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 dir = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 end = Glitch.reach(player, dir, RANGE);
		if (end.distanceTo(start) < MIN_RUN) {
			return false;
		}
		float yaw = player.getYRot();
		double run = end.distanceTo(start);
		Vec3 middle = start.add(end).scale(0.5);
		Set<UUID> hit = new HashSet<>();

		// Wind-up: the lane lights up and a copy of you is left standing where you were.
		Glitch.scan(level, middle, yaw, run, 2.4, Glitch.MAGENTA, WINDUP + LAG);
		Glitch.echo(level, start, yaw, player.getBbHeight(), Glitch.CYAN, LAG + 2);
		Sfx.play(level, start, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.6f);

		Tasks.later(WINDUP, () -> {
			if (!alive(player)) {
				return;
			}
			double base = Damage.meleeBase(player);
			for (LivingEntity enemy : Gear.along(player, start.add(LIFT), end.add(LIFT), WIDTH)) {
				if (Damage.deal(enemy, player, Hit.melee(base * FIRST).knockback(0.3))) {
					hit.add(enemy.getUUID());
				}
			}
			Fx.bolt(level, start.add(LIFT), end.add(LIFT), Glitch.CYAN, 6);
			Fx.slash(level, middle.add(0, 0.8, 0), yaw, 90, Math.max(3, run * 0.7), Glitch.CYAN, 8, "slash_heavy");
			player.teleportTo(end.x, end.y, end.z);
			player.resetFallDistance();
			Glitch.blocks(level, end, 1.6, Glitch.CYAN, 8);
			Sfx.play(level, end, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.6f);
		});

		// Strike again: the copy left behind flares, then cuts the same line.
		Tasks.later(LAG - 6, () -> Glitch.blocks(level, start, 1.8, Glitch.MAGENTA, 10));
		Tasks.later(LAG, () -> {
			if (!alive(player)) {
				return;
			}
			double base = Damage.meleeBase(player);
			List<LivingEntity> line = Gear.along(player, start.add(LIFT), end.add(LIFT), WIDTH);
			for (LivingEntity enemy : line) {
				Hit again = Hit.melee(base * second(hit.contains(enemy.getUUID()))).ignoringIFrames().knockback(0);
				if (Damage.deal(enemy, player, again) && !Gear.resistsControl(enemy)) {
					Vec3 drag = end.subtract(enemy.position());
					enemy.push(drag.x * 0.12, 0.3, drag.z * 0.12);
					enemy.needsSync = true;
				}
			}
			Fx.bolt(level, start.add(LIFT), end.add(LIFT), Glitch.MAGENTA, 8);
			for (int i = 0; i <= 2; i++) {
				Fx.slash(level, Glitch.at(start, dir, run * i / 2, 0.8), yaw, 90 + 25 * i, 3.2, Glitch.MAGENTA, 8, "slash_jagged");
			}
			Sfx.play(level, start, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.5f);
		});

		// Aftermath: both ends drop shards and the copy comes apart.
		Tasks.later(LAG + 4, () -> {
			Fx.shards(level, end, 2.4, Glitch.MAGENTA, 10, 16);
			Fx.shards(level, start, 2.0, Glitch.CYAN, 8, 14);
			Fx.impact(level, end, 0.7, Glitch.CYAN);
		});
		return true;
	}

	static boolean alive(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved();
	}
}
