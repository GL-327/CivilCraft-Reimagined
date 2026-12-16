package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class DangerTest {
	@Test
	void fidelityFallsWithDistance() {
		assertEquals(100, Danger.fidelity(0));
		assertEquals(96, Danger.fidelity(400));
		assertEquals(88, Danger.fidelity(1_500));
		assertEquals(74, Danger.fidelity(3_000));
		assertEquals(52, Danger.fidelity(6_000));
		assertEquals(43, Danger.fidelity(12_000));
		assertEquals(35, Danger.fidelity(20_000));
		assertEquals(30, Danger.fidelity(25_000));
		assertEquals(8, Danger.fidelity(90_000));
		assertEquals(98, Danger.fidelity(200));
		assertEquals(81, Danger.fidelity(2_250));
		assertEquals(48, Danger.fidelity(9_000));
	}

	@Test
	void ringsStartWhereTheDesignSays() {
		assertEquals(0, Danger.ring(0).index());
		assertEquals(0, Danger.ring(399.9).index());
		assertEquals(1, Danger.ring(400).index());
		assertEquals(1, Danger.ring(1_499).index());
		assertEquals(2, Danger.ring(1_500).index());
		assertEquals(3, Danger.ring(3_000).index());
		assertEquals(4, Danger.ring(6_000).index());
		assertEquals(4, Danger.ring(50_000).index());
	}

	@Test
	void levelsStayInsideTheRing() {
		RandomSource random = RandomSource.create(1);
		for (int i = 0; i < 2_000; i++) {
			double distance = random.nextDouble() * 12_000;
			Danger.Ring ring = Danger.ring(distance);
			int level = Danger.level(distance, random);
			assertTrue(level >= ring.minLevel() && level <= ring.maxLevel(), distance + " gave level " + level);
		}
		assertEquals(1, Danger.level(100, random));
	}

	@Test
	void levelsRiseAcrossARing() {
		RandomSource random = RandomSource.create(2);
		double nearEdge = 0, farEdge = 0;
		for (int i = 0; i < 500; i++) {
			nearEdge += Danger.level(1_550, random);
			farEdge += Danger.level(2_950, random);
		}
		assertTrue(farEdge > nearEdge + 500 * 8);
	}

	@Test
	void tiersRespectChanceAndCeiling() {
		RandomSource random = RandomSource.create(3);
		int tiered = 0;
		int highest = 0;
		int rolls = 50_000;
		for (int i = 0; i < rolls; i++) {
			int tier = Danger.tier(2_000, MobTiers.MAX, random);
			highest = Math.max(highest, tier);
			if (tier > 0) {
				tiered++;
			}
		}
		assertEquals(4, highest);
		double rate = (double) tiered / rolls;
		assertTrue(Math.abs(rate - 0.08) < 0.01, "rate " + rate);
	}

	@Test
	void safeZoneNeverTiersAndSpawnersCapAtOne() {
		RandomSource random = RandomSource.create(4);
		for (int i = 0; i < 10_000; i++) {
			assertEquals(0, Danger.tier(50, MobTiers.MAX, random));
			assertTrue(Danger.tier(9_000, 1, random) <= 1);
		}
	}

	@Test
	void frontierReachesEternal() {
		RandomSource random = RandomSource.create(5);
		int highest = 0;
		for (int i = 0; i < 200_000; i++) {
			highest = Math.max(highest, Danger.tier(8_000, MobTiers.MAX, random));
		}
		assertEquals(MobTiers.MAX, highest);
	}
}
