package com.civilcraft.automation.drill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RigTest {
	private static final DrillMark MK1 = DrillMark.of("hpebm_mk1");

	@Test
	void nodesAddUpWithTheirLimitsAndSilkOverrulesFortuneAndSmelting() {
		Nodes.Effect fx = Nodes.effect(List.of("drill_node_overclock", "drill_node_overclock", "drill_node_fortune_1", "drill_node_fortune_3"));
		assertEquals(2, fx.overclock());
		assertEquals(3, fx.fortuneLevel(), "the best Fortune node wins");
		assertEquals(2.5, fx.rateFactor(), 1e-9);
		Nodes.Effect silk = Nodes.effect(List.of("drill_node_silk", "drill_node_fortune_2", "drill_node_smelting"));
		assertEquals(0, silk.fortuneLevel());
		assertFalse(silk.smelts());
		assertEquals(2, Nodes.effect(List.of("drill_node_breadth", "drill_node_breadth", "drill_node_breadth")).breadth(), "only two Breadth count");
		assertEquals(Nodes.Effect.NONE, Nodes.effect(List.of("minecraft:stick")));
	}

	@Test
	void fortuneNeverTakesAwayAndAtMostMultipliesByLevelPlusOne() {
		assertEquals(1, Nodes.fortuneMultiplier(0, 0.99));
		for (double roll = 0; roll < 1; roll += 0.01) {
			int times = Nodes.fortuneMultiplier(3, roll);
			assertTrue(times >= 1 && times <= 4, roll + " gave " + times);
		}
	}

	@Test
	void scrapRigsNeedNoBeamAndTheLaserDrillIsTheFastest() {
		assertNotNull(Rig.SCRAP_DRILL.mark(null));
		assertEquals(null, Rig.TUNNEL.mark(null));
		assertEquals(MK1, Rig.TUNNEL.mark("hpebm_mk1"));
		for (Rig rig : Rig.values()) {
			assertTrue(Rig.TUNNEL.rateFactor >= rig.rateFactor, rig.name());
			assertEquals(rig, Rig.byItem(rig.item));
		}
		assertTrue(Rig.SCRAP_DRILL.builtIn.rate() < MK1.rate(), "scrap is slower than any HPEBM");
	}

	@Test
	void aPitIsASquareInFrontGoingDownAndNeverTheRigItself() {
		Bore bore = Rig.PIT.bore(MK1, Nodes.Effect.NONE);
		assertEquals(5, bore.width());
		Set<String> seen = new HashSet<>();
		for (int i = 0; i < bore.slice() * 3; i++) {
			int[] p = Rig.PIT.place(0, 1, 0, 64, 0, bore, bore.cell(i));
			assertTrue(seen.add(p[0] + "," + p[1] + "," + p[2]), "cell " + i + " repeats");
			assertTrue(p[2] >= 1 && p[2] <= 5 && Math.abs(p[0]) <= 2 && p[1] <= 64 && p[1] >= 62, i + " at " + p[0] + "," + p[1] + "," + p[2]);
		}
	}

	@Test
	void aSiphonReadsACubeRoundItself() {
		Bore bore = Rig.SEAM.bore(MK1, Nodes.Effect.NONE);
		int r = bore.reach() / 2;
		assertEquals(Rig.radius(MK1, Nodes.Effect.NONE), r);
		int[] first = Rig.SEAM.place(1, 0, 100, 40, 100, bore, bore.cell(0));
		int[] last = Rig.SEAM.place(1, 0, 100, 40, 100, bore, bore.cell(bore.total() - 1));
		assertEquals(40 - r, first[1]);
		assertEquals(40 + r, last[1]);
		assertEquals(100 - r, first[0]);
		assertEquals(100 + r, last[0]);
	}
}
