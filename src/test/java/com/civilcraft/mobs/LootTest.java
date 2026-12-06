package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class LootTest {
	private static final double EPS = 1e-9;

	@Test
	void magicFindOnlyScalesRareDrops() {
		Loot.Drop common = Loot.drop("minecraft:bone", 1, 2, 0.5);
		Loot.Drop rare = Loot.rare("minecraft:diamond", 0.02);
		assertEquals(0.5, Loot.chance(common, 200, 1), EPS);
		assertEquals(0.02, Loot.chance(rare, 0, 1), EPS);
		assertEquals(0.03, Loot.chance(rare, 50, 1), EPS);
		assertEquals(0.06, Loot.chance(rare, 200, 1), EPS);
		assertEquals(1, Loot.chance(Loot.rare("x", 0.5), 500, 1), EPS);
	}

	@Test
	void scaledDropsFollowMagicFindButAreNotAnnounced() {
		Loot.Drop scaled = Loot.scaled("rot_tusk", 1, 3, 0.35);
		assertEquals(0.525, Loot.chance(scaled, 50, 1), EPS);
		assertEquals(false, scaled.announced());
		assertEquals(true, Loot.rare("x", 0.02).announced());
		assertEquals(false, Loot.drop("x", 1, 1, 1).announced());
	}

	@Test
	void shareFactorRewardsTheCarry() {
		assertEquals(1, Loot.shareFactor(0.25, 4), EPS);
		assertEquals(1.5, Loot.shareFactor(0.7, 4), EPS);
		assertEquals(0.5, Loot.shareFactor(0.06, 4), EPS);
		assertEquals(1, Loot.shareFactor(1, 1), EPS);
		assertEquals(0.03, Loot.chance(Loot.rare("x", 0.02), 0, Loot.shareFactor(0.375, 4)), EPS);
	}

	@Test
	void countsStayInRange() {
		Loot loot = Loot.of(Loot.drop("minecraft:bone", 2, 5, 1));
		RandomSource random = RandomSource.create(7);
		boolean sawMin = false, sawMax = false;
		for (int i = 0; i < 1_000; i++) {
			List<Loot.Rolled> rolled = loot.roll(random, 0, 1);
			assertEquals(1, rolled.size());
			int count = rolled.getFirst().count();
			assertTrue(count >= 2 && count <= 5);
			sawMin |= count == 2;
			sawMax |= count == 5;
		}
		assertTrue(sawMin && sawMax);
	}

	@Test
	void rareRollsTrackMagicFind() {
		Loot loot = Loot.of(Loot.rare("minecraft:diamond", 0.05));
		RandomSource random = RandomSource.create(8);
		int plain = 0, boosted = 0;
		int rolls = 40_000;
		for (int i = 0; i < rolls; i++) {
			plain += loot.roll(random, 0, 1).size();
			boosted += loot.roll(random, 100, 1).size();
		}
		assertEquals(0.05, (double) plain / rolls, 0.006);
		assertEquals(0.10, (double) boosted / rolls, 0.008);
	}
}
