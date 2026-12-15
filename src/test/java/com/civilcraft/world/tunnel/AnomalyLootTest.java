package com.civilcraft.world.tunnel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.Curios;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AnomalyLootTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@Test
	void fightsGrowWithDepth() {
		assertEquals(2, AnomalyLoot.waves(1));
		assertEquals(3, AnomalyLoot.waves(40));
		assertEquals(4, AnomalyLoot.waves(100));
		assertEquals(3, AnomalyLoot.perWave(1, 1));
		assertEquals(7, AnomalyLoot.perWave(100, 1));
		assertEquals(10, AnomalyLoot.perWave(100, 12), "extra people add at most three");
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			assertTrue(AnomalyLoot.waves(copy) >= AnomalyLoot.waves(copy - 1));
			assertTrue(AnomalyLoot.perWave(copy, 1) >= AnomalyLoot.perWave(copy - 1, 1));
		}
	}

	@Test
	void payAndRareChanceRiseWithDepth() {
		assertEquals(290, AnomalyLoot.coins(1));
		assertEquals(6_250, AnomalyLoot.coins(100));
		assertEquals(3, AnomalyLoot.curioReach(1));
		assertEquals(Curios.IDS.size(), AnomalyLoot.curioReach(Depth.LAST_OPEN));
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			assertTrue(AnomalyLoot.coins(copy) > AnomalyLoot.coins(copy - 1));
			assertTrue(AnomalyLoot.rareChance(copy) > AnomalyLoot.rareChance(copy - 1));
			assertTrue(AnomalyLoot.curioReach(copy) >= AnomalyLoot.curioReach(copy - 1));
		}
		assertTrue(AnomalyLoot.rareChance(1) > 0.03 && AnomalyLoot.rareChance(100) <= 0.16 + 1e-9);
	}

	@Test
	void onlyTheTrophiesOfTheDepthAndNeverTheKeepersLattice() {
		assertTrue(AnomalyLoot.bands(10).isEmpty());
		for (int copy = 1; copy <= Depth.LAST_OPEN; copy++) {
			for (CopyDrops.Band band : AnomalyLoot.bands(copy)) {
				assertTrue(band.covers(copy), band.item() + " in copy " + copy);
				assertFalse(band == CopyDrops.ECHO_LATTICE);
			}
		}
		assertTrue(AnomalyLoot.bands(100).contains(CopyDrops.BLOCKJAW));
	}

	@Test
	void everyCacheHoldsRealThingsOfItsDepth() {
		Set<String> custom = new HashSet<>(Curios.IDS);
		custom.add("feral_essence");
		CopyDrops.ALL.forEach(band -> custom.add(band.item()));
		Random random = new Random(7);
		for (int copy = 1; copy <= Depth.LAST_OPEN; copy++) {
			for (int roll = 0; roll < 40; roll++) {
				List<AnomalyLoot.Find> finds = AnomalyLoot.cache(copy, random);
				assertEquals("feral_essence", finds.get(0).item());
				boolean trophy = false;
				for (AnomalyLoot.Find find : finds) {
					assertTrue(find.count() >= 1 && find.count() <= 64, find.item());
					assertFalse(find.item().equals(CopyDrops.ECHO_LATTICE.item()));
					if (find.item().startsWith("minecraft:")) {
						assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(find.item())), find.item());
					} else {
						assertTrue(custom.contains(find.item()), find.item());
					}
					CopyDrops.Band band = CopyDrops.of(find.item());
					if (band != null) {
						assertTrue(band.covers(copy), find.item() + " in copy " + copy);
						trophy = true;
					}
					if (Curios.IDS.contains(find.item())) {
						assertTrue(Curios.IDS.indexOf(find.item()) < AnomalyLoot.curioReach(copy));
						assertTrue(find.rare());
					}
				}
				assertEquals(!AnomalyLoot.bands(copy).isEmpty(), trophy, "copy " + copy);
			}
		}
	}

	@Test
	void curiosTurnUpAboutAsOftenAsPromised() {
		Random random = new Random(11);
		int rolls = 20_000, curios = 0;
		for (int i = 0; i < rolls; i++) {
			curios += (int) AnomalyLoot.cache(100, random).stream().filter(find -> Curios.IDS.contains(find.item())).count();
		}
		assertEquals(AnomalyLoot.rareChance(100), curios / (double) rolls, 0.015);
	}

	@Test
	void giftsAreRealFlowersAndOre() {
		for (AnomalyLoot.Entry entry : AnomalyLoot.GIFTS) {
			assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(entry.item())), entry.item());
			assertTrue(entry.min() >= 1 && entry.max() >= entry.min() && entry.max() <= 64, entry.item());
		}
		for (List<AnomalyLoot.Entry> tier : AnomalyLoot.MATTER) {
			for (AnomalyLoot.Entry entry : tier) {
				assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(entry.item())), entry.item());
			}
		}
		Random random = new Random(3);
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < 2_000; i++) {
			AnomalyLoot.Find gift = AnomalyLoot.gift(random);
			assertTrue(gift.count() >= 1);
			seen.add(gift.item());
		}
		assertEquals(AnomalyLoot.GIFTS.size(), seen.size(), "every gift can fall");
	}

	@Test
	void theArrowPointsTheRightWay() {
		// Facing south (+z): south is ahead, west is to the right, east to the left, north behind.
		assertEquals("↑", AnomalyLoot.arrow(0, 10, 0));
		assertEquals("→", AnomalyLoot.arrow(-10, 0, 0));
		assertEquals("←", AnomalyLoot.arrow(10, 0, 0));
		assertEquals("↓", AnomalyLoot.arrow(0, -10, 0));
		assertEquals("↗", AnomalyLoot.arrow(-10, 10, 0));
		// Facing north: north is ahead and east is to the right.
		assertEquals("↑", AnomalyLoot.arrow(0, -10, 180));
		assertEquals("→", AnomalyLoot.arrow(10, 0, -180));
		assertEquals("↑", AnomalyLoot.arrow(0, 10, 720));
	}

	@Test
	void aGiftSlowsAndLandsOnTheGround() {
		double last = Double.MAX_VALUE;
		for (int age = 0; age <= Gift.FALL_TICKS; age += 10) {
			double height = Gift.height(age);
			assertTrue(height < last);
			last = height;
		}
		assertEquals(0.4, Gift.height(Gift.FALL_TICKS), 1e-9);
		assertTrue(Gift.height(0) > 20);
	}
}
