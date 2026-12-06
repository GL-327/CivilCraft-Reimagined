package com.civilcraft.skills;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.mobs.MobProfile;
import com.civilcraft.mobs.MobTiers;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.stats.Mana;
import com.civilcraft.stats.Vitals;
import com.civilcraft.stats.damage.Damage;
import com.civilcraft.stats.damage.DamageEvents;
import com.civilcraft.stats.damage.Hit;
import com.civilcraft.stats.damage.Strike;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Perks that change how fights go: damage bonuses, damage taken, kill rewards and the fall and lava immunities. */
final class CombatPerks {
	/** Damage a mob took from the world (fire, falls, drowning); a mob that mostly died of that was farmed, not fought. */
	static final AttachmentType<Double> ENVIRONMENT_DAMAGE = AttachmentRegistry.create(Ids.of("environment_damage"));

	private static final int MOMENTUM_WINDOW_TICKS = 20;
	private static final double MOMENTUM_MAX = 5;
	private static final double MERCY_BELOW = 0.25;
	private static final double DUELIST_RADIUS = 10;
	private static final double BRAWLER_RADIUS = 6;
	private static final int BRAWLER_COUNT = 3;
	private static final double RALLY_RADIUS = 12;

	/** The tick of a player's last landed hit and how many hits in a row were each within a second of the one before. */
	private record Chain(long lastHit, int hits) {
	}

	private static final Map<UUID, Chain> CHAINS = new HashMap<>();

	private CombatPerks() {
	}

	static void init() {
		DamageEvents.BEFORE_HIT.register(CombatPerks::beforeHit);
		DamageEvents.AFTER_HIT.register(CombatPerks::afterHit);
		DamageEvents.MOB_KILLED.register(CombatPerks::killed);
		BossFight.ENDED.register(CombatPerks::bossEnded);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !negated(player, source));
		ServerPlayerEvents.LEAVE.register(player -> CHAINS.remove(player.getUUID()));
	}

	/** Light Step, Bark Grip and Magma Grip: damage that is simply not taken. */
	private static boolean negated(ServerPlayer player, DamageSource source) {
		if (source.is(DamageTypes.HOT_FLOOR)) {
			return Perks.has(player, Perk.MAGMA_GRIP);
		}
		if (source.is(DamageTypeTags.IS_FALL) && player.fallDistance < Perk.LIGHT_STEP.value()) {
			ItemStack held = player.getMainHandItem();
			return held.is(ItemTags.PICKAXES) && Perks.has(player, Perk.LIGHT_STEP)
				|| held.is(ItemTags.AXES) && Perks.has(player, Perk.BARK_GRIP);
		}
		return false;
	}

	private static void beforeHit(Strike strike) {
		if (strike.victim() instanceof ServerPlayer victim && strike.kind() != Hit.Kind.ENVIRONMENT
			&& Perks.has(victim, Perk.MANA_SHELL) && manaFull(victim)) {
			strike.multiply(1 - Perk.MANA_SHELL.value() / 100);
		}
		ServerPlayer player = strike.player();
		Hit.Kind kind = strike.kind();
		if (player == null || player == strike.victim() || (kind != Hit.Kind.MELEE && kind != Hit.Kind.RANGED && kind != Hit.Kind.ABILITY)) {
			return;
		}
		SkillData data = Skills.data(player);
		double percent = 0;
		if (data.has(Perk.WARBORN)) {
			percent += Perk.WARBORN.value();
		}
		LivingEntity victim = strike.victim();
		if (data.has(Perk.MERCY_STROKE) && victim.getHealth() / victim.getMaxHealth() < MERCY_BELOW) {
			percent += Perk.MERCY_STROKE.value();
		}
		if (data.has(Perk.DUELIST) && hostilesNear(player, DUELIST_RADIUS) == 1) {
			percent += Perk.DUELIST.value();
		}
		if (data.has(Perk.BRAWLER) && hostilesNear(player, BRAWLER_RADIUS) >= BRAWLER_COUNT) {
			percent += Perk.BRAWLER.value();
		}
		if (data.has(Perk.MOMENTUM)) {
			Chain chain = CHAINS.get(player.getUUID());
			if (chain != null && Tasks.tick() - chain.lastHit() <= MOMENTUM_WINDOW_TICKS) {
				percent += Math.min(MOMENTUM_MAX, chain.hits() * Perk.MOMENTUM.value());
			}
		}
		if (kind == Hit.Kind.ABILITY && data.has(Perk.OVERFLOW) && manaFull(player)) {
			percent += Perk.OVERFLOW.value();
		}
		if (percent > 0) {
			strike.addPercent(percent);
		}
	}

	private static void afterHit(LivingEntity victim, @Nullable Entity attacker, double amount, boolean crit, Hit.Kind kind) {
		if (victim instanceof ServerPlayer player) {
			Perks.damaged(player);
		} else if (kind == Hit.Kind.ENVIRONMENT) {
			victim.setAttached(ENVIRONMENT_DAMAGE, environmentDamage(victim) + amount);
		}
		if (attacker instanceof ServerPlayer player && victim != player && (kind == Hit.Kind.MELEE || kind == Hit.Kind.RANGED)
			&& Perks.has(player, Perk.MOMENTUM)) {
			long now = Tasks.tick();
			Chain chain = CHAINS.get(player.getUUID());
			boolean continued = chain != null && now - chain.lastHit() <= MOMENTUM_WINDOW_TICKS;
			CHAINS.put(player.getUUID(), new Chain(now, continued ? chain.hits() + 1 : 1));
		}
	}

	static double environmentDamage(LivingEntity mob) {
		Double dealt = mob.getAttached(ENVIRONMENT_DAMAGE);
		return dealt == null ? 0 : dealt;
	}

	private static void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares) {
		if (killer == null) {
			return;
		}
		if (profile.tier() > 0 && Perks.has(killer, Perk.SCAVENGER)) {
			long bonus = Math.round(MobTiers.coins(profile.level(), profile.tier()) * Perk.SCAVENGER.value() / 100);
			if (bonus > 0) {
				Coins.give(killer.getUUID(), bonus, Reason.MOB_KILL, "Scavenger");
			}
		}
		Perks.startBuff(killer, Perk.BLOODRUSH);
	}

	private static void bossEnded(BossFight fight, boolean defeated) {
		if (!defeated) {
			return;
		}
		for (ServerPlayer rallier : fight.present()) {
			if (!Perks.has(rallier, Perk.RALLY)) {
				continue;
			}
			for (ServerPlayer ally : fight.level().players()) {
				if (ally != rallier && ally.isAlive() && ally.distanceToSqr(rallier) <= RALLY_RADIUS * RALLY_RADIUS) {
					Damage.heal(ally, Vitals.maxHp(ally) * Perk.RALLY.value() / 100);
				}
			}
		}
	}

	private static boolean manaFull(ServerPlayer player) {
		return Mana.current(player) >= Mana.max(player);
	}

	private static int hostilesNear(ServerPlayer player, double radius) {
		double reach = radius * radius;
		return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
			mob -> mob instanceof Enemy && mob.isAlive() && mob.distanceToSqr(player) <= reach).size();
	}
}
