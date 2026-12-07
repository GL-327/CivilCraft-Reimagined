package com.civilcraft.items.enchant;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.vfx.DamageNumbers;
import com.civilcraft.vfx.Sfx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The bow enchants: Seeker steers arrows, Splinter shatters them, Snare roots what they hit. */
final class BowEnchants {
	private static final Identifier ROOT = Ids.of("snare");
	private static final int MAX_SEEKING = 48;
	private static final int SEEK_LIFETIME = 100;
	private static final double SEEK_RANGE = 24;
	/** Cos of the 25 degree cone an arrow may lock on within. */
	private static final double CONE = Math.cos(Math.toRadians(25));

	private record Seeking(AbstractArrow arrow, double degrees, long expires) {
	}

	private static final List<Seeking> SEEKING = new ArrayList<>();
	/** When each rooted target may be rooted again. */
	private static final Map<UUID, Long> SNARE_READY = new HashMap<>();

	private BowEnchants() {
	}

	static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && !arrow.isLoadedFromDisk() && arrow.getOwner() instanceof ServerPlayer) {
				track(arrow);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1, BowEnchants::steer));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SEEKING.clear();
			SNARE_READY.clear();
		});
		DamageEvents.AFTER_HIT.register(BowEnchants::hit);
	}

	private static void track(AbstractArrow arrow) {
		ItemStack bow = arrow.getWeaponItem();
		int level = bow == null ? 0 : StackEnchants.level(bow, "seeker");
		if (level > 0 && SEEKING.size() < MAX_SEEKING) {
			SEEKING.add(new Seeking(arrow, Enchants.get("seeker").value(level), Tasks.tick() + SEEK_LIFETIME));
		}
	}

	private static void steer() {
		for (Iterator<Seeking> it = SEEKING.iterator(); it.hasNext(); ) {
			Seeking seek = it.next();
			AbstractArrow arrow = seek.arrow();
			if (arrow.isRemoved() || Tasks.tick() > seek.expires() || !(arrow.level() instanceof ServerLevel level)) {
				it.remove();
				continue;
			}
			Vec3 velocity = arrow.getDeltaMovement();
			double speed = velocity.length();
			if (speed < 0.1) {
				it.remove();
				continue;
			}
			Vec3 heading = velocity.scale(1 / speed);
			LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(SEEK_RANGE),
					e -> e != arrow.getOwner() && Targets.enemy(e)).stream()
				.filter(e -> e.getBoundingBox().getCenter().subtract(arrow.position()).normalize().dot(heading) >= CONE)
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(arrow)))
				.orElse(null);
			if (target != null) {
				arrow.setDeltaMovement(turned(heading, target.getBoundingBox().getCenter().subtract(arrow.position()).normalize(), seek.degrees()).scale(speed));
				arrow.needsSync = true;
			}
		}
	}

	/** {@code heading} rotated toward {@code wanted} by at most {@code degrees}; both unit vectors. */
	static Vec3 turned(Vec3 heading, Vec3 wanted, double degrees) {
		double angle = Math.acos(Math.clamp(heading.dot(wanted), -1, 1));
		if (angle < 1e-6) {
			return heading;
		}
		double t = Math.min(1, Math.toRadians(degrees) / angle);
		return heading.scale(1 - t).add(wanted.scale(t)).normalize();
	}

	private static void hit(LivingEntity victim, Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (kind != Hit.Kind.RANGED || !(attacker instanceof ServerPlayer player) || victim instanceof Player || !(victim.level() instanceof ServerLevel level)) {
			return;
		}
		ItemStack bow = player.getMainHandItem();
		int splinter = StackEnchants.level(bow, "splinter");
		if (splinter > 0) {
			shatter(player, victim, level, amount, (int) Enchants.get("splinter").value(splinter));
		}
		int snare = StackEnchants.level(bow, "snare");
		if (snare > 0 && BowShots.lastShotWasFull(player) && !Targets.boss(victim) && SNARE_READY.getOrDefault(victim.getUUID(), 0L) <= Tasks.tick()) {
			root(victim, level, Enchants.get("snare").value(snare));
		}
	}

	/** Each shard hits the nearest enemies within 3 blocks of the struck one, the struck one included, for 15% of the arrow. */
	private static void shatter(ServerPlayer player, LivingEntity victim, ServerLevel level, double amount, int shards) {
		List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(3), e -> Targets.enemy(e) && e.distanceTo(victim) <= 3)
			.stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(victim))).toList();
		if (near.isEmpty()) {
			return;
		}
		Hit shard = Hit.trueDamage(amount * 0.15).ignoringIFrames().style(DamageNumbers.Style.NORMAL);
		Vec3 from = victim.position().add(0, victim.getBbHeight() / 2, 0);
		for (int i = 0; i < shards; i++) {
			LivingEntity target = near.get(i % near.size());
			Damage.deal(target, player, shard);
			Sfx.line(level, from, target.position().add(0, target.getBbHeight() / 2, 0), ParticleTypes.CRIT, 0.3);
		}
	}

	private static void root(LivingEntity victim, ServerLevel level, double seconds) {
		AttributeInstance speed = victim.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		int ticks = (int) Math.round(seconds * 20);
		speed.addOrUpdateTransientModifier(new AttributeModifier(ROOT, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		SNARE_READY.put(victim.getUUID(), Tasks.tick() + 200);
		if (SNARE_READY.size() > 128) {
			SNARE_READY.values().removeIf(ready -> ready <= Tasks.tick());
		}
		if (victim instanceof Mob mob) {
			mob.getNavigation().stop();
		}
		Sfx.circle(level, victim.position().add(0, 0.1, 0), 0.9, ParticleTypes.COMPOSTER, 18);
		Sfx.circle(level, victim.position().add(0, 0.6, 0), 0.7, ParticleTypes.COMPOSTER, 14);
		Tasks.later(ticks, () -> speed.removeModifier(ROOT));
	}
}
