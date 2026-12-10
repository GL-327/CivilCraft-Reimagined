package com.civilcraft.items.ability.slayer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.ability.BowShots;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GearMathTest {
	@Test
	void slowPercentMapsToTheNearestSlownessLevel() {
		assertEquals(0, Gear.slowAmplifier(15));
		assertEquals(1, Gear.slowAmplifier(30));
		assertEquals(2, Gear.slowAmplifier(40));
		assertEquals(6, Gear.slowAmplifier(100));
	}

	@Test
	void coneIsMeasuredFromTheFacingDirection() {
		// A 90 degree front cone is 45 degrees either side.
		assertTrue(Gear.inCone(0, 2, 0, 1, 45));
		assertTrue(Gear.inCone(1, 1.01, 0, 1, 45));
		assertFalse(Gear.inCone(1.2, 1, 0, 1, 45));
		assertFalse(Gear.inCone(0, -2, 0, 1, 45));
		// A 270 degree sweep leaves only the cone straight behind.
		assertTrue(Gear.inCone(2, -0.5, 0, 1, 135));
		assertFalse(Gear.inCone(0, -2, 0, 1, 135));
		// Behind the target, as Rift Mark reads it: the attacker is more than 120 degrees from where it faces.
		assertFalse(Gear.inCone(0, -3, 0, 1, 120));
		assertTrue(Gear.inCone(0, 3, 0, 1, 120));
	}

	@Test
	void everyNthHitFiresAndAnotherTargetRestartsTheCount() {
		Gear.Streak streak = new Gear.Streak();
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		assertFalse(streak.advance(a, 4));
		assertFalse(streak.advance(a, 4));
		assertFalse(streak.advance(a, 4));
		assertTrue(streak.advance(a, 4));
		assertFalse(streak.advance(a, 4));
		assertFalse(streak.advance(a, 4));
		assertFalse(streak.advance(b, 4));
		assertFalse(streak.advance(b, 4));
		assertFalse(streak.advance(b, 4));
		assertTrue(streak.advance(b, 4));

		Gear.Streak any = new Gear.Streak();
		for (int i = 1; i < 5; i++) {
			assertFalse(any.advance(null, 5));
		}
		assertTrue(any.advance(null, 5));
	}

	@Test
	void dueLooksAtTheNextHitWithoutCountingIt() {
		Gear.Streak streak = new Gear.Streak();
		assertFalse(streak.due(null, 3));
		assertFalse(streak.due(null, 3));
		streak.advance(null, 3);
		streak.advance(null, 3);
		assertTrue(streak.due(null, 3));
		assertTrue(streak.due(null, 3));
		assertTrue(streak.advance(null, 3));
		assertFalse(streak.due(null, 3));
	}

	@Test
	void arrowFansAreEvenAndCentred() {
		assertArrayEquals(new double[] {-5, 5}, BowShots.fan(2, 10));
		assertArrayEquals(new double[] {-10, -5, 0, 5, 10}, BowShots.fan(5, 20));
		assertArrayEquals(new double[] {0}, BowShots.fan(1, 20));
	}

	@Test
	void resonanceStoresAFifthAndCapsAtAQuarterOfMaxHp() {
		assertEquals(40, WardenGear.store(0, 200, 1_000));
		assertEquals(250, WardenGear.store(240, 500, 1_000));
		assertEquals(0.3 * 4 * 100 * 3, WardenGear.healing(1_200, 10_000));
		assertEquals(150, WardenGear.healing(10_000, 1_000));
	}

	@Test
	void goldStacksGiveFerocityAndTributeCapsAtTenPercent() {
		assertEquals(9, PiglinGear.ferocity(3));
		assertEquals(15, PiglinGear.ferocity(9));
		assertEquals(4, PiglinGear.tribute(0, 2));
		assertEquals(10, PiglinGear.tribute(8, 4));
	}

	@Test
	void onlyASuddenManaDropCountsAsACast() {
		assertTrue(Casts.isCast(100, 70));
		assertFalse(Casts.isCast(100, 98));
		assertFalse(Casts.isCast(70, 100));
	}
}
