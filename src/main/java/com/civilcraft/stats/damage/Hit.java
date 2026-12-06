package com.civilcraft.stats.damage;

import com.civilcraft.vfx.DamageNumbers;
import org.jspecify.annotations.Nullable;

/**
 * A hit dealt through {@link Damage#deal}. {@code amount} is in HP before the victim's defense. When {@code scales}
 * is set and the attacker is a player, the attacker's stats apply: STRENGTH for MELEE and RANGED,
 * INTELLIGENCE x {@code scaling} and ABILITY_DAMAGE for ABILITY. {@code style} null picks one from the kind.
 */
public record Hit(double amount, Kind kind, boolean scales, boolean canCrit, double scaling, boolean ignoresIFrames,
	double knockback, DamageNumbers.@Nullable Style style) {

	public enum Kind {
		MELEE, RANGED, ABILITY, TRUE, MOB, ENVIRONMENT
	}

	/** {@code base} is the full weapon base, usually {@link Damage#meleeBase}. */
	public static Hit melee(double base) {
		return new Hit(base, Kind.MELEE, true, true, 0, false, 0.4, null);
	}

	public static Hit ranged(double base) {
		return new Hit(base, Kind.RANGED, true, true, 0, false, 0.2, null);
	}

	public static Hit ability(double base, double scaling) {
		return new Hit(base, Kind.ABILITY, true, false, scaling, false, 0, null);
	}

	/** Skips defense and Resistance. */
	public static Hit trueDamage(double amount) {
		return new Hit(amount, Kind.TRUE, false, false, 0, false, 0, null);
	}

	/** Boss and mob attacks: a fixed amount, reduced by the victim's defense. */
	public static Hit mob(double amount) {
		return new Hit(amount, Kind.MOB, false, false, 0, false, 0.4, null);
	}

	/** For multi-hit abilities: lands even inside the victim's invulnerability window. */
	public Hit ignoringIFrames() {
		return new Hit(amount, kind, scales, canCrit, scaling, true, knockback, style);
	}

	public Hit knockback(double strength) {
		return new Hit(amount, kind, scales, canCrit, scaling, ignoresIFrames, strength, style);
	}

	public Hit crits(boolean crits) {
		return new Hit(amount, kind, scales, crits, scaling, ignoresIFrames, knockback, style);
	}

	public Hit style(DamageNumbers.Style numberStyle) {
		return new Hit(amount, kind, scales, canCrit, scaling, ignoresIFrames, knockback, numberStyle);
	}

	public Hit amount(double newAmount) {
		return new Hit(newAmount, kind, scales, canCrit, scaling, ignoresIFrames, knockback, style);
	}
}
