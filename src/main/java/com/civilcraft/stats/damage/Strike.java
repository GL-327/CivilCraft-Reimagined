package com.civilcraft.stats.damage;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * A hit being resolved, handed to {@link DamageEvents#BEFORE_HIT} listeners. The result is
 * {@code (base + flat) * factor * (1 + percent/100) * multiplier}, then the victim's defense. {@code factor} is the
 * attacker's own scaling (strength and crit, or intelligence). Listeners only adjust numbers here: no side effects,
 * because the hit can still be blocked or land inside the invulnerability window. Anything that spends a charge on
 * the hit goes through {@link #absorb} or {@link #onLand}, which only run if damage really reaches the victim.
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
	private double defensePierce;
	private @Nullable DamageSource source;
	private double absorbLeft = 1;
	private @Nullable Runnable absorbed;
	private final List<Runnable> landed = new ArrayList<>();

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

	/** Ignores a fraction (0..0.85) of the victim's Defense on this hit. */
	public void addDefensePierce(double fraction) {
		if (fraction > 0) {
			defensePierce = Math.min(0.85, defensePierce + fraction);
		}
	}

	public double defensePierce() {
		return defensePierce;
	}

	/** True while nothing has cut this hit to nothing yet, so a block would have something to block. */
	public boolean dealsDamage() {
		return unabsorbed() > 0;
	}

	/**
	 * Blocks the hit, letting only {@code left} of it through (0 for all of it), and runs {@code spent} if the hit
	 * would really have dealt damage: not if something else blocks or cancels it, or the invulnerability window
	 * swallows it. Returns false, spending nothing, if the hit is already nothing or another block claimed it.
	 */
	public boolean absorb(double left, Runnable spent) {
		if (absorbed != null || !dealsDamage()) {
			return false;
		}
		absorbLeft = Math.max(0, Math.min(1, left));
		absorbed = spent;
		return true;
	}

	/** Runs {@code action} when this hit deals damage to the victim, for counters that should not tick on a wasted hit. */
	public void onLand(Runnable action) {
		landed.add(action);
	}

	@Nullable Runnable absorbedBy() {
		return absorbed;
	}

	double absorbLeft() {
		return absorbLeft;
	}

	List<Runnable> landed() {
		return landed;
	}

	/** The hit as it would land with no block applied. */
	double unabsorbed() {
		return Math.max(0, (base + flat) * factor * Math.max(0, 1 + percent / 100) * multiplier);
	}

	double result() {
		return unabsorbed() * absorbLeft;
	}
}
