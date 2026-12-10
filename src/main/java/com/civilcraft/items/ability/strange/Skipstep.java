package com.civilcraft.items.ability.strange;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Fx;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Skipstep Sabre: cut from an elk that blinked a few steps over. Three short skips, each landing behind the next enemy ahead.
 * The swing that should have come with each skip arrives late, all at once, on everything that was cut.
 */
public final class Skipstep {
	public static final String SABRE = "skipstep_sabre";

	static final int HOPS = 3;
	static final double REACH = 8;
	static final double CUT = 0.8;
	static final double LATE = 0.5;
	private static final int WIND = 6;
	private static final int GAP = 7;
	private static final Vec3 LIFT = new Vec3(0, 0.9, 0);

	private Skipstep() {
	}

	/** Weapon hits dealt to an enemy that was skipped to: one cut on arrival and one late one. */
	public static double total() {
		return CUT + LATE;
	}

	public static boolean skip(AbilityUse use) {
		ServerPlayer player = use.player();
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 look = player.getLookAngle().multiply(1, 0, 1);
		if (look.lengthSqr() < 1.0e-4) {
			look = Vec3.directionFromRotation(0, player.getYRot());
		}
		List<LivingEntity> route = route(player, start, look.normalize());
		if (route.isEmpty()) {
			Strange.tell(player, "Nothing to skip to");
			return false;
		}
		double base = Damage.meleeBase(player);
		List<LivingEntity> struck = new ArrayList<>();

		// Wind-up: copies of you stand in the ring and the first step is marked on the air.
		Fx.circle(level, start, 1.8, Strange.TEAL, WIND + 12);
		Fx.afterimage(player, Strange.TEAL, 14);
		Fx.burst(level, start.add(0, 1.2, 0), 0.9, Strange.TEAL, 5, 14, "step_stair");
		Sfx.play(level, start, SoundEvents.ENDERMAN_TELEPORT, 0.9f, 1.8f);

		// Strike: one short skip at a time, a cut at the end of each.
		for (int i = 0; i < route.size(); i++) {
			LivingEntity target = route.get(i);
			int hop = i;
			Tasks.later(WIND + i * GAP, () -> {
				if (!Strange.live(player) || !target.isAlive()) {
					return;
				}
				Vec3 from = player.position();
				Vec3 spot = landing(player, target, from);
				if (spot == null) {
					return;
				}
				Fx.afterimage(player, Strange.TEAL, 12);
				Fx.bolt(level, from.add(LIFT), spot.add(LIFT), Strange.TEAL, 5);
				player.teleportTo(spot.x, spot.y, spot.z);
				player.resetFallDistance();
				if (Damage.deal(target, player, Hit.melee(base * CUT).knockback(0.1).ignoringIFrames())) {
					struck.add(target);
				}
				Fx.slash(level, Strange.chest(target), Strange.yawTo(from, target.position()), 70 + 40 * hop, 2.8, Strange.TEAL, 8, "slash_thin");
				Fx.burst(level, spot.add(0, 1, 0), 0.8, Strange.ICE, 4, 12, "step_stair");
				Sfx.play(level, spot, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 1.5f + 0.15f * hop);
			});
		}

		// Follow-through: the swings that were left behind catch up together.
		int late = WIND + route.size() * GAP + 4;
		Tasks.later(late - 4, () -> {
			for (LivingEntity enemy : struck) {
				if (enemy.isAlive()) {
					Fx.ring(level, enemy.position(), 1.4, Strange.ICE, 10, "echo_ring");
				}
			}
			Sfx.play(level, start, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1.9f);
		});
		Tasks.later(late, () -> {
			if (!Strange.live(player)) {
				return;
			}
			for (LivingEntity enemy : struck) {
				if (!enemy.isAlive()) {
					continue;
				}
				Damage.deal(enemy, player, Hit.melee(base * LATE).knockback(0).ignoringIFrames());
				Fx.slash(level, Strange.chest(enemy), player.getYRot(), 20, 3.4, Strange.ICE, 8, "slash_heavy");
				Fx.impact(level, enemy.position(), 0.5, Strange.TEAL);
			}
			Sfx.play(level, player.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.1f, 1.4f);
		});

		// Aftermath: where you ended, the air keeps the steps for a moment.
		Tasks.later(late + 3, () -> {
			Vec3 end = player.position();
			Fx.burst(level, end.add(0, 1, 0), 1.6, Strange.TEAL, 10, 20, "step_stair");
			Fx.shards(level, end, 1.8, Strange.ICE, 8, 14);
		});
		return true;
	}

	/** Up to three enemies, each the nearest to the last, the first one in front of you. */
	private static List<LivingEntity> route(ServerPlayer player, Vec3 start, Vec3 facing) {
		List<LivingEntity> out = new ArrayList<>();
		Vec3 at = start;
		Vec3 ahead = facing;
		for (int i = 0; i < HOPS; i++) {
			LivingEntity best = null;
			double bestDistance = Double.MAX_VALUE;
			for (LivingEntity enemy : Gear.nearby(player.level(), at, REACH, Gear.enemies(player))) {
				Vec3 d = enemy.position().subtract(at);
				if (out.contains(enemy) || (i == 0 && !Gear.inCone(d.x, d.z, ahead.x, ahead.z, 50))) {
					continue;
				}
				if (d.lengthSqr() < bestDistance) {
					best = enemy;
					bestDistance = d.lengthSqr();
				}
			}
			if (best == null) {
				break;
			}
			out.add(best);
			Vec3 d = best.position().subtract(at).multiply(1, 0, 1);
			ahead = d.lengthSqr() < 1.0e-4 ? ahead : d.normalize();
			at = best.position();
		}
		return out;
	}

	/** A free spot just behind the enemy, or in front of it when the back is walled in. Null when neither fits. */
	private static @Nullable Vec3 landing(ServerPlayer player, LivingEntity target, Vec3 from) {
		Vec3 d = target.position().subtract(from).multiply(1, 0, 1);
		Vec3 dir = d.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, player.getYRot()) : d.normalize();
		double gap = target.getBbWidth() / 2 + 0.9;
		for (double sign : new double[] {1, -1}) {
			Vec3 spot = target.position().add(dir.scale(gap * sign));
			if (player.level().noCollision(player, player.getBoundingBox().move(spot.subtract(player.position())))) {
				return spot;
			}
		}
		return null;
	}
}
