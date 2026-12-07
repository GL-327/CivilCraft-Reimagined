package com.civilcraft.settlement.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WarRulesTest {
	private static final ZoneId ZONE = ZoneId.of("UTC");
	private static final long NOON = WarRules.at(LocalDate.of(2026, 3, 2), 12, ZONE);

	private static String declare(int attacker, int target, boolean attackerBusy, boolean targetBusy, long cooldown, long shield, long bank) {
		return WarRules.declareProblem(attacker, target, attackerBusy, targetBusy, cooldown, shield, bank, NOON);
	}

	@Test
	void cost_is_100k_per_attacker_tier() {
		assertEquals(300_000, WarRules.cost(3));
		assertEquals(600_000, WarRules.cost(6));
	}

	@Test
	void a_fair_declaration_passes() {
		assertNull(declare(3, 3, false, false, 0, 0, 300_000));
		assertNull(declare(4, 2, false, false, 0, 0, 400_000));
	}

	@Test
	void tier_rules() {
		assertNotNull(declare(2, 2, false, false, 0, 0, 1_000_000));
		assertNotNull(declare(3, 1, false, false, 0, 0, 1_000_000));
		assertNotNull(declare(5, 2, false, false, 0, 0, 1_000_000));
		assertNull(declare(5, 3, false, false, 0, 0, 1_000_000));
	}

	@Test
	void one_war_at_a_time_cooldowns_and_funds() {
		assertNotNull(declare(3, 3, true, false, 0, 0, 1_000_000));
		assertNotNull(declare(3, 3, false, true, 0, 0, 1_000_000));
		assertNotNull(declare(3, 3, false, false, NOON + 1, 0, 1_000_000));
		assertNotNull(declare(3, 3, false, false, 0, NOON + 1, 1_000_000));
		assertNotNull(declare(3, 3, false, false, 0, 0, 299_999));
	}

	@Test
	void default_windows_are_8pm_on_days_three_and_four() {
		long[] windows = WarRules.defaultWindows(NOON, ZONE);
		assertEquals(WarRules.at(LocalDate.of(2026, 3, 5), 20, ZONE), windows[0]);
		assertEquals(WarRules.at(LocalDate.of(2026, 3, 6), 20, ZONE), windows[1]);
		assertNull(WarRules.windowsProblem(windows[0], windows[1], NOON, NOON, ZONE));
	}

	@Test
	void windows_need_the_evening_the_preparation_and_four_days() {
		LocalDate day3 = LocalDate.of(2026, 3, 5);
		assertNotNull(WarRules.windowProblem(WarRules.at(day3, 17, ZONE), NOON, NOON, ZONE));
		assertNotNull(WarRules.windowProblem(WarRules.at(day3, 23, ZONE), NOON, NOON, ZONE));
		assertNull(WarRules.windowProblem(WarRules.at(day3, 22, ZONE), NOON, NOON, ZONE));
		assertNotNull(WarRules.windowProblem(WarRules.at(day3, 20, ZONE) + 60_000, NOON, NOON, ZONE));
		assertNotNull(WarRules.windowProblem(WarRules.at(LocalDate.of(2026, 3, 7), 20, ZONE), NOON, NOON, ZONE));
	}

	@Test
	void windows_wait_for_the_forty_eight_hours() {
		long evening = WarRules.at(LocalDate.of(2026, 3, 2), 20, ZONE);
		assertNotNull(WarRules.windowProblem(WarRules.at(LocalDate.of(2026, 3, 4), 19, ZONE), evening, evening, ZONE));
		assertNull(WarRules.windowProblem(WarRules.at(LocalDate.of(2026, 3, 4), 21, ZONE), evening, evening, ZONE));
	}

	@Test
	void windows_cannot_overlap_and_lock_an_hour_before_the_first() {
		long a = WarRules.at(LocalDate.of(2026, 3, 5), 20, ZONE);
		assertNotNull(WarRules.windowsProblem(a, a, NOON, NOON, ZONE));
		assertNull(WarRules.windowsProblem(a, a + WarRules.HOUR, NOON, NOON, ZONE));
		long[] windows = {a, a + 24 * WarRules.HOUR};
		assertFalse(WarRules.windowsLocked(windows, a - WarRules.HOUR - 1));
		assertTrue(WarRules.windowsLocked(windows, a - WarRules.HOUR));
	}

	@Test
	void open_window_is_found_by_time() {
		long[] windows = {1_000 * WarRules.HOUR, 1_030 * WarRules.HOUR};
		assertEquals(-1, WarRules.openWindow(windows, 999 * WarRules.HOUR));
		assertEquals(0, WarRules.openWindow(windows, 1_000 * WarRules.HOUR));
		assertEquals(-1, WarRules.openWindow(windows, 1_001 * WarRules.HOUR));
		assertEquals(1, WarRules.openWindow(windows, 1_030 * WarRules.HOUR + 5));
		assertEquals(1_031 * WarRules.HOUR, WarRules.lastEnd(windows));
	}

	@Test
	void hold_timer_pauses_while_a_defender_is_near_and_counts_across_windows() {
		int held = 0;
		for (int i = 0; i < 300; i++) {
			held = WarRules.advance(held, true, false);
		}
		assertEquals(300, held);
		held = WarRules.advance(held, true, true);
		held = WarRules.advance(held, false, false);
		assertEquals(300, held);
		assertFalse(WarRules.won(held));
		for (int i = 0; i < 300; i++) {
			held = WarRules.advance(held, true, false);
		}
		assertTrue(WarRules.won(held));
	}

	@Test
	void plunder_is_a_fifth_of_the_bank_capped_plus_half_the_goods() {
		assertEquals(200_000, WarRules.plunderCoins(1_000_000));
		assertEquals(2_000_000, WarRules.plunderCoins(50_000_000));
		assertEquals(0, WarRules.plunderCoins(-5));
		assertEquals(10, WarRules.plunderGoods(21));
	}

	@Test
	void judge_has_twelve_hours_to_mark_and_the_attacker_twelve_to_pay() {
		assertTrue(WarRules.maySayUnjust(0, 12 * WarRules.HOUR));
		assertFalse(WarRules.maySayUnjust(0, 12 * WarRules.HOUR + 1));
		assertFalse(WarRules.unjustExpired(true, false, 0, 12 * WarRules.HOUR - 1));
		assertTrue(WarRules.unjustExpired(true, false, 0, 12 * WarRules.HOUR));
		assertFalse(WarRules.unjustExpired(true, true, 0, 99 * WarRules.HOUR));
		assertFalse(WarRules.unjustExpired(false, false, 0, 99 * WarRules.HOUR));
	}

	@Test
	void sides_follow_membership_then_allies() {
		War war = new War();
		war.attacker = "a";
		war.defender = "d";
		UUID friend = UUID.randomUUID();
		UUID stranger = UUID.randomUUID();
		war.defenderAllies.add(War.settlementToken("x"));
		war.attackerAllies.add(War.playerToken(friend));
		assertEquals(Side.ATTACKER, war.side(UUID.randomUUID(), "a"));
		assertEquals(Side.DEFENDER, war.side(UUID.randomUUID(), "d"));
		assertEquals(Side.DEFENDER, war.side(stranger, "x"));
		assertEquals(Side.ATTACKER, war.side(friend, null));
		assertEquals(Side.NONE, war.side(stranger, null));
	}
}
