package com.civilcraft.economy.market;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * A small rotating set of NPC listings on the player auction house, so it is never empty. Listings are priced
 * a little above fair value (never below: buying one and reselling to the market makers must not make money),
 * expire after a while and are replaced from a pool of candidate products.
 */
public final class ConsignmentBoard {
	public static final class Listing {
		public long id;
		public String product;
		public int quantity;
		/** Coins per item. */
		public long unitPrice;
		public long expiresStep;

		public long totalPrice() {
			return unitPrice * quantity;
		}
	}

	/** A product the board may list: its current fair unit price and the stack size that usually trades. */
	public record Candidate(String product, long fairUnitPrice, int typicalQuantity) {
	}

	public long nextId = 1;
	public List<Listing> listings = new ArrayList<>();

	/** Expires old listings and, now and then, adds a new one. Call at a modest cadence (the config chance is per call). */
	public void step(MarketConfig cfg, long step, List<Candidate> pool, RandomGenerator rng) {
		listings.removeIf(listing -> listing.expiresStep <= step);
		boolean sparse = listings.size() < cfg.consignmentSlots / 2;
		if (pool.isEmpty() || listings.size() >= cfg.consignmentSlots || (!sparse && rng.nextDouble() >= cfg.consignmentRefreshChance)) {
			return;
		}
		Candidate pick = pool.get(rng.nextInt(pool.size()));
		for (Listing listing : listings) {
			if (listing.product.equals(pick.product())) {
				return;
			}
		}
		double premium = cfg.consignmentMinPremium + rng.nextDouble() * (cfg.consignmentMaxPremium - cfg.consignmentMinPremium);
		Listing listing = new Listing();
		listing.id = nextId++;
		listing.product = pick.product();
		listing.quantity = Math.max(1, (int) Math.round(pick.typicalQuantity() * (0.5 + rng.nextDouble())));
		listing.unitPrice = Math.max(1, (long) Math.ceil(pick.fairUnitPrice() * (1 + premium)));
		listing.expiresStep = step + (long) (cfg.consignmentLifeSteps * (0.6 + 0.4 * rng.nextDouble()));
		listings.add(listing);
	}

	/** A player buys the whole listing. Returns it (the caller charges {@link Listing#totalPrice()} and delivers) or null if gone. */
	public Listing take(long id) {
		for (int i = 0; i < listings.size(); i++) {
			if (listings.get(i).id == id) {
				return listings.remove(i);
			}
		}
		return null;
	}
}
