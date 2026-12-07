package com.civilcraft.stats.damage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * A hit being resolved, handed to {@link DamageEvents#BEFORE_HIT} listeners. The result is
 * {@code (base + flat) * factor * (1 + percent/100) * multiplier}, then the victim's defense. {@code factor} is the
 * attacker's own scaling (strength and crit, or intelligence). Listeners only adjust numbers here: no side effects,
 * because the hit can still be blocked or land inside the invulnerability window.
 */
public final class Strike {
	private final LivingEntity victim;
	private final @Nullable Entity attacker;
	private final Hit.Kind kind;
	private final boolean crit;
	private final double base;
	private final double factor;
	private double flat;
	private double percent;
	private double multiplier = 1;
	private @Nullable DamageSource source;

	Strike(LivingEntity victim, @Nullable Entity attacker, Hit.Kind kind, boolean crit, double base, double factor) {
		this.victim = victim;
		this.attacker = attacker;
		this.kind = kind;
		this.crit = crit;
		this.base = base;
		this.factor = factor;
	}

	public LivingEntity victim() {
		return victim;
	}

	public @Nullable Entity attacker() {
		return attacker;
	}

	/** The attacking player, or the player who owns the projectile; null for mobs and the world. */
	public @Nullable ServerPlayer player() {
		return attacker instanceof ServerPlayer player ? player : null;
	}

	/** The vanilla source of a hit that came in through {@code hurtServer}; null for hits dealt through {@link Damage#deal}. */
	public @Nullable DamageSource source() {
		return source;
	}

	Strike from(@Nullable DamageSource damageSource) {
		this.source = damageSource;
		return this;
	}

	public Hit.Kind kind() {
		return kind;
	}

	public boolean crit() {
		return crit;
	}

	public double base() {
		return base;
	}

	/** Adds to the base before any scaling: "+50 damage". */
	public void addFlat(double amount) {
		flat += amount;
	}

	/** Additive with every other percent bonus: "+10% damage". */
	public void addPercent(double amount) {
		percent += amount;
	}

	/** Separate multiplier: "x1.5 against undead", or below 1 to reduce the hit. */
	public void multiply(double factorToApply) {
		multiplier *= factorToApply;
	}

	double result() {
		return Math.max(0, (base + flat) * factor * Math.max(0, 1 + percent / 100) * multiplier);
	}
}
