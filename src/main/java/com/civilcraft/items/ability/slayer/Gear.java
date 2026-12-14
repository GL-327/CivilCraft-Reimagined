package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.AbilityUse;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Sets;
import com.civilcraft.items.gate.Gate;
import com.civilcraft.mobs.Mobs;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.Slash;
import com.civilcraft.vfx.Telegraph;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Small helpers the slayer and starter gear abilities share. */
public final class Gear {
	/** Pieces of a set that have to be worn for its bonus. */
	public static final int FULL_SET = 4;

	private Gear() {
	}

	/** 0 when the set is not fully worn, 1 for the base form, 2 when every piece is upgraded. */
	public static int setForm(ServerPlayer player, String setId) {
		ArmorSet set = Sets.find(setId);
		if (set == null) {
			return 0;
		}
		Sets.Worn worn = Sets.state(player, set);
		return worn.count() < FULL_SET ? 0 : worn.allUpgraded() ? 2 : 1;
	}

	/** 0 when the main hand is not this item, 1 for the base form, 2 for the upgraded one. */
	public static int weaponForm(ServerPlayer player, String itemId) {
		ItemStack stack = player.getMainHandItem();
		CustomItem item = CustomItems.of(stack);
		if (item == null || !item.id().equals(itemId) || Gate.blocked(player, stack)) {
			return 0;
		}
		return item.isUpgraded(stack) ? 2 : 1;
	}

	/** The handler of a passive whose effect is wired to combat or bow events; the entry exists for the tooltip and the trigger. */
	public static boolean onEvents(AbilityUse use) {
		return false;
	}

	public static boolean upgraded(AbilityUse use) {
		return use.item().isUpgraded(use.stack());
	}

	/**
	 * Things a player's ability may hurt: every mob, hostile or not, and any player they may fight where both stand. Never the
	 * wielder, never something that cannot be hurt, and a tamed animal only when its owner could be fought.
	 */
	public static Predicate<LivingEntity> enemies(ServerPlayer player) {
		return entity -> {
			if (entity == player || !entity.isAlive() || entity.isInvulnerable()) {
				return false;
			}
			if (entity instanceof ServerPlayer other) {
				return !other.isCreative() && !other.isSpectator() && Damage.pvpAllowed(player, other);
			}
			if (entity instanceof OwnableEntity owned && owned.getOwner() instanceof ServerPlayer owner) {
				return owner != player && Damage.pvpAllowed(player, owner);
			}
			if (!(entity instanceof Mob mob)) {
				return false;
			}
			// A beast one of our systems put there and keeps (a caravan's train) is left alone, unless it is a fight's own mob or has turned on the wielder.
			return mob instanceof Enemy || !Mobs.isOwned(mob) || Mobs.isTyped(mob) || mob.getTarget() == player;
		};
	}

	/** Players an ability may heal or help: the wielder and everyone they could not fight where they stand. */
	public static boolean friendly(ServerPlayer player, ServerPlayer other) {
		return other == player || other.isAlive() && !other.isSpectator() && !enemies(player).test(other);
	}

	/** Our own typed mobs (bosses and slayer bosses) shrug off crowd control. */
	public static boolean resistsControl(LivingEntity entity) {
		return Mobs.isTyped(entity);
	}

