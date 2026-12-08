package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Treasury;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaxesTest extends PoliticsFixture {
	UUID chair;
	UUID vice;
	UUID payer;

	@BeforeEach
	void people() {
		chair = citizen("Chair");
		vice = citizen("Vice");
		payer = citizen("Payer");
		seat(chair, vice, null);
	}

	@Test
	void defaultsApplyWhileNobodyHoldsTheChair() {
		seat(null, null, null);
		assertEquals(200, Taxes.rate(Taxes.Kind.SALES));
		assertEquals(300, Taxes.rate(Taxes.Kind.SHOP_SELL));
		assertEquals(100, Taxes.rate(Taxes.Kind.LAND));
		assertEquals(0, Taxes.rate(Taxes.Kind.REWARD));
		assertEquals(0.005, Government.bankInterestRate());
	}

	@Test
	void theChairMovesRatesInsideTheBoundsAndTheWeeklyLimit() {
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 300, now));
		assertEquals(300, Taxes.rate(Taxes.Kind.SALES));
		assertNotNull(Taxes.set(chair, Taxes.Kind.SALES, 400, now));
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 100, now));
		assertNotNull(Taxes.set(chair, Taxes.Kind.SALES, 50, now));
		pass(7 * DAY);
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 200, now));
		assertNotNull(Taxes.set(chair, Taxes.Kind.SALES, 700, now));
		assertNotNull(Taxes.set(vice, Taxes.Kind.SALES, 250, now));
		assertNotNull(Taxes.set(payer, Taxes.Kind.SALES, 250, now));
	}

	@Test
	void everyKindHonoursItsOwnBoundsAndSteps() {
		assertNull(Taxes.set(chair, Taxes.Kind.SHOP_SELL, 500, now));
		assertNotNull(Taxes.set(chair, Taxes.Kind.SHOP_SELL, 600, now));
		assertNull(Taxes.set(chair, Taxes.Kind.WEALTH, 40, now));
		assertNotNull(Taxes.set(chair, Taxes.Kind.WEALTH, 60, now));
		assertNull(Taxes.set(chair, Taxes.Kind.LAND, 150, now));
		assertNotNull(Taxes.set(chair, Taxes.Kind.LAND, 250, now));
		assertNull(Taxes.set(chair, Taxes.Kind.REWARD, 200, now));
		assertNull(Taxes.set(chair, Taxes.Kind.CARAVAN, 400, now));
		assertEquals(300, Taxes.landDue(2));
	}

	@Test
	void taxRoundsUpAgainstThePayer() {
		assertEquals(1, Taxes.amount(payer, 1, Taxes.Kind.SALES));
		assertEquals(2, Taxes.amount(payer, 100, Taxes.Kind.SALES));
		assertEquals(3, Taxes.amount(payer, 101, Taxes.Kind.SALES));
		assertEquals(30, Taxes.amount(payer, 1000, Taxes.Kind.SHOP_SELL));
		assertEquals(0, Taxes.amount(payer, 1000, Taxes.Kind.REWARD));
		assertEquals(0, Taxes.amount(payer, 0, Taxes.Kind.SALES));
		assertThrows(IllegalArgumentException.class, () -> Taxes.amount(payer, 100, Taxes.Kind.LAND));
	}

	@Test
	void onSaleMovesTheTaxToTheTreasury() {
		long purse = Coins.purse(payer);
		long treasury = Treasury.national().balance();
		assertEquals(60, Taxes.onSale(payer, 3000, Taxes.Kind.SALES));
		assertEquals(purse - 60, Coins.purse(payer));
		assertEquals(treasury + 60, Treasury.national().balance());
	}

	@Test
	void aShortPurseOnlyPaysWhatItHolds() {
		UUID broke = citizen("Broke");
		Coins.take(broke, Coins.purse(broke) - 5, com.civilcraft.economy.Reason.ADMIN, "test");
		assertEquals(5, Taxes.onSale(broke, 1_000_000, Taxes.Kind.SALES));
		assertEquals(0, Coins.purse(broke));
		assertEquals(0, Taxes.onSale(broke, 1_000_000, Taxes.Kind.SALES));
	}

	@Test
	void aDictatorMayGoToOnePointFiveTimesTheBoundWithoutAWeeklyLimit() {
		Government.state().dictator = payer;
		assertNull(Taxes.set(payer, Taxes.Kind.SALES, 900, now));
		assertEquals(900, Taxes.rate(Taxes.Kind.SALES));
		assertNotNull(Taxes.set(payer, Taxes.Kind.SALES, 901, now));
		assertNotNull(Taxes.set(chair, Taxes.Kind.SALES, 300, now));
		Government.state().dictator = null;
		assertEquals(600, Taxes.rate(Taxes.Kind.SALES));
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 500, now));
	}

	@Test
	void bankInterestStaysBetweenZeroAndOnePointFivePercent() {
		assertNull(Powers.setInterest(chair, 150));
		assertEquals(0.015, Government.bankInterestRate());
		assertNotNull(Powers.setInterest(chair, 151));
		assertNotNull(Powers.setInterest(chair, -1));
		assertNotNull(Powers.setInterest(vice, 100));
		assertNull(Powers.setInterest(chair, 0));
		assertEquals(0, Government.bankInterestRate());
	}

	@Test
	void everyActIsWrittenToThePublicRecordNewestFirstAndCappedAtFifty() {
		for (int i = 0; i < 60; i++) {
			Powers.setInterest(chair, i % 150);
		}
		assertEquals(ActLog.KEEP, ActLog.recent().size());
		assertEquals("Payroll interest set to 0.59% a week. Authorised: Chair.", ActLog.recent().get(0).text);
	}
}
