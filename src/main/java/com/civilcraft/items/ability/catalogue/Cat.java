package com.civilcraft.items.ability.catalogue;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.damage.DamageEvents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What the catalogue abilities share: a damage mark, a hold, an aim point and a guard for delayed steps. */
public final class Cat {
	/** Victim id to {expiry tick, extra damage percent}. Entries are dropped when they lapse. */
	private static final Map<UUID, long[]> MARKS = new HashMap<>();
	private static boolean ready;

	private Cat() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		DamageEvents.BEFORE_HIT.register(strike -> {
			UUID id = strike.victim().getUUID();
			long[] mark = MARKS.get(id);
			if (mark == null) {
				return;
			}
			if (Tasks.tick() < mark[0]) {
				strike.addPercent(mark[1]);
			} else {
				MARKS.remove(id);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MARKS.clear());
	}

	/** The victim takes {@code percent} more damage from every source for {@code ticks}. */
	public static void mark(LivingEntity victim, int percent, int ticks) {
		UUID id = victim.getUUID();
		MARKS.put(id, new long[] {Tasks.tick() + ticks, percent});
		Tasks.later(ticks + 1, () -> {
			long[] mark = MARKS.get(id);
			if (mark != null && Tasks.tick() >= mark[0]) {
				MARKS.remove(id);
			}
		});
	}

	public static boolean marked(LivingEntity victim) {
		long[] mark = MARKS.get(victim.getUUID());
		return mark != null && Tasks.tick() < mark[0];
	}

	/** Stands the target still. Our own bosses shrug it off. */
	public static void hold(LivingEntity target, int ticks) {
		if (!Gear.resistsControl(target)) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6, false, false));
		}
	}

	public static void blind(LivingEntity target, int ticks) {
		if (!Gear.resistsControl(target)) {
			target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, false));
		}
	}

	public static void lift(LivingEntity target, double power) {
		if (!Gear.resistsControl(target)) {
			target.push(0, power, 0);
			target.needsSync = true;
		}
	}

	public static boolean on(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved();
	}

	/** Runs later only if the player is still there. */
	public static void later(ServerPlayer player, int ticks, Runnable action) {
		Tasks.later(ticks, () -> {
			if (on(player)) {
				action.run();
			}
		});
	}

	public static List<LivingEntity> foes(ServerPlayer player, Vec3 centre, double radius) {
		return Gear.nearby(player.level(), centre, radius, Gear.enemies(player));
	}

	/** The aimed enemy's feet, else the first solid block in the line of sight, else the ground under the end of the line. */
	public static Vec3 aim(ServerPlayer player, double range) {
		LivingEntity enemy = Gear.aimedEnemy(player, range);
		if (enemy != null) {
			return enemy.position();
		}
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(range));
		ServerLevel level = player.level();
		BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.MISS) {
			return hit.getLocation();
		}
		BlockHitResult down = level.clip(new ClipContext(end, end.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return down.getType() == HitResult.Type.MISS ? end : down.getLocation();
	}

	public static Vec3 flat(ServerPlayer player) {
		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		return flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
	}

	public static void launch(ServerPlayer player, Vec3 velocity) {
		player.setDeltaMovement(velocity);
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
		player.resetFallDistance();
	}

	/** The yaw in degrees that faces along a direction, in the sense {@code Fx.slash} takes. */
	public static float yawOf(Vec3 direction) {
		return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
	}
}
