package com.civilcraft.world.copies;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ArmourCostTest {
	/** What each piece asked for before armour stopped being found in the copies. */
	private static final int[] BEFORE = {9, 16, 11, 8};

	@BeforeAll
	static void load() {
		TestItems.bootstrap();
	}

	private static int total(int piece, double depth) {
		int[] cost = Kit.armourCost(piece, depth);
		return cost[0] + cost[1] + cost[2];
	}

	@Test
	void shallowPiecesCostAboutHalf() {
		for (int piece = 0; piece < 4; piece++) {
			assertTrue(total(piece, 0) * 10 <= BEFORE[piece] * 6, "piece " + piece + " costs " + total(piece, 0));
		}
	}

	@Test
	void deeperCopiesCostMore() {
		for (int piece = 0; piece < 4; piece++) {
			assertTrue(total(piece, 1) > total(piece, 0), "piece " + piece);
			for (double depth = 0; depth < 1; depth += 0.1) {
				int[] here = Kit.armourCost(piece, depth), deeper = Kit.armourCost(piece, depth + 0.1);
				for (int ore = 0; ore < 3; ore++) {
					assertTrue(deeper[ore] >= here[ore], "piece " + piece + " ore " + ore + " at " + depth);
				}
			}
		}
	}
}
