package com.civilcraft.politics.crisis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The catalog's table, one crisis at a time: costs and what each response switches on or off. */
class EffectsTest {
	private static long cost(CrisisType type, int response) {
		return type.responses.get(response).cost();
	}

	@Test
	void blight() {
		CrisisType type = CrisisType.BLIGHT;
		assertEquals(300_000, cost(type, 0));
		assertEquals(150_000, cost(type, 1));
		Effects full = Effects.of(type, -1);
		assertEquals(0.5, full.cropGrowth);
		assertEquals(0.10, full.wither);
		assertTrue(full.outerRingsOnly);
		assertNull(full.stockSymbol);

		Effects quarantine = Effects.of(type, 0);
		assertEquals(24, quarantine.endsAfterHours);
		assertEquals(0.15, quarantine.cropPrice);

		Effects seed = Effects.of(type, 1);
		assertEquals(0.75, seed.cropGrowth);
		assertEquals(0.05, seed.wither);

		Effects nothing = Effects.of(type, 2);
		assertEquals(0.5, nothing.cropGrowth);
		assertEquals("GFG", nothing.stockSymbol);
		assertEquals(-20, nothing.stockPercent);
	}

	@Test
	void riftSurge() {
		CrisisType type = CrisisType.RIFT_SURGE;
		assertEquals(400_000, cost(type, 0));
		assertEquals(200_000, cost(type, 1));
		Effects full = Effects.of(type, -1);
		assertEquals(20, full.riftMinutes);
		assertEquals(1, full.riftTiers);
		assertEquals(1, full.riftMinRing);
		assertEquals(1.0, full.riftRewards);

		assertEquals(1.5, Effects.of(type, 0).riftRewards);
		Effects seal = Effects.of(type, 1);
		assertEquals(2, seal.riftMinRing);
		assertEquals(20, seal.riftMinutes);
		Effects nothing = Effects.of(type, 2);
		assertEquals("RWS", nothing.stockSymbol);
		assertEquals(-25, nothing.stockPercent);
	}

	@Test
	void marketPanic() {
		CrisisType type = CrisisType.MARKET_PANIC;
		assertEquals(500_000, cost(type, 0));
		assertEquals(100_000, cost(type, 1));
		Effects full = Effects.of(type, -1);
		assertEquals(2, full.spread);
		assertTrue(full.bidsPaused);
		assertFalse(full.exchangeHalted);

		Effects backstop = Effects.of(type, 0);
		assertEquals(500_000, backstop.treasuryBuy);
		assertEquals(1, backstop.spread);
		assertFalse(backstop.bidsPaused);

		Effects halt = Effects.of(type, 1);
		assertTrue(halt.exchangeHalted);
		assertEquals(24, halt.endsAfterHours);

		Effects nothing = Effects.of(type, 2);
		assertEquals(2, nothing.spread);
		assertTrue(nothing.bidsPaused);
		assertNull(nothing.stockSymbol);
	}

	@Test
	void nightOfTheRestless() {
		CrisisType type = CrisisType.NIGHT_OF_THE_RESTLESS;
		assertEquals(250_000, cost(type, 0));
		assertEquals(350_000, cost(type, 1));
		Effects full = Effects.of(type, -1);
		assertEquals(3, full.zombieSpawns);
		assertEquals(2, full.zombieTiers);
		assertFalse(full.holyLamps);

		Effects patrols = Effects.of(type, 0);
		assertEquals(1, patrols.zombieTiers);
		assertEquals(1.5, patrols.siegeRewards);

		Effects lamps = Effects.of(type, 1);
		assertTrue(lamps.holyLamps);
		assertEquals(2, lamps.zombieTiers);

		assertEquals(2, Effects.of(type, 2).zombieTiers);
	}

	@Test
	void heatwave() {
		CrisisType type = CrisisType.HEATWAVE;
		assertEquals(300_000, cost(type, 0));
		assertEquals(150_000, cost(type, 1));
		Effects full = Effects.of(type, -1);
		assertEquals(-30, full.fishingSpeed);
		assertEquals(0.75, full.cropGrowth);
		assertEquals(10, full.sunFireEvery);
		assertFalse(full.outerRingsOnly);

		Effects aqueduct = Effects.of(type, 0);
		assertEquals(1.0, aqueduct.cropGrowth);
		assertEquals(-30, aqueduct.fishingSpeed);

		Effects rain = Effects.of(type, 1);
		assertTrue(rain.rain);
		assertEquals(-15, rain.fishingSpeed);
		assertEquals(0.875, rain.cropGrowth);
		assertEquals(20, rain.sunFireEvery);

		assertEquals(-30, Effects.of(type, 2).fishingSpeed);
	}

	@Test
	void banditKings() {
		CrisisType type = CrisisType.BANDIT_KINGS;
		assertEquals(200_000, cost(type, 0));
		assertEquals(350_000, cost(type, 1));
		Effects full = Effects.of(type, -1);
		assertEquals(2, full.ambush);
		assertTrue(full.captains);
		assertFalse(full.bounty);
		assertFalse(full.golemEscorts);

		Effects bounty = Effects.of(type, 0);
		assertTrue(bounty.bounty);
		assertTrue(bounty.captains);

		Effects escorts = Effects.of(type, 1);
		assertTrue(escorts.golemEscorts);
		assertFalse(escorts.bounty);

		Effects nothing = Effects.of(type, 2);
		assertEquals("LRC", nothing.stockSymbol);
		assertEquals(-20, nothing.stockPercent);
		assertEquals(2, nothing.ambush);
	}

	@Test
	void theUndecidedDayRunsAtFullEffectWithoutTheStockHit() {
		for (CrisisType type : CrisisType.values()) {
			assertNull(Effects.of(type, -1).stockSymbol, type.title);
			assertEquals(0, Effects.of(type, -1).endsAfterHours, type.title);
		}
	}
}
