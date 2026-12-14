package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.Treasury;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PerksTest extends PoliticsFixture {
	UUID chair;
	UUID vice;
	UUID other;

	@BeforeEach
	void people() {
		chair = citizen("Chair");
		vice = citizen("Vice");
		other = citizen("Other");
		seat(chair, vice, null);
		fundTreasury(1_000_000);
		Perks.dailyUpkeep(now);
	}

	@Test
	void theChairFillsThreeSlotsAndTheViceChairOne() {
		assertNull(Perks.activate(chair, Perk.DEEP_VEINS, now));
		assertNull(Perks.activate(chair, Perk.BOUNTIFUL_HARVEST, now));
		assertNull(Perks.activate(chair, Perk.SAFE_ROADS, now));
		assertNotNull(Perks.activate(chair, Perk.NIGHT_MARKET, now));
		assertNull(Perks.activate(vice, Perk.NIGHT_MARKET, now));
		assertEquals(4, Perks.active().size());
		assertNull(Perks.activate(vice, Perk.RIFT_WATCH, now + 1));
		assertFalse(Perks.isActive(Perk.NIGHT_MARKET));
		assertNotNull(Perks.activate(other, Perk.RIFT_WATCH, now));
	}

	@Test
	void theViceChairSlotIsTheirsToSwitchAndTheChairCannotTouchIt() {
		assertNull(Perks.activate(vice, Perk.NIGHT_MARKET, now));
		assertNotNull(Perks.deactivate(chair, Perk.NIGHT_MARKET, now + 2 * DAY));
		assertNull(Perks.deactivate(vice, Perk.NIGHT_MARKET, now + 2 * DAY));
		assertFalse(Perks.isActive(Perk.NIGHT_MARKET));
	}

	@Test
	void aChairWithNoViceUsesAllFourSlots() {
		seat(chair, null, null);
		for (Perk perk : new Perk[] {Perk.DEEP_VEINS, Perk.BOUNTIFUL_HARVEST, Perk.SAFE_ROADS, Perk.NIGHT_MARKET}) {
			assertNull(Perks.activate(chair, perk, now));
		}
		assertNotNull(Perks.activate(chair, Perk.RIFT_WATCH, now));
	}

	@Test
	void aDictatorHasFiveSlotsAndTheyCloseWhenTheRuleEnds() {
		Government.state().dictator = other;
		for (Perk perk : new Perk[] {Perk.DEEP_VEINS, Perk.BOUNTIFUL_HARVEST, Perk.SAFE_ROADS, Perk.NIGHT_MARKET, Perk.RIFT_WATCH}) {
			assertNull(Perks.activate(other, perk, now));
		}
		assertNotNull(Perks.activate(other, Perk.MILITIA_DRILLS, now));
		assertNotNull(Perks.activate(chair, Perk.MILITIA_DRILLS, now));
		Coup.endRule("test");
		assertEquals(4, Perks.active().size());
		assertFalse(Perks.isActive(Perk.RIFT_WATCH));
	}

	@Test
	void aPerkSwitchesOnlyOnceEveryTwentyFourHours() {
		assertNull(Perks.activate(chair, Perk.DEEP_VEINS, now));
		assertNotNull(Perks.deactivate(chair, Perk.DEEP_VEINS, now + 23 * HOUR));
		assertNull(Perks.deactivate(chair, Perk.DEEP_VEINS, now + 24 * HOUR));
		assertNotNull(Perks.activate(chair, Perk.DEEP_VEINS, now + 25 * HOUR));
		assertNull(Perks.activate(chair, Perk.DEEP_VEINS, now + 48 * HOUR));
	}

	@Test
	void upkeepIsPaidAtMidnightAndOnlyOnceADay() {
		Perks.activate(chair, Perk.DEEP_VEINS, now);
		Perks.activate(chair, Perk.TRADE_ACCORD, now);
		long before = Treasury.national().balance();
		pass(15 * HOUR);
		Perks.dailyUpkeep(now);
		assertEquals(before, Treasury.national().balance());
		pass(2 * HOUR);
		Perks.dailyUpkeep(now);
		assertEquals(before - 60_000 - 80_000, Treasury.national().balance());
		Perks.dailyUpkeep(now);
		assertEquals(before - 140_000, Treasury.national().balance());
	}

	@Test
	void aPerkLapsesWhenTheTreasuryCannotPayAndTheRestStayOn() {
		Treasury.national().take(Treasury.national().balance() - 100_000, com.civilcraft.economy.Reason.UPKEEP, "test");
		Perks.activate(chair, Perk.DEEP_VEINS, now);
		Perks.activate(chair, Perk.TRADE_ACCORD, now);
		pass(17 * HOUR);
		Perks.dailyUpkeep(now);
		assertTrue(Perks.isActive(Perk.DEEP_VEINS));
		assertFalse(Perks.isActive(Perk.TRADE_ACCORD));
		assertEquals(40_000, Treasury.national().balance());
		assertTrue(ActLog.recent().get(0).text.contains("Trade Accord"));
	}

	@Test
	void activationNeedsTheTreasuryToCoverADay() {
		Treasury.national().take(Treasury.national().balance(), com.civilcraft.economy.Reason.UPKEEP, "test");
		assertNotNull(Perks.activate(chair, Perk.DEEP_VEINS, now));
	}

	@Test
	void statsAndQueriesFollowTheActivePerks() {
		assertEquals(1, Perks.multiplier(Perk.SLAYER_SUBSIDY));
		Perks.activate(chair, Perk.FISHING_RIGHTS, now);
		Perks.activate(chair, Perk.SLAYER_SUBSIDY, now);
		Perks.activate(chair, Perk.MILITIA_DRILLS, now);
		StatMap stats = new StatMap();
		Perks.addStats(stats);
		assertEquals(1, stats.get(Stat.SEA_CREATURE_CHANCE));
		assertEquals(10, stats.get(Stat.FISHING_SPEED));
		assertEquals(0.85, Perks.multiplier(Perk.SLAYER_SUBSIDY));
		assertEquals(1.05, Perks.xpMultiplier(true));
		assertEquals(1.0, Perks.xpMultiplier(false));
	}

	@Test
	void festivalDayCostsTheTreasuryOnceATermAndBoostsXp() {
		long before = Treasury.national().balance();
		assertNull(Perks.festival(chair, now));
		assertEquals(before - 200_000, Treasury.national().balance());
		assertTrue(Perks.festivalActive());
		assertEquals(1.1, Perks.xpMultiplier(false), 1e-9);
		assertNotNull(Perks.festival(chair, now));
		pass(25 * HOUR);
		assertFalse(Perks.festivalActive());
		assertNotNull(Perks.festival(vice, now));
	}

	@Test
	void theViceChairVetoesOneChairDecisionPerTermWithinADay() {
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 300, now));
		assertNull(Perks.activate(chair, Perk.DEEP_VEINS, now));
		String taxId = Decisions.vetoable(now).get(0).id;
		String perkId = Decisions.vetoable(now).get(1).id;
		assertNotNull(Powers.veto(chair, taxId, now));
		assertNull(Powers.veto(vice, taxId, now));
		assertEquals(200, Taxes.rate(Taxes.Kind.SALES));
		assertNotNull(Powers.veto(vice, perkId, now));
		assertTrue(Perks.isActive(Perk.DEEP_VEINS));
		assertEquals(1, Decisions.vetoable(now).size());
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 300, now));
	}

	@Test
	void aVetoExpiresAfterADayAndResetsWithTheTerm() {
		assertNull(Perks.activate(chair, Perk.DEEP_VEINS, now));
		String id = Decisions.vetoable(now).get(0).id;
		assertNotNull(Powers.veto(vice, id, now + 25 * HOUR));
		assertNull(Powers.veto(vice, id, now + 23 * HOUR));
		assertFalse(Perks.isActive(Perk.DEEP_VEINS));
	}

	@Test
	void grantsAreCappedAtATenthOfTheTreasuryAndOnePerSettlementAWeek() {
		assertNotNull(Powers.grant(chair, "mill", 100_001, now));
		assertNull(Powers.grant(chair, "mill", 60_000, now));
		assertNotNull(Powers.grant(chair, "mill", 1_000, now));
		assertNotNull(Powers.grant(chair, "dock", 60_000, now));
		assertNull(Powers.grant(chair, "dock", 40_000, now));
		assertEquals(60_000, Treasury.account("settlement:mill").balance());
		pass(8 * DAY);
		assertNull(Powers.grant(chair, "mill", 5_000, now));
		assertNotNull(Powers.grant(vice, "mill", 5, now));
	}

	@Test
	void aVetoedGrantReturnsWhatTheSettlementStillHolds() {
		long before = Treasury.national().balance();
		assertNull(Powers.grant(chair, "mill", 50_000, now));
		assertNull(Powers.veto(vice, Decisions.vetoable(now).get(0).id, now));
		assertEquals(before, Treasury.national().balance());
		assertEquals(0, Treasury.account("settlement:mill").balance());
		assertNull(Powers.grant(chair, "mill", 50_000, now));
	}

	/** Last week's grant was never part of this week's total, so taking it back must not open the cap any further. */
	@Test
	void vetoingLastWeeksGrantLeavesThisWeeksCapAlone() {
		assertNull(Powers.grant(chair, "mill", 1_000, now));
		pass(7 * DAY - 1_000);
		assertNull(Powers.grant(chair, "dock", 50_000, now));
		String late = Decisions.vetoable(now).get(0).id;
		pass(2_000);
		long cap = Treasury.national().balance() / 10;
		assertNull(Powers.grant(chair, "mill", cap, now));
		assertNull(Powers.veto(vice, late, now));
		assertNotNull(Powers.grant(chair, "dock", 10_000, now));
	}
}
