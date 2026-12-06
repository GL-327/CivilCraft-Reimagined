package com.civilcraft.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Ledger;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.settlement.scan.Appeal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpkeepTest {
	private static final long DAY_MILLIS = 86_400_000L;
	private static final long NOW = 1_800_000_000_000L;

	@TempDir
	Path dir;

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		Class.forName(Treasury.class.getName());
		Class.forName(Ledger.class.getName());
	}

	@BeforeEach
	void start() {
		JsonStore.loadAll(dir);
	}

	@AfterEach
	void stop() {
		JsonStore.unloadAll();
	}

	private static Settlement settlement(int tier) {
		Settlement settlement = new Settlement();
		settlement.id = UUID.randomUUID().toString().substring(0, 8);
		settlement.name = "Test";
		settlement.tier = tier;
		settlement.foundedAt = NOW - 30 * DAY_MILLIS;
		settlement.join(UUID.randomUUID(), 12, NOW);
		settlement.join(UUID.randomUUID(), 12, NOW);
		return settlement;
	}

	private static void fund(Settlement settlement, long coins) {
		Treasury.account(settlement.treasuryId()).give(coins, Reason.ADMIN, "test");
	}

	private static long balance(Settlement settlement) {
		return Treasury.account(settlement.treasuryId()).balance();
	}

	private static Upkeep.Result day(Settlement settlement, long today) {
		return Upkeep.runDay(settlement, today, NOW);
	}

	@Test
	void upkeepAndLandTaxAreTakenFromTheTreasury() {
		Settlement settlement = settlement(2);
		fund(settlement, 10_000);
		long nationalBefore = Treasury.national().balance();
		Upkeep.Result result = day(settlement, 100);
		assertTrue(result.paid());
		// 3,000 upkeep and 200 land tax at tier 2.
		assertEquals(10_000 - 3_200, balance(settlement));
		assertEquals(nationalBefore + 200, Treasury.national().balance());
		assertEquals(0, settlement.unpaidDays);
	}

	@Test
	void theUpkeepDueIsTheCatalogAmountPlusLandTax() {
		assertEquals(1_000 + 100, Upkeep.due(settlement(1)));
		assertEquals(40_000 + 600, Upkeep.due(settlement(6)));
	}

	@Test
	void anUnpaidDayStopsProductionAtOnce() {
		Settlement settlement = settlement(1);
		activeDay(settlement);
		Upkeep.Result result = day(settlement, 100);
		assertFalse(result.paid());
		assertEquals(1, settlement.unpaidDays);
		assertEquals(0, settlement.goods, 1e-9);
		assertFalse(settlement.producing());
	}

	@Test
	void theClaimOpensUpAfterThreeUnpaidDays() {
		Settlement settlement = settlement(2);
		day(settlement, 100);
		day(settlement, 101);
		assertFalse(settlement.weakened());
		day(settlement, 102);
		assertTrue(settlement.weakened());
	}

	@Test
	void theTierDropsEverySeventhUnpaidDay() {
		Settlement settlement = settlement(3);
		for (int d = 1; d <= 6; d++) {
			assertFalse(day(settlement, 100 + d).tierDropped());
		}
		assertEquals(3, settlement.tier);
		assertTrue(day(settlement, 107).tierDropped());
		assertEquals(2, settlement.tier);
		for (int d = 8; d <= 13; d++) {
			day(settlement, 100 + d);
		}
		assertEquals(2, settlement.tier);
		day(settlement, 114);
		assertEquals(1, settlement.tier);
	}

	@Test
	void atTheLowestTierAnotherWeekDissolvesTheClaim() {
		Settlement settlement = settlement(1);
		for (int d = 1; d <= 13; d++) {
			assertEquals(Upkeep.Ending.NONE, day(settlement, 100 + d).ending());
		}
		assertEquals(Upkeep.Ending.UNPAID, day(settlement, 114).ending());
	}

	@Test
	void aHigherTierGetsTheSameWeekAtEachStepBeforeItEnds() {
		Settlement settlement = settlement(2);
		Upkeep.Result last = null;
		for (int d = 1; d <= 14; d++) {
			last = day(settlement, 100 + d);
		}
		// Seven days to Camp, seven more to the end.
		assertEquals(1, settlement.tier);
		assertEquals(Upkeep.Ending.UNPAID, last.ending());
	}

	@Test
	void payingStartsEverythingAgain() {
		Settlement settlement = settlement(1);
		day(settlement, 101);
		day(settlement, 102);
		assertEquals(2, settlement.unpaidDays);
		fund(settlement, 5_000);
		day(settlement, 103);
		assertEquals(0, settlement.unpaidDays);
		assertTrue(settlement.producing());
	}

	@Test
	void aDepositSettlesAnOverdueDayRightAway() {
		Settlement settlement = settlement(1);
		day(settlement, 101);
		day(settlement, 102);
		fund(settlement, 1_100);
		assertTrue(Upkeep.settleOverdue(settlement));
		assertEquals(0, settlement.unpaidDays);
		assertEquals(0, balance(settlement));
	}

	@Test
	void aDepositThatFallsShortSettlesNothing() {
		Settlement settlement = settlement(1);
		day(settlement, 101);
		fund(settlement, 1_099);
		assertFalse(Upkeep.settleOverdue(settlement));
		assertEquals(1, settlement.unpaidDays);
		assertEquals(1_099, balance(settlement));
	}

	@Test
	void citizensProduceOnlyOnDaysSomeoneWasInTheClaimForHalfAnHour() {
		Settlement settlement = settlement(1);
		fund(settlement, 100_000);
		settlement.citizens = citizens(2);
		settlement.activityDay = 99;
		settlement.minutes = new java.util.HashMap<>(Map.of(UUID.randomUUID(), 29));
		day(settlement, 100);
		assertEquals(0, settlement.goods, 1e-9);

		settlement.minutes.put(UUID.randomUUID(), 30);
		day(settlement, 101);
		assertEquals(6, settlement.goods, 1e-9);
		assertTrue(settlement.minutes.isEmpty());
	}

	@Test
	void theStockpileStopsGrowingAtAWeek() {
		Settlement settlement = settlement(1);
		fund(settlement, 1_000_000);
		settlement.citizens = citizens(2);
		for (int d = 1; d <= 12; d++) {
			activeDay(settlement);
			day(settlement, 100 + d);
		}
		assertEquals(7 * 6, settlement.goods, 1e-9);
	}

	@Test
	void weaversAddToTheOutput() {
		Settlement settlement = settlement(1);
		fund(settlement, 1_000_000);
		settlement.citizens = citizens(2);
		settlement.citizens.get(0).job = Job.WEAVER;
		settlement.citizens.get(1).job = Job.WEAVER;
		activeDay(settlement);
		day(settlement, 100);
		assertEquals(6 * 1.10, settlement.goods, 1e-9);
	}

	@Test
	void aSettlementWithoutASecondMemberLapsesAfterTheGracePeriod() {
		Settlement lonely = settlement(1);
		lonely.members.keySet().stream().skip(1).toList().forEach(lonely.members::remove);
		lonely.foundedAt = NOW - Config.get().settlementLapseDays * DAY_MILLIS + 1;
		assertEquals(Upkeep.Ending.NONE, day(lonely, 100).ending());
		lonely.foundedAt = NOW - Config.get().settlementLapseDays * DAY_MILLIS;
		assertEquals(Upkeep.Ending.LAPSED, day(lonely, 101).ending());
	}

	@Test
	void aSettlementWithTwoMembersNeverLapses() {
		Settlement settlement = settlement(1);
		settlement.foundedAt = 0;
		assertEquals(Upkeep.Ending.NONE, day(settlement, 100).ending());
	}

	@Test
	void twoFailedDayScansInARowTakeATierAway() {
		Settlement settlement = settlement(3);
		fund(settlement, 1_000_000);
		settlement.appeal = appeal(500);
		assertFalse(day(settlement, 101).tierDropped());
		assertEquals(1, settlement.failedScans);
		assertTrue(day(settlement, 102).tierDropped());
		assertEquals(2, settlement.tier);
		assertEquals(0, settlement.failedScans);
	}

	@Test
	void oneGoodScanClearsTheWarning() {
		Settlement settlement = settlement(3);
		fund(settlement, 1_000_000);
		settlement.appeal = appeal(500);
		day(settlement, 101);
		settlement.appeal = appeal(650);
		day(settlement, 102);
		settlement.appeal = appeal(500);
		day(settlement, 103);
		assertEquals(3, settlement.tier);
		assertEquals(1, settlement.failedScans);
	}

	@Test
	void theLowestTierCannotFallFurther() {
		Settlement settlement = settlement(1);
		fund(settlement, 1_000_000);
		settlement.appeal = appeal(0);
		for (int d = 1; d <= 5; d++) {
			day(settlement, 100 + d);
		}
		assertEquals(1, settlement.tier);
	}

	private static Appeal appeal(int total) {
		return new Appeal(total, 0, 0, 0, 0, 0, 0, total, List.of(), List.of(), List.of(), Map.of(), 0);
	}

	private static void activeDay(Settlement settlement) {
		settlement.activityDay = 0;
		settlement.minutes.put(UUID.randomUUID(), 45);
	}

	private static List<Citizen> citizens(int count) {
		List<Citizen> citizens = new java.util.ArrayList<>();
		for (int i = 0; i < count; i++) {
			Citizen citizen = new Citizen();
			citizen.id = UUID.randomUUID();
			citizen.name = "C" + i;
			citizen.job = Job.FARMER;
			citizens.add(citizen);
		}
		return citizens;
	}
}
