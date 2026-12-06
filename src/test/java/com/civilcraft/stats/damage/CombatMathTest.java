package com.civilcraft.stats.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CombatMathTest {
	private static final double EPS = 1e-9;

	@Test
	void meleeFollowsTheDesignFormula() {
		// (5 + 30) * (1 + 20/100) = 42, crit with 50% crit damage = 63
		assertEquals(42, CombatMath.melee(30, 20, false, 50), EPS);
		assertEquals(63, CombatMath.melee(30, 20, true, 50), EPS);
		assertEquals(5, CombatMath.melee(0, 0, false, 50), EPS);
	}

	@Test
	void g1PlayerAverageHitIsAboutTwoHundred() {
		// G1: DAMAGE 75, STRENGTH 70, 35% crit for 70% crit damage.
		double normal = CombatMath.melee(75, 70, false, 70);
		double crit = CombatMath.melee(75, 70, true, 70);
		double average = normal * 0.65 + crit * 0.35;
		assertTrue(average > 160 && average < 240, "average " + average);
	}

	@Test
	void cooldownUsesVanillasCurve() {
		assertEquals(1, CombatMath.cooldownScale(1), EPS);
		assertEquals(0.2, CombatMath.cooldownScale(0), EPS);
		assertEquals(0.2 + 0.25 * 0.8, CombatMath.cooldownScale(0.5), EPS);
		assertEquals(1, CombatMath.cooldownScale(3), EPS);
	}

	@Test
	void vanillaWeaponsCountAsDamage() {
		assertEquals(0, CombatMath.vanillaWeaponDamage(1), EPS);
		// Diamond sword: 7 attack damage, so DAMAGE 30 and a base hit of 35.
		assertEquals(30, CombatMath.vanillaWeaponDamage(7), EPS);
		assertEquals(0, CombatMath.vanillaWeaponDamage(0.5), EPS);
	}

	@Test
	void armorCountsAsDefense() {
		// Full diamond: 20 armor, 8 toughness.
		assertEquals(120, CombatMath.armorDefense(20, 8), EPS);
	}

	@Test
	void critRollsAgainstTheChance() {
		assertTrue(CombatMath.crit(30, 0.29));
		assertFalse(CombatMath.crit(30, 0.30));
		assertFalse(CombatMath.crit(0, 0));
		assertTrue(CombatMath.crit(100, 0.999));
	}

	@Test
	void defenseReducesDamage() {
		assertEquals(100, CombatMath.afterDefense(100, 0), EPS);
		assertEquals(50, CombatMath.afterDefense(100, 100), EPS);
		assertEquals(25, CombatMath.afterDefense(100, 300), EPS);
		assertEquals(100, CombatMath.afterDefense(100, -50), EPS);
	}

	@Test
	void resistanceTakesTwentyPercentALevel() {
		assertEquals(100, CombatMath.afterResistance(100, -1), EPS);
		assertEquals(80, CombatMath.afterResistance(100, 0), EPS);
		assertEquals(60, CombatMath.afterResistance(100, 1), EPS);
		assertEquals(0, CombatMath.afterResistance(100, 4), EPS);
		assertEquals(0, CombatMath.afterResistance(100, 9), EPS);
	}

	@Test
	void environmentalDamageIsAShareOfMaxHp() {
		// A 3-point fall takes 15% of the bar, whatever the bar is.
		assertEquals(15, CombatMath.environmental(3, 100), EPS);
		assertEquals(300, CombatMath.environmental(3, 2000), EPS);
		assertEquals(3, CombatMath.toVanilla(CombatMath.environmental(3, 2000), 2000, 20), EPS);
	}

	@Test
	void hpConvertsBothWays() {
		assertEquals(2, CombatMath.toVanilla(10, 100, 20), EPS);
		assertEquals(10, CombatMath.toHp(2, 20, 100), EPS);
		// A boss with 8,000 HP on a 1,024-point vanilla bar.
		double vanilla = CombatMath.toVanilla(250, 8000, 1024);
		assertEquals(250, CombatMath.toHp(vanilla, 1024, 8000), 1e-6);
		assertEquals(0, CombatMath.toVanilla(10, 0, 20), EPS);
		assertEquals(0, CombatMath.toHp(10, 0, 20), EPS);
	}

	@Test
	void ferocityGivesWholeStrikesPlusAChance() {
		assertEquals(0, CombatMath.ferocityStrikes(0, 0));
		assertEquals(0, CombatMath.ferocityStrikes(40, 0.5));
		assertEquals(1, CombatMath.ferocityStrikes(40, 0.39));
		assertEquals(1, CombatMath.ferocityStrikes(100, 0.99));
		assertEquals(2, CombatMath.ferocityStrikes(150, 0.2));
		assertEquals(1, CombatMath.ferocityStrikes(150, 0.6));
		assertEquals(3, CombatMath.ferocityStrikes(300, 0.0));
	}

	@Test
	void rangedScalesWithDraw() {
		assertEquals(1, CombatMath.drawScale(3, 3), EPS);
		assertEquals(0.5, CombatMath.drawScale(1.5, 3), EPS);
		assertEquals(1, CombatMath.drawScale(3.15, 3), EPS);
		// A fully drawn vanilla bow (6 points) without gear hits like a diamond sword would.
		assertEquals(30, CombatMath.rangedBase(0, 1, 6), EPS);
		assertEquals(2.5 + 10, CombatMath.rangedBase(0, 0.5, 3), EPS);
	}

	@Test
	void abilityScalesWithIntelligence() {
		// 500 intelligence at scaling 0.5 and 20% ability damage: (1 + 2.5) * 1.2
		assertEquals(4.2, CombatMath.abilityFactor(500, 0.5, 20), EPS);
		assertEquals(1, CombatMath.abilityFactor(0, 1, 0), EPS);
	}

	@Test
	void sharesAddUpToOne() {
		Map<String, Double> shares = CombatMath.shares(Map.of("a", 300.0, "b", 100.0, "c", 0.0));
		assertEquals(0.75, shares.get("a"), EPS);
		assertEquals(0.25, shares.get("b"), EPS);
		assertFalse(shares.containsKey("c"));
		assertTrue(CombatMath.shares(Map.<String, Double>of()).isEmpty());
	}
}
