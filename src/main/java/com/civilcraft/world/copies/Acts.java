package com.civilcraft.world.copies;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.StatMap;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Beam;
import com.civilcraft.vfx.Displays;
import com.civilcraft.vfx.Erupt;
import com.civilcraft.vfx.Scene;
import com.civilcraft.vfx.SceneVfx;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.vfx.Telegraph;
import com.civilcraft.vfx.Xf;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The verbs the copies' gear is written in. Each does one thing to the world and hands back who it touched, so an ability is a
 * line or two that says what is different about it. Damage is written for gear from the middle of the game and grows with the
 * copy the gear is from.
 */
public final class Acts {
	private static final Map<String, Map<UUID, Integer>> COUNTS = new HashMap<>();

	private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();

	private final Copy copy;

	Acts(Copy copy) {
		this.copy = copy;
	}

	/** An ability hit at the strength of this copy's gear. */
	public Hit hit(double damage) {
		return Hit.ability(damage * copy.power(), 0.8).ignoringIFrames();
	}

	public void strike(ServerPlayer player, LivingEntity target, double damage) {
		Damage.deal(target, player, hit(damage));
	}

	/** Runs a move that always works. */
	public static Predicate<AbilityUse> go(Consumer<ServerPlayer> act) {
		return use -> {
			act.accept(use.player());
			return true;
		};
	}

	/** Runs on whoever the ability was triggered by: what was hit, or what did the hitting. */
	public static Predicate<AbilityUse> onto(java.util.function.BiConsumer<ServerPlayer, LivingEntity> act) {
		return use -> {
			LivingEntity target = use.context().target();
			if (target == null || !target.isAlive()) {
				return false;
			}
			act.accept(use.player(), target);
			return true;
		};
	}

	/** True every {@code every}th time it is asked for this person. */
	public static boolean every(ServerPlayer player, String key, int every) {
		Map<UUID, Integer> counts = COUNTS.computeIfAbsent(key, k -> new HashMap<>());
		int count = counts.merge(player.getUUID(), 1, Integer::sum);
		if (count >= every) {
			counts.remove(player.getUUID());
			return true;
		}
		return false;
	}

