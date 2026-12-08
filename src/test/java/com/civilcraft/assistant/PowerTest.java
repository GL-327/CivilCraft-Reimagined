package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Power.Rates;
import org.junit.jupiter.api.Test;

class PowerTest {
	/** Ten minutes to fill, six standing beside a player, thirty lighting their display. */
	private static final Rates RATES = Rates.of(10, 6, 30);
	private static final double CLOSE = 1e-6;

	@Test
	void sheFillsWhenLeftAloneAndFasterAsleep() {
		assertEquals(60, Power.after(50, 60, false, false, false, false, RATES), CLOSE);
		assertEquals(70, Power.after(50, 60, true, false, false, false, RATES), CLOSE);
		// Asleep it does not matter what else is going on: she is not doing it.
		assertEquals(70, Power.after(50, 60, true, true, true, false, RATES), CLOSE);
		assertEquals(Power.FULL, Power.after(95, 600, false, false, false, false, RATES), CLOSE);
	}

	@Test
	void beingUsedSpendsHerAndBothUsesTogetherSpendFaster() {
		double out = Power.after(50, 60, false, true, false, false, RATES);
		double display = Power.after(50, 60, false, false, true, false, RATES);
		double both = Power.after(50, 60, false, true, true, false, RATES);
		assertEquals(50 - 100 / 6.0, out, CLOSE);
		assertEquals(50 - 100 / 30.0, display, CLOSE);
		assertEquals(50 - 100 / 6.0 - 100 / 30.0, both, CLOSE);
		assertTrue(both < out && out < display && display < 50);
		assertEquals(0, Power.after(1, 600, false, true, true, false, RATES), CLOSE);
	}

	@Test
	void aFullChargeLastsAsLongAsTheSettingsSay() {
		assertEquals(0, Power.after(Power.FULL, 6 * 60, false, true, false, false, RATES), CLOSE);
		assertEquals(0, Power.after(Power.FULL, 30 * 60, false, false, true, false, RATES), CLOSE);
		assertEquals(Power.FULL, Power.after(0, 10 * 60, false, false, false, false, RATES), CLOSE);
		assertEquals(Power.FULL, Power.after(0, 5 * 60, true, false, false, false, RATES), CLOSE);
	}

	@Test
	void inACopyNothingDrainsHer() {
		assertEquals(60, Power.after(50, 60, false, true, true, true, RATES), CLOSE);
	}

	@Test
	void sheCanBeWokenBeforeSheIsFullAndIsDrowsyBeforeSheIsEmpty() {
		assertTrue(Power.LOW_AT < Power.WAKE_AT && Power.WAKE_AT < Power.FULL);
		assertTrue(Power.QUESTION > 0 && Power.QUESTION < Power.LOW_AT);
		// A setting of nothing is treated as one minute, so nothing is ever divided by it.
		Rates quick = Rates.of(0, 0, 0);
		assertEquals(Power.FULL / 60, quick.charge(), CLOSE);
		assertEquals(Power.FULL / 60, quick.out(), CLOSE);
	}

	@Test
	void whatSheSaysAboutItIsHersAndNamesThePlayer() {
		for (var lines : java.util.List.of(Power.LOW_LINES, Power.EMPTY_LINES, Power.REST_LINES, Power.WAKE_LINES, Power.TUNNEL_LINES)) {
			assertTrue(lines.size() >= 2);
			assertTrue(lines.stream().anyMatch(line -> line.contains("{name}")));
		}
	}
}
