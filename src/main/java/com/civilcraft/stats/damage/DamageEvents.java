package com.civilcraft.stats.damage;

import com.civilcraft.mobs.MobProfile;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** Hooks into every hit and kill. Enchants, reforges, set bonuses, relics, perks and bestiary bonuses plug in here. */
public final class DamageEvents {
	@FunctionalInterface
	public interface BeforeHit {
		void modify(Strike strike);
	}

	@FunctionalInterface
	public interface AfterHit {
		/** {@code amount} is the HP the victim actually lost from this hit. */
		void hit(LivingEntity victim, @Nullable Entity attacker, double amount, boolean crit, Hit.Kind kind);
	}

	@FunctionalInterface
	public interface MobKilled {
		/** {@code shares} maps each player who hurt the mob to their fraction of the damage; the values add up to 1. */
		void killed(@Nullable ServerPlayer killer, LivingEntity mob, MobProfile profile, Map<UUID, Double> shares);
	}

	@FunctionalInterface
	public interface PlayerKilled {
		void killed(ServerPlayer victim, @Nullable LivingEntity killer, DamageSource cause);
	}

	public static final Event<BeforeHit> BEFORE_HIT = EventFactory.createArrayBacked(BeforeHit.class, listeners -> strike -> {
		for (BeforeHit listener : listeners) {
			listener.modify(strike);
		}
	});

	public static final Event<AfterHit> AFTER_HIT = EventFactory.createArrayBacked(AfterHit.class, listeners -> (victim, attacker, amount, crit, kind) -> {
		for (AfterHit listener : listeners) {
			listener.hit(victim, attacker, amount, crit, kind);
		}
	});

	public static final Event<MobKilled> MOB_KILLED = EventFactory.createArrayBacked(MobKilled.class, listeners -> (killer, mob, profile, shares) -> {
		for (MobKilled listener : listeners) {
			listener.killed(killer, mob, profile, shares);
		}
	});

	public static final Event<PlayerKilled> PLAYER_KILLED = EventFactory.createArrayBacked(PlayerKilled.class, listeners -> (victim, killer, cause) -> {
		for (PlayerKilled listener : listeners) {
			listener.killed(victim, killer, cause);
		}
	});

	private DamageEvents() {
	}
}
