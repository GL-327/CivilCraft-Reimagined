package com.civilcraft.bestiary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.civilcraft.items.TestItems;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BestiaryTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@Test
	void tiersFollowTheKillThresholds() {
		assertEquals(0, Bestiary.tierOf(9));
		assertEquals(1, Bestiary.tierOf(10));
		assertEquals(3, Bestiary.tierOf(150));
		assertEquals(6, Bestiary.tierOf(2_999));
		assertEquals(7, Bestiary.tierOf(5_000));
		assertEquals(7, Bestiary.tierOf(99_999));
	}

	@Test
	void coinsAreFiveHundredTimesTheTierSquared() {
		long[] expected = {500, 2_000, 4_500, 8_000, 12_500, 18_000, 24_500};
		for (int tier = 1; tier <= 7; tier++) {
			assertEquals(expected[tier - 1], Bestiary.coins(tier));
		}
	}

	@Test
	void statRewardsLandOnTheCatalogTiers() {
		assertEquals(0, Bestiary.healthAt(1));
		assertEquals(1, Bestiary.healthAt(2));
		assertEquals(1, Bestiary.healthAt(3));
		assertEquals(2, Bestiary.healthAt(4));
		assertEquals(3, Bestiary.healthAt(6));
		assertEquals(3, Bestiary.healthAt(7));
		assertEquals(0, Bestiary.strengthAt(6));
		assertEquals(1, Bestiary.strengthAt(7));
		assertEquals(5, Bestiary.magicFind(5));
	}

	@Test
	void allFourteenFamiliesAtTheTopGiveFortyTwoHealthAndFourteenStrength() {
		int families = BestiaryFamily.values().length;
		assertEquals(14, families);
		assertEquals(42, families * Bestiary.healthAt(7));
		assertEquals(14, families * Bestiary.strengthAt(7));
	}

	@Test
	void vanillaMobsFallIntoTheirFamilies() {
		assertEquals(BestiaryFamily.UNDEAD, BestiaryFamily.of(EntityTypes.DROWNED));
		assertEquals(BestiaryFamily.UNDEAD, BestiaryFamily.of(EntityTypes.ZOMBIE_VILLAGER));
		assertEquals(BestiaryFamily.SKELETAL, BestiaryFamily.of(EntityTypes.BOGGED));
		assertEquals(BestiaryFamily.BLAZEBORN, BestiaryFamily.of(EntityTypes.WITHER_SKELETON));
		assertEquals(BestiaryFamily.PIGLIN, BestiaryFamily.of(EntityTypes.HOGLIN));
		assertEquals(BestiaryFamily.OOZE, BestiaryFamily.of(EntityTypes.MAGMA_CUBE));
		assertEquals(BestiaryFamily.ILLAGER, BestiaryFamily.of(EntityTypes.WITCH));
		assertEquals(BestiaryFamily.DEEP, BestiaryFamily.of(EntityTypes.WARDEN));
		assertEquals(BestiaryFamily.DRIFTERS, BestiaryFamily.of(EntityTypes.SILVERFISH));
		assertEquals(BestiaryFamily.CREEPER, BestiaryFamily.of(EntityTypes.CREEPER));
		assertNull(BestiaryFamily.of(EntityTypes.COW));
	}
}
