package com.civilcraft.economy.market;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * One lot of the live event auction, with NPC collectors bidding against the players.
 *
 * Each collector draws a private valuation around the lot's fair value and bids in paced raises up to it, never
 * past it. The first bidders to run out of room drop out, so with no player bids the lot ends near the
 * second-highest valuation: close to fair value however few players are online. A player wins by paying more than
 * every collector is willing to, which is at most fair * maxValuation. The caller escrows player bids, refunds
 * the {@code outbid} fields and pays out the {@link Sale}.
 */
public final class CollectorLot {
	public static final class Collector {
		public String name;
		public long valuation;
		public long nextActStep;
		public boolean retired;
	}

	/** An NPC raise. {@code outbid} is the player who was leading (to be refunded {@code outbidAmount}), or null. */
	public record NpcBid(String collector, long amount, UUID outbid, long outbidAmount) {
	}

	/** Outcome of a player bid: {@code rejected} is null when accepted. */
	public record BidResult(String rejected, UUID outbid, long outbidAmount) {
	}

	/** Final result. Exactly one of {@code player} and {@code collector} is set, unless nobody bid (price 0). */
	public record Sale(UUID player, String collector, long price) {
	}

	private static final String[] NAMES = {"Ardith Vale", "Brom Quillfeather", "Cressida Moor", "Dunmore the Elder", "Edda Frostmantle", "Fenwick Ash"};

	public String id;
	public long fairValue;
	public long startPrice;
	public long currentBid;
	public UUID leader;
	public String leaderCollector;
	public long endStep;
	public int extensions;
	public List<Collector> collectors = new ArrayList<>();

	public static CollectorLot open(MarketConfig cfg, String id, long fairValue, long startStep, long durationSteps, RandomGenerator rng) {
		CollectorLot lot = new CollectorLot();
		lot.id = id;
		lot.fairValue = fairValue;
		lot.startPrice = Math.max(1, (long) Math.floor(fairValue * cfg.startPriceShare));
		lot.endStep = startStep + durationSteps;
		for (int i = 0; i < cfg.collectorCount; i++) {
			Collector collector = new Collector();
			collector.name = i < NAMES.length ? NAMES[i] : NAMES[i % NAMES.length] + " " + (i / NAMES.length + 1);
			double factor = 1 + cfg.valuationSpread * rng.nextGaussian();
			factor = Math.max(cfg.minValuation, Math.min(cfg.maxValuation, factor));
			collector.valuation = Math.max(lot.startPrice, Math.round(fairValue * factor));
			// Stagger the openers so they do not all bid on the first step.
			collector.nextActStep = startStep + rng.nextInt(cfg.collectorMaxPace);
			lot.collectors.add(collector);
		}
		return lot;
	}

	public long minNextBid(MarketConfig cfg) {
		return AuctionRules.minNextBid(cfg, startPrice, currentBid);
	}

	public boolean isOver(long step) {
		return step >= endStep;
	}

	/** Places a player bid; the previous leader (player or collector) is outbid. Extends the lot if it lands near the end. */
	public BidResult bid(MarketConfig cfg, UUID player, long amount, long step) {
		if (isOver(step)) {
			return new BidResult("Auction is over", null, 0);
		}
		if (amount < minNextBid(cfg)) {
			return new BidResult("Bid is too low", null, 0);
		}
		UUID outbid = leader;
		long outbidAmount = leader == null ? 0 : currentBid;
		leader = player;
		leaderCollector = null;
		currentBid = amount;
		extendIfSniped(cfg, step);
		return new BidResult(null, outbid, outbidAmount);
	}

	/** Lets at most one due collector raise. Call once per auction step; returns the bid or null. */
	public NpcBid advance(MarketConfig cfg, long step, RandomGenerator rng) {
		if (isOver(step)) {
			return null;
		}
		if (collectors.isEmpty()) {
			return null;
		}
		int first = rng.nextInt(collectors.size());
		for (int n = 0; n < collectors.size(); n++) {
			Collector collector = collectors.get((first + n) % collectors.size());
			if (collector.retired || collector.nextActStep > step || collector.name.equals(leaderCollector)) {
				continue;
			}
			long lowest = minNextBid(cfg);
			if (lowest > collector.valuation) {
				collector.retired = true;
				continue;
			}
			long raise = currentBid <= 0 ? lowest : currentBid + AuctionRules.minIncrement(cfg, currentBid) * (1 + rng.nextInt(3));
			long amount = Math.min(raise, collector.valuation);
			UUID outbid = leader;
			long outbidAmount = leader == null ? 0 : currentBid;
			leader = null;
			leaderCollector = collector.name;
			currentBid = amount;
			collector.nextActStep = step + cfg.collectorMinPace + rng.nextInt(cfg.collectorMaxPace - cfg.collectorMinPace + 1);
			extendIfSniped(cfg, step);
			return new NpcBid(collector.name, amount, outbid, outbidAmount);
		}
		return null;
	}

	/** The result once the lot is over (or the current standing before that). */
	public Sale sale() {
		return new Sale(leader, leaderCollector, leader == null && leaderCollector == null ? 0 : currentBid);
	}

	private void extendIfSniped(MarketConfig cfg, long step) {
		long end = AuctionRules.extendedEnd(cfg, endStep, step, extensions);
		if (end > endStep) {
			endStep = end;
			extensions++;
		}
	}
}
