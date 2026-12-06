package com.civilcraft.economy.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.market.CollectorLot.Collector;
import com.civilcraft.economy.market.CollectorLot.NpcBid;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuctionTest {
	private final MarketConfig cfg = new MarketConfig();
	private final UUID player = UUID.randomUUID();

	@Test
	void incrementsGrowWithThePriceBandAndNeverBelowOneCoin() {
		assertEquals(1, AuctionRules.minIncrement(cfg, 1));
		assertEquals(5, AuctionRules.minIncrement(cfg, 50));
		assertEquals(100, AuctionRules.minIncrement(cfg, 1_000));
		assertEquals(700, AuctionRules.minIncrement(cfg, 10_000));
		// Just over a band edge the lower percentage applies, rounded up.
		assertEquals(501, AuctionRules.minIncrement(cfg, 10_001));
		assertEquals(100_000, AuctionRules.minIncrement(cfg, 5_000_000));
		assertEquals(1_000_000, AuctionRules.minIncrement(cfg, 100_000_000));
		assertEquals(500, AuctionRules.minNextBid(cfg, 500, 0));
		assertEquals(5_350, AuctionRules.minNextBid(cfg, 500, 5_000));
	}

	@Test
	void lateBidsExtendTheLotUpToTheLimit() {
		assertEquals(1_000, AuctionRules.extendedEnd(cfg, 1_000, 900, 0));
		assertEquals(1_000, AuctionRules.extendedEnd(cfg, 1_000, 970, 0));
		assertEquals(1_001, AuctionRules.extendedEnd(cfg, 1_000, 971, 0));
		assertEquals(1_010, AuctionRules.extendedEnd(cfg, 1_000, 980, 0));
		assertEquals(1_029, AuctionRules.extendedEnd(cfg, 1_000, 999, 0));
		assertEquals(1_100, AuctionRules.extendedEnd(cfg, 1_100, 1_000, 0));
		assertEquals(1_120, AuctionRules.extendedEnd(cfg, 1_100, 1_090, cfg.maxExtensions - 1));
		assertEquals(1_000, AuctionRules.extendedEnd(cfg, 1_000, 999, cfg.maxExtensions));
	}

	@Test
	void feesAndTaxRoundAgainstThePlayer() {
		assertEquals(2_000, AuctionRules.listingFee(100_000, 200, 10));
		assertEquals(10, AuctionRules.listingFee(100, 200, 10));
		assertEquals(2_001, AuctionRules.listingFee(100_001, 200, 10));
		assertEquals(50, AuctionRules.salesTax(999, 500));
		assertEquals(0, AuctionRules.salesTax(0, 500));
		assertEquals(949, AuctionRules.sellerProceeds(999, 500));
		for (long price = 1; price < 5_000; price += 7) {
			assertEquals(price, AuctionRules.salesTax(price, 500) + AuctionRules.sellerProceeds(price, 500));
		}
	}

	@Test
	void playerBidsFollowIncrementsAndRefundTheOutbidLeader() {
		Random rng = new Random(1);
		CollectorLot lot = CollectorLot.open(cfg, "lot", 10_000, 0, 600, rng);
		assertEquals(3_000, lot.startPrice);
		assertNotNull(lot.bid(cfg, player, 2_999, 5).rejected());
		CollectorLot.BidResult first = lot.bid(cfg, player, 3_000, 5);
		assertNull(first.rejected());
		assertNull(first.outbid());
		// 3,000 coins is in the 7% band: the minimum raise is 210.
		assertNotNull(lot.bid(cfg, UUID.randomUUID(), 3_209, 6).rejected());
		UUID rival = UUID.randomUUID();
		CollectorLot.BidResult second = lot.bid(cfg, rival, 3_700, 6);
		assertEquals(player, second.outbid());
		assertEquals(3_000, second.outbidAmount());
		assertEquals(rival, lot.leader);
		assertNotNull(lot.bid(cfg, player, 9_999, 600).rejected());
	}

	@Test
	void sniperExtendsTheLotOnlyAFewTimes() {
		CollectorLot lot = CollectorLot.open(cfg, "lot", 10_000, 0, 600, new Random(1));
		long step = 590;
		long bid = 3_000;
		for (int i = 0; i < cfg.maxExtensions + 5; i++) {
			assertNull(lot.bid(cfg, player, bid, step).rejected());
			bid += AuctionRules.minIncrement(cfg, bid);
			step = lot.endStep - 1;
		}
		assertEquals(cfg.maxExtensions, lot.extensions);
		// The first extension lands 30 after the bid at 590, every later one 29 after a bid one step before the end.
		assertEquals(620 + (cfg.maxExtensions - 1) * 29L, lot.endStep);
	}

	@Test
	void collectorsNeverBidPastTheirValuationAndTheLotSellsNearFairValue() {
		long[] fairs = {5, 500, 50_000, 5_000_000};
		for (long fair : fairs) {
			for (int seed = 0; seed < 150; seed++) {
				Random rng = new Random(seed * 31L + fair);
				CollectorLot lot = CollectorLot.open(cfg, "lot", fair, 0, 800, rng);
				long highest = 0;
				for (Collector collector : lot.collectors) {
					assertTrue(collector.valuation <= Math.round(fair * cfg.maxValuation) + 1);
					highest = Math.max(highest, collector.valuation);
				}
				long previous = 0;
				for (long step = 0; step < 2_000 && !lot.isOver(step); step++) {
					NpcBid bid = lot.advance(cfg, step, rng);
					if (bid != null) {
						Collector who = lot.collectors.stream().filter(c -> c.name.equals(bid.collector())).findFirst().orElseThrow();
						assertTrue(bid.amount() <= who.valuation, "collector bid past its valuation");
						assertTrue(bid.amount() > previous, "bids must rise");
						previous = bid.amount();
					}
				}
				CollectorLot.Sale sale = lot.sale();
				assertNotNull(sale.collector(), "someone must win");
				assertNull(sale.player());
				assertTrue(sale.price() >= Math.max(3, fair * 0.6), "fair " + fair + " sold for " + sale.price());
				assertTrue(sale.price() <= highest);
				assertTrue(sale.price() <= fair * cfg.maxValuation + 1);
			}
		}
	}

	@Test
	void aDeterminedPlayerWinsByPayingMoreThanAnyCollectorWillPay() {
		for (int seed = 0; seed < 100; seed++) {
			Random rng = new Random(seed);
			CollectorLot lot = CollectorLot.open(cfg, "lot", 100_000, 0, 800, rng);
			long ceiling = Math.round(100_000 * cfg.maxValuation);
			boolean placed = false;
			for (long step = 0; step < 2_000 && !lot.isOver(step); step++) {
				if (step == 40 && !placed) {
					assertNull(lot.bid(cfg, player, ceiling + AuctionRules.minIncrement(cfg, ceiling), step).rejected());
					placed = true;
				}
				lot.advance(cfg, step, rng);
			}
			assertEquals(player, lot.sale().player(), "seed " + seed);
			assertEquals(ceiling + AuctionRules.minIncrement(cfg, ceiling), lot.sale().price());
		}
	}

	@Test
	void collectorBidsOutbidThePlayerLeaderAndSaySo() {
		Random rng = new Random(4);
		CollectorLot lot = CollectorLot.open(cfg, "lot", 100_000, 0, 800, rng);
		assertNull(lot.bid(cfg, player, 30_000, 0).rejected());
		NpcBid outbid = null;
		for (long step = 0; step < 100 && outbid == null; step++) {
			outbid = lot.advance(cfg, step, rng);
		}
		assertNotNull(outbid);
		assertEquals(player, outbid.outbid());
		assertEquals(30_000, outbid.outbidAmount());
		assertNull(lot.leader);
		assertEquals(outbid.collector(), lot.leaderCollector);
	}

	@Test
	void consignmentBoardRotatesNearFairValue() {
		ConsignmentBoard board = new ConsignmentBoard();
		Random rng = new Random(8);
		List<ConsignmentBoard.Candidate> pool = List.of(
				new ConsignmentBoard.Candidate("wheat", 40, 128),
				new ConsignmentBoard.Candidate("ruby", 1_000, 16),
				new ConsignmentBoard.Candidate("crown", 250_000, 1),
				new ConsignmentBoard.Candidate("gale_core", 60_000, 2),
				new ConsignmentBoard.Candidate("iron_ingot", 120, 64),
				new ConsignmentBoard.Candidate("ember_dust", 900, 8),
				new ConsignmentBoard.Candidate("slime_bloom", 15, 200));
		Set<Long> seen = new HashSet<>();
		boolean everFull = false;
		for (long step = 0; step < 60_000; step += 10) {
			board.step(cfg, step, pool, rng);
			assertTrue(board.listings.size() <= cfg.consignmentSlots);
			Set<String> products = new HashSet<>();
			for (ConsignmentBoard.Listing listing : board.listings) {
				assertTrue(products.add(listing.product), "duplicate product");
				assertTrue(listing.expiresStep > step);
				seen.add(listing.id);
				long fair = pool.stream().filter(c -> c.product().equals(listing.product)).findFirst().orElseThrow().fairUnitPrice();
				assertTrue(listing.unitPrice >= fair * (1 + cfg.consignmentMinPremium), listing.product + " listed too cheap");
				assertTrue(listing.unitPrice <= fair * (1 + cfg.consignmentMaxPremium) + 1, listing.product + " listed too dear");
				assertTrue(listing.quantity >= 1);
			}
			everFull |= board.listings.size() == cfg.consignmentSlots;
			if (step > 500) {
				assertFalse(board.listings.isEmpty());
			}
		}
		assertTrue(seen.size() > 20, "listings should rotate, saw " + seen.size());
		assertTrue(everFull);
		ConsignmentBoard.Listing first = board.listings.get(0);
		assertEquals(first, board.take(first.id));
		assertNull(board.take(first.id));
	}
}
