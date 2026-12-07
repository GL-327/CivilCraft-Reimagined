package com.civilcraft.settlement.caravan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class CaravanRulesTest {
	@Test
	void worked_example_from_the_catalog() {
		assertEquals(750, CaravanRules.perGood(1_500));
		assertEquals(43_200, CaravanRules.payout(48, 1_500, 0, 2));
	}

	@Test
	void distance_bonus_steps_every_500_blocks_and_stops_at_2000() {
		assertEquals(300, CaravanRules.perGood(499));
		assertEquals(450, CaravanRules.perGood(500));
		assertEquals(900, CaravanRules.perGood(2_000));
		assertEquals(900, CaravanRules.perGood(9_000));
	}

	@Test
	void escort_bonus_caps_at_three() {
		assertEquals(1.0, CaravanRules.escortMultiplier(0), 1e-9);
		assertEquals(1.3, CaravanRules.escortMultiplier(3), 1e-9);
		assertEquals(1.3, CaravanRules.escortMultiplier(7), 1e-9);
	}

	@Test
	void cartographer_percent_scales_the_payout() {
		assertEquals(16 * 450 * 115 / 100, CaravanRules.payout(16, 500, 15, 0));
	}

	@Test
	void llamas_carry_sixteen_goods_each_and_a_fifth_needs_tier_five() {
		assertEquals(1, CaravanRules.llamasFor(1));
		assertEquals(1, CaravanRules.llamasFor(16));
		assertEquals(2, CaravanRules.llamasFor(17));
		assertEquals(64, CaravanRules.maxGoods(4));
		assertEquals(80, CaravanRules.maxGoods(5));
	}

	@Test
	void receiving_settlement_gets_ten_percent_on_top() {
		assertEquals(4_320, CaravanRules.settlementShare(43_200));
	}

	@Test
	void ambush_chance_follows_perk_and_crisis() {
		assertEquals(0.08, CaravanRules.ambushChance(0.08, 1, 1), 1e-9);
		assertEquals(0.04, CaravanRules.ambushChance(0.08, 0.5, 1), 1e-9);
		assertEquals(0.16, CaravanRules.ambushChance(0.08, 1, 2), 1e-9);
		assertEquals(1, CaravanRules.ambushChance(0.8, 1, 5), 1e-9);
	}

	@Test
	void one_roll_per_250_blocks_walked() {
		assertEquals(0, CaravanRules.rollsBetween(10, 249));
		assertEquals(1, CaravanRules.rollsBetween(240, 251));
		assertEquals(3, CaravanRules.rollsBetween(0, 760));
	}

	@Test
	void ambush_size_stays_in_range() {
		Random random = new Random(7);
		for (int i = 0; i < 200; i++) {
			int count = CaravanRules.banditCount(random.nextDouble());
			assertTrue(count >= 4 && count <= 8);
		}
	}

	@Test
	void llama_hp_and_dropped_goods() {
		assertEquals(600, CaravanRules.llamaHp(1_000), 1e-9);
		assertEquals(12, CaravanRules.goodsOnDeath(48, 4));
		assertEquals(17, CaravanRules.goodsOnDeath(33, 2));
		assertEquals(0, CaravanRules.goodsOnDeath(10, 0));
	}

	@Test
	void morrow_budget_lapses_and_never_goes_negative() {
		assertEquals(500, CaravanRules.affordable(500, 2_000_000, 0));
		assertEquals(100, CaravanRules.affordable(500, 2_000_000, 1_999_900));
		assertEquals(0, CaravanRules.affordable(500, 2_000_000, 2_500_000));
	}
}
