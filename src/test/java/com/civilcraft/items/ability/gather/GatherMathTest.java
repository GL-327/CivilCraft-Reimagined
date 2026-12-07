package com.civilcraft.items.ability.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class GatherMathTest {
	@Test
	void floodFollowsAChainAndStopsAtTheLimit() {
		Set<BlockPos> line = Set.of(new BlockPos(1, 0, 0), new BlockPos(2, 0, 0), new BlockPos(3, 0, 0), new BlockPos(4, 0, 0));
		List<BlockPos> all = Flood.connected(BlockPos.ZERO, 10, line::contains);
		assertEquals(4, all.size());
		assertEquals(new BlockPos(1, 0, 0), all.get(0));
		assertEquals(2, Flood.connected(BlockPos.ZERO, 2, line::contains).size());
	}

	@Test
	void floodCrossesCornersButNotGaps() {
		Set<BlockPos> diagonal = Set.of(new BlockPos(1, 1, 1), new BlockPos(2, 2, 2), new BlockPos(4, 4, 4));
		List<BlockPos> found = Flood.connected(BlockPos.ZERO, 10, diagonal::contains);
		assertEquals(2, found.size());
		assertFalse(found.contains(new BlockPos(4, 4, 4)));
	}

	@Test
	void floodNeverReturnsTheStartOrRepeats() {
		List<BlockPos> found = Flood.connected(BlockPos.ZERO, 100, pos -> Math.abs(pos.getX()) <= 1 && Math.abs(pos.getY()) <= 1 && Math.abs(pos.getZ()) <= 1);
		assertEquals(26, found.size());
		assertFalse(found.contains(BlockPos.ZERO));
		assertEquals(26, Set.copyOf(found).size());
	}

	@Test
	void deepslateOresShareTheirKind() {
		assertEquals("iron_ore", OreType.key("deepslate_iron_ore"));
		assertEquals("iron_ore", OreType.key("iron_ore"));
		assertEquals("ancient_debris", OreType.key("ancient_debris"));
	}

	@Test
	void tallyGrowsEveryTwoThousandCropsUpToTwentyFive() {
		assertEquals(0, FarmAbilities.tally(1_999));
		assertEquals(1, FarmAbilities.tally(2_000));
		assertEquals(12, FarmAbilities.tally(24_500));
		assertEquals(25, FarmAbilities.tally(50_000));
		assertEquals(25, FarmAbilities.tally(5_000_000));
	}

	@Test
	void comboGrowsInsideASecondHoldsForTwoAndThenResets() {
		assertEquals(1, FarmAbilities.nextCombo(10, 0));
		assertEquals(40, FarmAbilities.nextCombo(20, 40));
		assertEquals(7, FarmAbilities.nextCombo(30, 7));
		assertEquals(7, FarmAbilities.nextCombo(40, 7));
		assertEquals(0, FarmAbilities.nextCombo(41, 7));
	}

	@Test
	void theHeartBeatsFasterWithTheCombo() {
		assertTrue(FarmAbilities.beatPeriod(40) < FarmAbilities.beatPeriod(0));
		assertTrue(FarmAbilities.beatPeriod(1_000) >= 6);
	}

	@Test
	void nightIsFromDuskToJustBeforeDawn() {
		assertFalse(FarmAbilities.isNight(6_000));
		assertTrue(FarmAbilities.isNight(13_000));
		assertTrue(FarmAbilities.isNight(18_000));
		assertFalse(FarmAbilities.isNight(23_000));
		assertTrue(FarmAbilities.isNight(24_000 * 5 + 15_000));
	}
}
