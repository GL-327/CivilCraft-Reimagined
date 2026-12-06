package com.civilcraft.slayer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Small helpers the family fights share: geometry on the ground, effects on players, mobs that keep hunting. */
public final class Kit {
	public static final int RED = 0xFF3322;
	public static final int ORANGE = 0xFFAA22;
	public static final int PURPLE = 0xB04CFF;

	private static final int FLOOR_SEARCH_UP = 4;
	private static final int FLOOR_SEARCH_DOWN = 8;
	private static final double HUNT_RANGE = 24;
	private static final double POINTS_PER_KNOCKBACK = 2.5;

	private Kit() {
	}

	/** The unit direction of {@code v} on the ground plane; east when it has no horizontal part. */
	public static Vec3 flat(Vec3 v) {
		Vec3 horizontal = new Vec3(v.x, 0, v.z);
		return horizontal.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : horizontal.normalize();
	}

	/** {@code v} turned by {@code radians} around the vertical axis. */
	public static Vec3 rotate(Vec3 v, double radians) {
		double cos = Math.cos(radians), sin = Math.sin(radians);
		return new Vec3(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
	}

	/** The spot on the ground at (x, z) near {@code refY}: the top of the first solid block going down, else {@code refY}. */
	public static Vec3 ground(ServerLevel level, double x, double z, double refY) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int top = (int) Math.floor(refY) + FLOOR_SEARCH_UP;
		for (int y = top; y >= top - FLOOR_SEARCH_UP - FLOOR_SEARCH_DOWN; y--) {
			pos.set(Math.floor(x), y, Math.floor(z));
			if (!level.isLoaded(pos)) {
				break;
			}
			var state = level.getBlockState(pos);
			if (state.getFluidState().isEmpty() && !state.getCollisionShape(level, pos).isEmpty()) {
				return new Vec3(x, y + state.getCollisionShape(level, pos).max(Direction.Axis.Y), z);
			}
		}
		return new Vec3(x, refY, z);
	}

	/** Knockback strength for a catalog figure given in blocks of travel. */
	public static double blocks(double blocksOfKnockback) {
		return blocksOfKnockback / POINTS_PER_KNOCKBACK;
	}

	/** Holds a player in place: no walking, no jumping. */
	public static void root(ServerPlayer player, int ticks) {
		player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6, false, false, true));
		player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, ticks, 128, false, false, false));
	}

	public static void effect(LivingEntity victim, Holder<MobEffect> effect, int ticks, int amplifier) {
		victim.addEffect(new MobEffectInstance(effect, ticks, amplifier));
	}

	/** True when the player is clear of the ground by about a block, which is what jumping over a low wave means. */
	public static boolean airborne(ServerLevel level, Player player) {
		return level.noCollision(player, player.getBoundingBox().move(0, -0.9, 0));
	}

	/** Picks a fight back up for a mob that dropped its target (spiders calm down in daylight). */
	public static void hunt(Mob mob) {
		if (mob.getTarget() != null && mob.getTarget().isAlive()) {
			return;
		}
		Player nearest = mob.level().getNearestPlayer(mob, HUNT_RANGE);
		mob.setTarget(nearest != null && !nearest.isCreative() && !nearest.isSpectator() ? nearest : null);
	}

	/** The nearest of {@code players} to {@code point}, or null. */
	public static @Nullable ServerPlayer nearest(Iterable<ServerPlayer> players, Vec3 point) {
		ServerPlayer best = null;
		for (ServerPlayer player : players) {
			if (best == null || player.position().distanceToSqr(point) < best.position().distanceToSqr(point)) {
				best = player;
			}
		}
		return best;
	}
}
