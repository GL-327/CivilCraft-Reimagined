package com.civilcraft.world.end;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.boss.Rewards;
import com.civilcraft.world.end.DragonRules.Phase;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EndRulesTest {
	@Test
	void phasesStartAtTheirHealthMarks() {
		assertEquals(Phase.PERCH, DragonRules.phaseFor(1.0));
		assertEquals(Phase.PERCH, DragonRules.phaseFor(0.71));
		assertEquals(Phase.LOW_PASS, DragonRules.phaseFor(0.70));
		assertEquals(Phase.LOW_PASS, DragonRules.phaseFor(0.46));
		assertEquals(Phase.MENDING, DragonRules.phaseFor(0.45));
		assertEquals(Phase.MENDING, DragonRules.phaseFor(0.26));
		assertEquals(Phase.UNMAKING, DragonRules.phaseFor(0.25));
		assertEquals(Phase.UNMAKING, DragonRules.phaseFor(0.0));
	}

	@Test
	void phasesOnlyGoForwardWhenTheDragonHeals() {
		assertEquals(Phase.MENDING, DragonRules.next(Phase.MENDING, 0.9));
		assertEquals(Phase.UNMAKING, DragonRules.next(Phase.PERCH, 0.1));
		assertEquals(Phase.LOW_PASS, DragonRules.next(Phase.PERCH, 0.6));
	}

	@Test
	void aDragonAlreadyAliveIsPlacedByItsHealthAlone() {
		for (double health : new double[] {1.0, 0.8, 0.5, 0.3, 0.05}) {
			assertEquals(DragonRules.phaseFor(health), DragonRules.next(Phase.PERCH, health));
		}
	}

	@Test
	void healthGrowsWithTheCrowdAndNeverDrops() {
		assertEquals(DragonRules.BASE_HP, DragonRules.hp(1));
		assertEquals(DragonRules.BASE_HP, DragonRules.hp(0));
		assertTrue(DragonRules.hp(5) > DragonRules.hp(4));
		assertEquals(DragonRules.BASE_HP + 4 * DragonRules.HP_PER_EXTRA, DragonRules.hp(5));
	}

	@Test
	void theCrowdQuickensItToAFloorAndTheLastPhaseAgain() {
		assertEquals(1.0, DragonRules.cadence(1, Phase.PERCH));
		assertTrue(DragonRules.cadence(5, Phase.PERCH) < DragonRules.cadence(2, Phase.PERCH));
		assertEquals(DragonRules.CADENCE_FLOOR, DragonRules.cadence(40, Phase.LOW_PASS));
		assertEquals(DragonRules.UNMAKING_PACE, DragonRules.cadence(1, Phase.UNMAKING), 1e-9);
		assertTrue(DragonRules.cadence(15, Phase.UNMAKING) < DragonRules.cadence(15, Phase.MENDING));
	}

	@Test
	void shardsAndAddsFollowThePhaseAndTheCrowd() {
		assertEquals(1, DragonRules.shards(1, Phase.PERCH));
		assertEquals(3, DragonRules.shards(6, Phase.PERCH));
		assertEquals(2, DragonRules.shards(1, Phase.UNMAKING));
		assertEquals(0, DragonRules.addsWanted(10, Phase.PERCH));
		assertEquals(2, DragonRules.addsWanted(1, Phase.LOW_PASS));
		assertEquals(DragonRules.MAX_ADDS, DragonRules.addsWanted(30, Phase.UNMAKING));
	}

	@Test
	void theIslandClosesToALimit() {
		assertEquals(DragonRules.EDGE_START, DragonRules.edge(0));
		assertTrue(DragonRules.edge(40) < DragonRules.edge(10));
		assertEquals(DragonRules.EDGE_LEAST, DragonRules.edge(10_000));
	}

	@Test
	void theTableRewardsByTierAndHoldsTheRares() {
		Rewards.Table table = DragonRules.TABLE;
		assertEquals("plug_scale", table.trophy());
		assertEquals(3, table.trophies().length);
		assertTrue(table.trophies()[0] > table.trophies()[1] && table.trophies()[1] > table.trophies()[2]);
		assertTrue(table.coins()[0] > table.coins()[1] && table.coins()[1] > table.coins()[2]);
		assertEquals(3, table.rares().size());
		Rewards.Outcome best = Rewards.roll(table, 1, 0, 0, () -> 0.0);
		assertEquals(3 + 1, best.items().get("plug_scale"));
		assertTrue(best.items().containsKey("plug_heart") && best.items().containsKey("seal_breaker") && best.items().containsKey("plug_seal"));
		Rewards.Outcome none = Rewards.roll(table, 3, 0, 0, () -> 0.999);
		assertFalse(none.items().containsKey("plug_heart"));
	}

	@Test
	void creditForCrystalsLiftsAPlayerWhoDidNoDamage() {
		UUID worker = UUID.randomUUID();
		UUID hitter = UUID.randomUUID();
		Map<UUID, Integer> tiers = Rewards.tiers(Map.of(hitter, 1.0), Map.of(worker, 3));
		assertTrue(tiers.containsKey(worker));
		assertTrue(tiers.get(worker) <= 3);
	}

	@Test
	void thinningBuildsByGroundAndIsKeptOffByGear() {
		assertTrue(Thinning.gain(End.Zone.SMALL, false, false, 0) > Thinning.gain(End.Zone.MAIN, false, false, 0));
		assertTrue(Thinning.gain(End.Zone.MAIN, true, false, 0) > Thinning.gain(End.Zone.MAIN, false, false, 0));
		assertEquals(Thinning.gain(End.Zone.BARRENS, false, false, 0) / 2, Thinning.gain(End.Zone.BARRENS, false, true, 0), 1e-9);
		assertEquals(0, Thinning.gain(End.Zone.SMALL, true, false, 1), 1e-9);
		assertEquals(0.3, Thinning.wardOf(0, 0, 0, true), 1e-9);
		assertEquals(0.6, Thinning.wardOf(4, 0, 0, false), 1e-9);
		assertFalse(End.Zone.MAIN.outer());
		assertTrue(End.Zone.SMALL.outer());
	}

	@Test
	void endMobsAreStrongerThanTheSameMobAbove() {
		for (int rolled : new int[] {1, 10, 40, 80}) {
			assertTrue(EndMobs.endLevel(rolled) > rolled || EndMobs.endLevel(rolled) == com.civilcraft.mobs.SpawnLevel.MAX_LEVEL);
		}
	}
}
