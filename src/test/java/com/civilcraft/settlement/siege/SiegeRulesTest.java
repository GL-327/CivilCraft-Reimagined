package com.civilcraft.settlement.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.settlement.siege.SiegeRules.Finale;
import com.civilcraft.settlement.siege.SiegeRules.Roll;
import org.junit.jupiter.api.Test;

class SiegeRulesTest {
	@Test
	void tier_table_matches_the_catalog() {
		assertNull(SiegeRules.table(1));
		SiegeRules.Table hamlet = SiegeRules.table(2);
		assertEquals(3, hamlet.waves());
		assertEquals(10, hamlet.perWave());
		assertEquals(Finale.NONE, hamlet.finale());
		assertEquals(40_000, hamlet.bank());
		assertEquals(100, hamlet.essence());
		SiegeRules.Table town = SiegeRules.table(4);
		assertEquals(5, town.waves());
		assertEquals(18, town.perWave());
		assertEquals(Finale.CAPTAIN, town.finale());
		assertEquals(5, town.finaleTier());
		assertEquals(10, town.goods());
		SiegeRules.Table city = SiegeRules.table(6);
		assertEquals(7, city.waves());
		assertEquals(26, city.perWave());
		assertEquals(Finale.WARLORD_AND_RAM, city.finale());
		assertEquals(360_000, city.bank());
		assertEquals(400, city.essence());
		assertEquals(20, city.goods());
		assertEquals(Finale.WARLORD, SiegeRules.table(5).finale());
		assertEquals(Finale.CAPTAIN, SiegeRules.table(3).finale());
		assertEquals(4, SiegeRules.table(3).finaleTier());
	}

	@Test
	void nightly_roll_is_one_in_fourteen_and_needs_two_members_online() {
		assertEquals(Roll.START, SiegeRules.nightly(0.01, 14, false, 2));
		assertEquals(Roll.NONE, SiegeRules.nightly(0.5, 14, false, 5));
		assertEquals(Roll.POSTPONE, SiegeRules.nightly(0.01, 14, false, 1));
		assertEquals(Roll.NONE, SiegeRules.nightly(0.99, 14, false, 0));
	}

	@Test
	void a_postponed_or_forced_siege_does_not_roll_again() {
		assertEquals(Roll.START, SiegeRules.nightly(0.99, 14, true, 2));
		assertEquals(Roll.POSTPONE, SiegeRules.nightly(0.99, 14, true, 1));
	}

	@Test
	void fail_counter_trips_at_ten() {
		assertFalse(SiegeRules.lost(9));
		assertTrue(SiegeRules.lost(10));
		assertTrue(SiegeRules.reached(2, 1, 1));
		assertFalse(SiegeRules.reached(3, 1, 0));
	}

	@Test
	void next_wave_comes_when_most_are_dead_or_after_two_minutes() {
		assertFalse(SiegeRules.nextWaveReady(8, 10, 30));
		assertTrue(SiegeRules.nextWaveReady(2, 10, 30));
		assertTrue(SiegeRules.nextWaveReady(9, 10, 120));
	}

	@Test
	void later_waves_favour_the_higher_tier() {
		SiegeRules.Table table = SiegeRules.table(3);
		assertEquals(table.lowTier(), SiegeRules.mobTier(table, 1, 0.9));
		assertEquals(table.highTier(), SiegeRules.mobTier(table, 4, 0.5));
		assertEquals(table.lowTier(), SiegeRules.mobTier(table, 1, 0.5));
	}

	@Test
	void spawn_points_sit_on_the_edge_a_third_of_a_turn_apart() {
		double[] first = SiegeRules.edgePoint(100, 200, 48, 0, 0, 2);
		assertEquals(146, first[0], 1e-9);
		assertEquals(200, first[1], 1e-9);
		double[] second = SiegeRules.edgePoint(100, 200, 48, 0, 1, 2);
		assertEquals(100 + 46 * Math.cos(2 * Math.PI / 3), second[0], 1e-9);
		assertEquals(46, Math.hypot(second[0] - 100, second[1] - 200), 1e-9);
	}

	@Test
	void rewards_scale_with_the_crisis_multiplier_and_failure_costs_five_percent() {
		SiegeRules.Table table = SiegeRules.table(3);
		assertEquals(90_000, SiegeRules.bankReward(table, 1));
		assertEquals(180_000, SiegeRules.bankReward(table, 2));
		assertEquals(300, SiegeRules.essenceReward(table, 2));
		assertEquals(5_000, SiegeRules.failureLoss(100_000));
		assertEquals(0, SiegeRules.failureLoss(-1));
	}
}