	/** Where somebody is looking, up to {@code range} blocks off. */
	public static Vec3 aim(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		return player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	/** A sweep in front: {@code times} of a plain hit to everything in the cone. */
	public static List<LivingEntity> sweep(ServerPlayer player, int colour, double radius, double halfAngle, double times, double knockback) {
		Gear.slash(player, colour, radius, halfAngle * 2);
		return Gear.coneHit(player, radius, halfAngle, times, knockback, null);
	}

	/** A line through everything in front. */
	public List<LivingEntity> lance(ServerPlayer player, int colour, double range, double width, double damage) {
		Vec3 eye = player.getEyePosition().add(0, -0.3, 0), end = aim(player, range);
		List<LivingEntity> hit = Gear.along(player, eye, end, width);
		hit.forEach(target -> strike(player, target, damage));
		Beam.fire(player.level(), eye, end, new Beam.Options(colour, (float) width * 0.4f, 8, true));
		return hit;
	}

	/** A marked circle that goes off after {@code delay} ticks. {@code after} gets everyone it caught. */
	public void blast(ServerPlayer player, Vec3 at, int colour, double radius, int delay, double damage, Consumer<List<LivingEntity>> after) {
		ServerLevel level = player.level();
		Telegraph.circle(level, at, radius, Math.max(1, delay), colour).onFire(() -> after.accept(Damage.area(level, at, radius, player, hit(damage).knockback(0.5), Gear.enemies(player))));
	}

	/** The same, with blocks breaking out of the ground as it goes off. */
	public void eruption(ServerPlayer player, Vec3 at, int colour, double radius, int delay, double damage, BlockState block, Consumer<List<LivingEntity>> after) {
		blast(player, at, colour, radius, delay, damage, hit -> {
			Erupt.spikes(player.level(), at, radius, (int) (radius * 3), block, new Erupt.Options(2.6f, 0.9f, 14, 8));
			after.accept(hit);
		});
	}

	/** A patch of ground that acts on every enemy in it twice a second. */
	public static void patch(ServerPlayer player, Vec3 at, int colour, double radius, int ticks, Consumer<LivingEntity> each) {
		ServerLevel level = player.level();
		Telegraph.circle(level, at, radius, ticks, colour);
		Tasks.Handle pulse = Tasks.every(10, () -> Gear.nearby(level, at, radius, Gear.enemies(player)).forEach(each));
		Tasks.later(ticks, pulse::cancel);
	}

	/** Jumps from one enemy to the next nearest, {@code jumps} times. */
	public List<LivingEntity> chain(ServerPlayer player, LivingEntity first, int colour, int jumps, double reach, double damage) {
		Set<LivingEntity> hit = new HashSet<>();
		List<LivingEntity> order = new ArrayList<>();
		LivingEntity at = first;
		Vec3 from = player.getEyePosition().add(0, -0.4, 0);
		for (int i = 0; i <= jumps && at != null; i++) {
			hit.add(at);
			order.add(at);
			Vec3 to = at.getBoundingBox().getCenter();
			Beam.fire(player.level(), from, to, new Beam.Options(colour, 0.15f, 6, true));
			strike(player, at, damage);
			from = to;
			LivingEntity last = at;
			at = Gear.nearby(player.level(), to, reach, Gear.enemies(player)).stream().filter(each -> !hit.contains(each))
				.min(java.util.Comparator.comparingDouble(each -> each.distanceToSqr(last))).orElse(null);
		}
		return order;
	}

	/** Moves enemies towards a spot, or away from it when {@code strength} is below zero. */
	public static void pull(ServerPlayer player, Vec3 to, double radius, double strength) {
		for (LivingEntity enemy : Gear.nearby(player.level(), to, radius, Gear.enemies(player))) {
			if (!Gear.resistsControl(enemy)) {
				Vec3 way = to.subtract(enemy.position());
				enemy.setDeltaMovement(way.lengthSqr() < 0.1 ? Vec3.ZERO : way.normalize().scale(strength).add(0, 0.2, 0));
				enemy.needsSync = true;
			}
		}
	}

	/** Throws the person themself. */
	public static void leap(ServerPlayer player, double forward, double up) {
		Vec3 look = player.getLookAngle();
		player.setDeltaMovement(look.x * forward, up, look.z * forward);
		player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
		player.resetFallDistance();
	}

	/** Steps through the air to where somebody is looking. False when there is no room. */
	public static boolean blink(ServerPlayer player, double range) {
		Vec3 look = player.getLookAngle();
		for (double far = range; far >= 2; far -= 1) {
			Vec3 to = player.position().add(look.scale(far));
			BlockPos feet = BlockPos.containing(to);
			ServerLevel level = player.level();
			if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
				&& level.clip(new ClipContext(player.getEyePosition(), to.add(0, 1.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType()
					== net.minecraft.world.phys.HitResult.Type.MISS) {
				player.teleportTo(to.x, to.y, to.z);
				player.resetFallDistance();
				return true;
			}
		}
		return false;
	}

	/** Blocks that circle a spot for a while. Only to look at. */
	public static Scene ring(ServerLevel level, Vec3 at, BlockState block, int count, double radius, float size, int ticks) {
		Scene scene = Scene.at(level, at).budget(SceneVfx.Kind.COSMETIC, count);
		List<BlockDisplayElement> parts = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			parts.add(scene.add(Displays.block(block, Xf.identity().scale(0.01f))));
		}
		scene.every(2, () -> {
			for (int i = 0; i < count; i++) {
				double a = Math.PI * 2 * i / count + scene.age() * 0.12;
				scene.tween(parts.get(i), Xf.at(Math.cos(a) * radius, 0.4, Math.sin(a) * radius).rotY((float) Math.toDegrees(-a)).scale(size).centered(), 3);
			}
		});
		return scene.lifetime(ticks).start();
	}

	public static void effect(LivingEntity who, Holder<MobEffect> effect, double seconds, int level) {
		who.addEffect(new MobEffectInstance(effect, (int) (seconds * 20), Math.max(0, level - 1), true, true, true));
	}

	/** Stats for a while, scaled with the copy as gear is. Percentages are written as they are. */
	public void buff(ServerPlayer player, String key, double seconds, Object... stats) {
		Buffs.give(player, key, StatMap.of(Kit.scaled(copy, stats)), (int) (seconds * 20));
	}

	/** Plays a sound by its name, such as {@code block.wool.place}. */
	public static void sound(ServerLevel level, Vec3 at, String name, double volume, double pitch) {
		Sfx.play(level, at, SOUNDS.computeIfAbsent(name, key -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace(key))),
			(float) volume, (float) pitch);
	}

	public static void sound(net.minecraft.world.entity.Entity at, String name, double volume, double pitch) {
		if (at.level() instanceof ServerLevel level) {
			sound(level, at.position(), name, volume, pitch);
		}
	}

	public static void heal(ServerPlayer player, double share) {
		Damage.heal(player, com.civilcraft.stats.Vitals.maxHp(player) * share);
	}
}
