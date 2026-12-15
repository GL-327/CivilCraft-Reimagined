package com.civilcraft.economy.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.DeathPenalty;
import com.civilcraft.economy.Ledger;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CreditSystemTest {
	private static final long HOUR = 60L * 60 * 1000;
	private static final long BASE_TIME = 1_800_000_000_000L;

	@TempDir
	Path dir;

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		Class.forName(Coins.class.getName());
		Class.forName(Treasury.class.getName());
		Class.forName(Ledger.class.getName());
		Class.forName(Bank.class.getName());
		Class.forName(CreditSystem.class.getName());
	}

	@BeforeEach
	void start() {
		Config.get().startingPurse = 0;
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		Coins.setEarnedListener(CreditSystem::onCoinsEarned);
	}

	@AfterEach
	void stop() {
		Coins.setEarnedListener(null);
		Ledger.stop();
		JsonStore.unloadAll();
	}

	private static void assertConserved() {
		long created = 0;
		for (Reason reason : Reason.values()) {
			created += Ledger.created(reason, 7) - Ledger.destroyed(reason, 7);
		}
		assertEquals(Ledger.supply(), created);
	}

	@Test
	void deathTaxScalesByLevelAndNormalBankHalvesTaxToExactRates() {
		assertEquals(2500, DeathPenalty.basePurseBps(1));
		assertEquals(2500, DeathPenalty.basePurseBps(25));
		assertEquals(5000, DeathPenalty.basePurseBps(26));
		assertEquals(5000, DeathPenalty.basePurseBps(50));
		assertEquals(7500, DeathPenalty.basePurseBps(51));
		assertEquals(7500, DeathPenalty.basePurseBps(99));

		assertEquals(1750, DeathPenalty.baseBankBps(1));
		assertEquals(1750, DeathPenalty.baseBankBps(25));
		assertEquals(2500, DeathPenalty.baseBankBps(26));
		assertEquals(2500, DeathPenalty.baseBankBps(50));
		assertEquals(3750, DeathPenalty.baseBankBps(51));
		assertEquals(3750, DeathPenalty.baseBankBps(99));

		assertEquals("17.5%", DeathPenalty.formatBps(1750));
		assertEquals("25%", DeathPenalty.formatBps(2500));
		assertEquals("37.5%", DeathPenalty.formatBps(3750));
		assertEquals(175, DeathPenalty.shareBps(1_000, 1750));
		assertEquals(375, DeathPenalty.shareBps(1_000, 3750));
	}

	@Test
	void lockedSavingsEnforcesSixHourLockAndScalesInterestWithCreditScore() {
		UUID player = UUID.randomUUID();
		Coins.give(player, 100_000, Reason.ADMIN, "seed");

		// Base interest at starting credit score (500) is exactly 0.10%.
		assertEquals(0.001, CreditSystem.savingsRate(500), 1e-9);
		assertTrue(CreditSystem.savingsRate(700) > CreditSystem.savingsRate(600));
		assertEquals(0.015, CreditSystem.savingsRate(850), 1e-9);

		var dep = CreditSystem.depositSavings(player, 50_000, false, BASE_TIME);
		assertTrue(dep.ok());
		assertEquals(50_000, Coins.savings(player));
		assertEquals(50_000, Coins.purse(player));

		// Cannot withdraw before 6 hours elapse.
		var tooEarly = CreditSystem.withdrawSavings(player, 10_000, false, BASE_TIME + 5 * HOUR + 59 * 60_000L);
		assertFalse(tooEarly.ok());
		assertEquals(50_000, Coins.savings(player));

		// At 6 hours: 0.10% of 50,000 = 50 coins interest paid cleanly + unlocks!
		long earned = CreditSystem.settleSavingsInterest(player, BASE_TIME + 6 * HOUR);
		assertEquals(50, earned);
		assertEquals(50_050, Coins.savings(player));
		assertTrue(CreditSystem.score(player) > CreditSystem.START_SCORE);

		var unlocked = CreditSystem.withdrawSavings(player, 50_050, false, BASE_TIME + 6 * HOUR);
		assertTrue(unlocked.ok());
		assertEquals(0, Coins.savings(player));
		assertEquals(100_050, Coins.purse(player));
		assertConserved();
	}

	@Test
	void threeLoanSlotsApplyTieredInterestWithAntiFarmAndLimits() {
		UUID player = UUID.randomUUID();
		long t = BASE_TIME;

		// Take 3 concurrent loans (25%, 50%, 75%) spaced past the 5-minute cooldown.
		var l1 = CreditSystem.takeLoan(player, 20, 5_000, t);
		assertTrue(l1.ok(), l1.message());
		int afterBorrow1 = CreditSystem.score(player);
		assertTrue(afterBorrow1 < CreditSystem.START_SCORE);

		var l2 = CreditSystem.takeLoan(player, 20, 5_000, t + 6 * 60_000L);
		assertTrue(l2.ok(), l2.message());
		var l3 = CreditSystem.takeLoan(player, 20, 5_000, t + 12 * 60_000L);
		assertTrue(l3.ok(), l3.message());

		// 4th loan is rejected.
		assertFalse(CreditSystem.takeLoan(player, 20, 5_000, t + 18 * 60_000L).ok());
		assertEquals(15_000, Coins.purse(player));

		// Verify exact 25% / 50% / 75% owed totals.
		var p = CreditSystem.profile(player);
		assertEquals(6_250, CreditSystem.findLoan(p, 1).totalOwed);
		assertEquals(7_500, CreditSystem.findLoan(p, 2).totalOwed);
		assertEquals(8_750, CreditSystem.findLoan(p, 3).totalOwed);

		// Instant repayment (< 15m) restores borrow dip only (zero net farming!).
		Coins.give(player, 30_000, Reason.ADMIN, "repay funds");
		int beforeQuick = CreditSystem.score(player);
		int dip3 = CreditSystem.findLoan(p, 3).utilizationDip;
		assertTrue(CreditSystem.repayLoan(player, 3, 8_750, false, t + 14 * 60_000L).ok());
		assertEquals(beforeQuick + dip3, CreditSystem.score(player));

		// Repaying Loan #1 after 20 minutes awards positive net Credit Score!
		int beforeHeld = CreditSystem.score(player);
		int dip1 = CreditSystem.findLoan(p, 1).utilizationDip;
		assertTrue(CreditSystem.repayLoan(player, 1, 6_250, false, t + 25 * 60_000L).ok());
		assertTrue(CreditSystem.score(player) > beforeHeld + dip1);

		// Overdue Loan #2 blocks new borrowing, docks credit and garnishes 20%.
		long overdueTime = t + 6 * 60_000L + CreditSystem.LOAN_TERM_MILLIS + 60_000L;
		assertFalse(CreditSystem.takeLoan(player, 20, 1_000, overdueTime).ok());
		int beforeOverdue = CreditSystem.score(player);
		long garnished = CreditSystem.processOverdue(player, overdueTime);
		assertTrue(garnished > 0);
		assertTrue(CreditSystem.score(player) < beforeOverdue);
		assertConserved();
	}

	@Test
	void coinEarningEventsBoostCreditUpToTheDailyCap() {
		UUID player = UUID.randomUUID();
		int start = CreditSystem.score(player);
		Coins.give(player, 25_000, Reason.SHOP_SALE, "sell");
		assertEquals(start + 10, CreditSystem.score(player));
		// Huge windfall cannot exceed the daily cap (+20/day).
		Coins.give(player, 500_000, Reason.SLAYER_REWARD, "boss");
		assertEquals(start + CreditSystem.DAILY_EARN_CREDIT_CAP, CreditSystem.score(player));
		assertConserved();
	}

	@Test
	void aReatomisationCostsCreditUnlessAPlayerDidIt() {
		UUID player = UUID.randomUUID();
		int start = CreditSystem.score(player);
		assertEquals(CreditSystem.DEATH_POINTS, CreditSystem.reatomised(player, false));
		assertEquals(start - CreditSystem.DEATH_POINTS, CreditSystem.score(player));
		assertEquals(0, CreditSystem.reatomised(player, true));
		assertEquals(start - CreditSystem.DEATH_POINTS, CreditSystem.score(player));
		CreditSystem.adjust(player, -10_000, "test");
		assertEquals(0, CreditSystem.reatomised(player, false));
		assertEquals(CreditSystem.MIN_SCORE, CreditSystem.score(player));
	}
}
