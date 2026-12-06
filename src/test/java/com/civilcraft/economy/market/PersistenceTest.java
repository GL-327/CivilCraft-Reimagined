package com.civilcraft.economy.market;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Saved state is plain fields: a reloaded market must carry on exactly like the one that was never saved. */
class PersistenceTest {
	private static final Gson GSON = new Gson();

	@Test
	void marketMakerSurvivesASaveAndLoad() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker original = new MarketMaker(cfg);
		original.addProduct("wheat", 40);
		original.addProduct("ruby", 1_000);
		original.addTrader("Miner", MarketMaker.Role.GATHERER, 3_000_000);
		original.addTrader("Jeweller", MarketMaker.Role.CRAFTER, 3_000_000, "ruby");
		original.addTrader("Broker", MarketMaker.Role.MERCHANT, 3_000_000);
		UUID player = UUID.randomUUID();
		Random rng = new Random(3);
		original.step(0, Map.of(), rng);
		original.buy(player, "ruby", 30, 5_000, 0);
		original.placeOrder(player, "ruby", false, 990, 10, 0);
		original.step(1, Map.of(), rng);

		MarketMaker reloaded = GSON.fromJson(GSON.toJson(original), MarketMaker.class);
		reloaded.bind(cfg);
		Random a = new Random(8);
		Random b = new Random(8);
		for (long step = 2; step < 400; step++) {
			List<Fill> expected = original.step(step, Map.of(), a);
			List<Fill> actual = reloaded.step(step, Map.of(), b);
			assertEquals(expected, actual);
		}
		assertEquals(original.fairValue("ruby"), reloaded.fairValue("ruby"));
		assertEquals(GSON.toJson(original), GSON.toJson(reloaded));
	}

	@Test
	void stocksSurviveASaveAndLoad() {
		MarketConfig cfg = new MarketConfig();
		StockMarket original = StockMarket.withDefaultTickers(cfg);
		original.scheduleNews(500, "GRVS", "Gravemark strikes a rich vein", 0.05);
		Random rng = new Random(1);
		for (int step = 1; step <= 300; step++) {
			original.step(step, Map.of("slayer_kills", 1.4), rng);
		}
		StockMarket reloaded = GSON.fromJson(GSON.toJson(original), StockMarket.class);
		reloaded.bind(cfg);
		Random a = new Random(5);
		Random b = new Random(5);
		for (int step = 301; step <= 900; step++) {
			assertEquals(original.step(step, Map.of(), a), reloaded.step(step, Map.of(), b));
		}
		assertEquals(GSON.toJson(original), GSON.toJson(reloaded));
	}

	@Test
	void auctionStateSurvivesASaveAndLoad() {
		MarketConfig cfg = new MarketConfig();
		Random rng = new Random(2);
		CollectorLot lot = CollectorLot.open(cfg, "lot", 80_000, 0, 600, rng);
		for (long step = 0; step < 30; step++) {
			lot.advance(cfg, step, rng);
		}
		CollectorLot copy = GSON.fromJson(GSON.toJson(lot), CollectorLot.class);
		assertEquals(GSON.toJson(lot), GSON.toJson(copy));

		ConsignmentBoard board = new ConsignmentBoard();
		List<ConsignmentBoard.Candidate> pool = new ArrayList<>(List.of(new ConsignmentBoard.Candidate("ruby", 1_000, 8)));
		board.step(cfg, 0, pool, rng);
		ConsignmentBoard boardCopy = GSON.fromJson(GSON.toJson(board), ConsignmentBoard.class);
		assertEquals(GSON.toJson(board), GSON.toJson(boardCopy));
	}
}
