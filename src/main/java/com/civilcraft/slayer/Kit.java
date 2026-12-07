package com.civilcraft.slayer;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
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

	private static final Identifier NO_JUMP = Ids.of("root_no_jump");
	private static final int FLOOR_SEARCH_UP = 4;
	private static final int FLOOR_SEARCH_DOWN = 8;
	private static final double HUNT_RANGE = 24;
	private static final double WAVE_LIFT = 0.2;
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
		// Jump Boost cannot hold a jump down any more: a high level launches the player skyward. Zero jump strength does.
		AttributeInstance jump = player.getAttribute(Attributes.JUMP_STRENGTH);
		if (jump != null) {
			jump.addOrUpdateTransientModifier(new AttributeModifier(NO_JUMP, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			Tasks.later(ticks, () -> jump.removeModifier(NO_JUMP));
		}
	}

	public static void effect(LivingEntity victim, Holder<MobEffect> effect, int ticks, int amplifier) {
		victim.addEffect(new MobEffectInstance(effect, ticks, amplifier));
	}

	/** True when the player is clear of the ground by about a block, which is what jumping over a low wave means. */
	public static boolean airborne(ServerLevel level, Player player) {
		return level.noCollision(player, player.getBoundingBox().move(0, -0.9, 0));
	}

	/**
	 * {@code lines} lanes spread over {@code arcDegrees} around the direction from {@code from} to {@code aim}, all
	 * telegraphed together; each fires a beam from {@code muzzle} blocks up. A player in two lanes is hit once, as the
	 * second hit lands inside the invulnerability window.
	 */
	public static void fan(BossFight fight, Vec3 from, Vec3 aim, int lines, double arcDegrees, double length, double width,
		int windup, int colour, double raw, double muzzle) {
		ServerLevel level = fight.level();
		Vec3 direction = flat(aim.subtract(from));
		for (int i = 0; i < lines; i++) {
			double angle = Math.toRadians(arcDegrees) * (lines == 1 ? 0 : (double) i / (lines - 1) - 0.5);
			Vec3 to = from.add(rotate(direction, angle).scale(length));
			Telegraph marker = Telegraph.line(level, from, to, width, windup, colour);
			fight.mark(marker, () -> {
				fight.hit(marker, raw, 0.5, from);
				Beam.fire(level, from.add(0, muzzle, 0), to.add(0, 1, 0), Beam.Options.DEFAULT.withColour(colour));
			});
		}
	}

	/**
	 * A ring one block high that rolls out from {@code at} for {@code ticks} at {@code speed} blocks a tick. Players on
	 * the ground as it passes are hit once for {@code raw}; a jump clears it.
	 */
	public static void wave(BossFight fight, Vec3 at, double speed, int ticks, double raw, ParticleOptions particle, Consumer<ServerPlayer> onHit) {
		ServerLevel level = fight.level();
		Set<UUID> struck = new HashSet<>();
		for (int t = 1; t <= ticks; t++) {
			double radius = speed * t;
			fight.after(t, () -> {
				Sfx.circle(level, at.add(0, 0.4, 0), radius, particle, (int) (radius * 5) + 8);
				for (ServerPlayer player : fight.present()) {
					double distance = Math.hypot(player.getX() - at.x, player.getZ() - at.z);
					// Judged once, as the ring overtakes the player, so a jump timed anywhere in its ten ticks of air clears it.
					boolean grounded = !level.noCollision(player, player.getBoundingBox().move(0, -WAVE_LIFT, 0));
					if (distance <= radius && struck.add(player.getUUID()) && grounded
						&& Damage.deal(player, fight.boss(), Hit.mob(fight.damage(raw)).knockback(0))) {
						onHit.accept(player);
					}
				}
			});
		}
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
