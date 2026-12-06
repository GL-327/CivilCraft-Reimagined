package com.civilcraft.stats.damage;

import java.util.HashMap;
import java.util.Map;

/** The combat formulas from the design, free of Minecraft types. Amounts are HP unless named vanilla. */
public final class CombatMath {
	/** One vanilla health point (half a heart) is 5 HP. */
	public static final double HP_PER_VANILLA = 5;
	public static final double BASE_HIT = 5;
	public static final double SWEEP_FRACTION = 0.25;
	/** Vanilla scales environmental damage against a 20-point bar; we keep that as a fraction of max HP. */
	public static final double VANILLA_BAR = 20;

	private CombatMath() {
	}

	/** Vanilla's own curve for a swing made before the cooldown refilled ({@code Player.baseDamageScaleFactor}). */
	public static double cooldownScale(double attackStrength) {
		double s = Math.clamp(attackStrength, 0, 1);
		return 0.2 + s * s * 0.8;
	}

	/** Strength and crit as one multiplier on a melee or ranged base. */
	public static double physicalFactor(double strength, boolean crit, double critDamage) {
		return (1 + strength / 100) * (crit ? 1 + critDamage / 100 : 1);
	}

	/** {@code (5 + DAMAGE) * (1 + STRENGTH/100) * crit}, before bonuses and the cooldown. */
	public static double melee(double weaponDamage, double strength, boolean crit, double critDamage) {
		return (BASE_HIT + weaponDamage) * physicalFactor(strength, crit, critDamage);
	}

	public static double abilityFactor(double intelligence, double scaling, double abilityDamage) {
		return (1 + intelligence / 100 * scaling) * (1 + abilityDamage / 100);
	}

	/** A vanilla weapon's attack damage attribute (1 for an empty hand) as a DAMAGE stat. */
	public static double vanillaWeaponDamage(double attackDamageAttribute) {
		return Math.max(0, attackDamageAttribute - 1) * HP_PER_VANILLA;
	}

	public static double armorDefense(double armor, double toughness) {
		return armor * 5 + toughness * 2.5;
	}

	/** Projectile draw from launch speed; a fully drawn bow launches at 3 blocks per tick, a trident at 2.5. */
	public static double drawScale(double launchSpeed, double fullSpeed) {
		return Math.clamp(launchSpeed / fullSpeed, 0, 1);
	}

	/** Ranged base: the shooter's own DAMAGE scaled by draw, plus whatever the vanilla projectile brings beyond 1 point. */
	public static double rangedBase(double weaponDamage, double draw, double vanillaProjectileDamage) {
		return (BASE_HIT + weaponDamage) * draw + Math.max(0, vanillaProjectileDamage - 1) * HP_PER_VANILLA;
	}

	public static double afterDefense(double raw, double defense) {
		return raw * 100 / (100 + Math.max(0, defense));
	}

	/** Each Resistance level takes off 20%, as in vanilla; {@code amplifier} is -1 without the effect. */
	public static double afterResistance(double raw, int amplifier) {
		if (amplifier < 0) {
			return raw;
		}
		return raw * Math.max(0, 1 - 0.2 * (amplifier + 1));
	}

	/** Fall, fire, drowning and the like: the vanilla amount as a share of a 20-point bar, applied to max HP. */
	public static double environmental(double vanillaAmount, double maxHp) {
		return vanillaAmount / VANILLA_BAR * maxHp;
	}

	public static double toVanilla(double hp, double maxHp, double vanillaMax) {
		return maxHp <= 0 ? 0 : hp / maxHp * vanillaMax;
	}

	public static double toHp(double vanilla, double vanillaMax, double maxHp) {
		return vanillaMax <= 0 ? 0 : vanilla / vanillaMax * maxHp;
	}

	/** {@code roll} in [0, 1). */
	public static boolean crit(double critChance, double roll) {
		return roll * 100 < critChance;
	}

	/** Every 100 ferocity is one extra strike; the remainder is the chance of one more. {@code roll} in [0, 1). */
	public static int ferocityStrikes(double ferocity, double roll) {
		if (ferocity <= 0) {
			return 0;
		}
		int sure = (int) (ferocity / 100);
		double rest = ferocity / 100 - sure;
		return sure + (roll < rest ? 1 : 0);
	}

	/** Damage dealt per contributor as fractions that add up to 1; empty if nobody dealt any. */
	public static <K> Map<K, Double> shares(Map<K, Double> dealt) {
		double total = 0;
		for (double value : dealt.values()) {
			total += Math.max(0, value);
		}
		Map<K, Double> out = new HashMap<>();
		if (total <= 0) {
			return out;
		}
		for (Map.Entry<K, Double> e : dealt.entrySet()) {
			if (e.getValue() > 0) {
				out.put(e.getKey(), e.getValue() / total);
			}
		}
		return out;
	}
}