	public static void slow(LivingEntity entity, int percent, int ticks) {
		if (!resistsControl(entity)) {
			entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, slowAmplifier(percent), false, false));
		}
	}

	/** Slowness is 15% per level, so 15% is amplifier 0 and 30% is amplifier 1. */
	public static int slowAmplifier(int percent) {
		return Math.max(0, Math.round(percent / 15f) - 1);
	}

	/** A ground circle that slows every enemy standing in it. */
	public static void slowZone(ServerPlayer owner, Vec3 pos, double radius, int ticks, int percent, int colour) {
		ServerLevel level = owner.level();
		Telegraph.circle(level, pos, radius, ticks, colour);
		Tasks.Handle pulse = Tasks.every(10, () -> {
			for (LivingEntity enemy : nearby(level, pos, radius, enemies(owner))) {
				slow(enemy, percent, 25);
			}
		});
		Tasks.later(ticks, pulse::cancel);
	}

	public static List<LivingEntity> nearby(ServerLevel level, Vec3 centre, double radius, Predicate<LivingEntity> who) {
		double reach = radius * radius;
		return level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(centre, radius * 2, radius * 2, radius * 2),
			entity -> entity.isAlive() && !(entity instanceof Player) && who.test(entity) && entity.getBoundingBox().distanceToSqr(centre) <= reach);
	}

	public static @Nullable LivingEntity nearestEnemy(ServerPlayer player, Vec3 centre, double radius) {
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		for (LivingEntity entity : nearby(player.level(), centre, radius, enemies(player))) {
			double distance = entity.distanceToSqr(centre);
			if (distance < bestDistance) {
				best = entity;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** The nearest enemy the player is looking at within {@code range} blocks. */
	public static @Nullable LivingEntity aimedEnemy(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(range));
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		var box = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1);
		for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && enemies(player).test(e))) {
			Optional<Vec3> hit = entity.getBoundingBox().inflate(0.3).clip(eye, end);
			if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDistance) {
				best = entity;
				bestDistance = eye.distanceToSqr(hit.get());
			}
		}
		return best;
	}

	/** Every enemy whose body the segment {@code from} to {@code to} passes through, widened by {@code width}. */
	public static List<LivingEntity> along(ServerPlayer player, Vec3 from, Vec3 to, double width) {
		var box = new net.minecraft.world.phys.AABB(from, to).inflate(width + 1);
		List<LivingEntity> hit = new ArrayList<>();
		for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && enemies(player).test(e))) {
			if (entity.getBoundingBox().inflate(width).clip(from, to).isPresent()) {
				hit.add(entity);
			}
		}
		return hit;
	}

	/** Whether a point lies in the horizontal cone that opens {@code halfAngle} degrees either side of {@code facing}. */
	public static boolean inCone(double dx, double dz, double facingX, double facingZ, double halfAngle) {
		double length = Math.sqrt(dx * dx + dz * dz);
		double facing = Math.sqrt(facingX * facingX + facingZ * facingZ);
		if (length < 1e-6 || facing < 1e-6) {
			return true;
		}
		double cos = (dx * facingX + dz * facingZ) / (length * facing);
		return cos >= Math.cos(Math.toRadians(halfAngle)) - 1e-9;
	}

	/** Hits every enemy in front of the player, inside the cone and radius, for {@code multiplier} of one weapon hit. */
	public static List<LivingEntity> coneHit(ServerPlayer player, double radius, double halfAngle, double multiplier, double knockback, @Nullable LivingEntity skip) {
		Vec3 look = player.getLookAngle();
		Vec3 origin = player.position();
		Hit hit = Hit.melee(Damage.meleeBase(player) * multiplier).knockback(knockback);
		return Damage.area(player.level(), origin, radius, player, hit, entity -> entity != skip && enemies(player).test(entity)
			&& inCone(entity.getX() - origin.x, entity.getZ() - origin.z, look.x, look.z, halfAngle));
	}

	/** A sweep of the player's weapon in front of them, tinted {@code colour}. */
	public static void slash(ServerPlayer player, int colour, double radius, double sweep) {
		Slash.arc(player.level(), player.getEyePosition(), player.getYRot(), player.getXRot(), radius, sweep, player.getMainHandItem(), new Slash.Options(4, colour, true));
	}

	/** Counts hits and says when every Nth one is reached. A different target restarts the count when it is tracked per target. */
	public static final class Streak {
		private @Nullable UUID target;
		private int count;

		/** Whether the next {@link #advance} will complete the streak, without counting anything. */
		public boolean due(@Nullable UUID hit, int every) {
			return (hit != null && !hit.equals(target) ? 1 : count + 1) >= every;
		}

		public boolean advance(@Nullable UUID hit, int every) {
			if (hit != null && !hit.equals(target)) {
				target = hit;
				count = 0;
			}
			count++;
			if (count >= every) {
				count = 0;
				return true;
			}
			return false;
		}
	}
}
