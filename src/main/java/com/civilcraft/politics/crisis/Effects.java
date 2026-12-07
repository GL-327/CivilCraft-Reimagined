package com.civilcraft.politics.crisis;

import org.jspecify.annotations.Nullable;

/**
 * What a crisis does to the world under a given response. Every field defaults to "no effect", so a crisis only
 * names what it changes. The world side applies these; nothing here touches the game.
 */
public final class Effects {
	/** Crop growth multiplier (0.5 means half as fast). */
	public double cropGrowth = 1;
	/** True when the growth penalty only applies in rings I and II. */
	public boolean outerRingsOnly;
	/** Share of mature crops that wither on harvest in rings I and II. */
	public double wither;
	/** Minutes between rifts, 0 for the normal interval. */
	public int riftMinutes;
	public int riftTiers;
	/** Rifts open from this ring outward: 1 is normal, 2 keeps ring I calm too. */
	public int riftMinRing = 1;
	public double riftRewards = 1;
	/** Multiplier on market makers' spreads. */
	public double spread = 1;
	/** Bram, Pell and Tamsin stop bidding. */
	public boolean bidsPaused;
	public boolean exchangeHalted;
	/** Coins the Treasury spends on stocks when this response is chosen. */
	public long treasuryBuy;
	/** Zombie-family spawn multiplier and extra tiers near settlements. */
	public int zombieSpawns = 1;
	public int zombieTiers;
	public double siegeRewards = 1;
	public boolean holyLamps;
	public int fishingSpeed;
	/** Seconds between a second of fire for players in desert and badlands sunlight, 0 for none. */
	public int sunFireEvery;
	public boolean rain;
	public double ambush = 1;
	public boolean captains;
	/** Captains carry sky beams and the Treasury pays a bounty per kill. */
	public boolean bounty;
	public boolean golemEscorts;
	/** The crisis ends this many hours after the response, 0 to run its full time. */
	public int endsAfterHours;
	/** Extra Bazaar price on crops for 2 days after the response (0.15 is +15%). */
	public double cropPrice;
	/** The stock that falls, and by how much, when this response is chosen. */
	public @Nullable String stockSymbol;
	public int stockPercent;

	/** The effects of {@code type} under response {@code response}; -1 is the undecided first day, which runs at full effect. */
	public static Effects of(CrisisType type, int response) {
		Effects e = new Effects();
		switch (type) {
			case BLIGHT -> {
				e.cropGrowth = 0.5;
				e.outerRingsOnly = true;
				e.wither = 0.10;
				switch (response) {
					case 0 -> {
						e.endsAfterHours = 24;
						e.cropPrice = 0.15;
					}
					case 1 -> {
						e.cropGrowth = 0.75;
						e.wither = 0.05;
					}
					case 2 -> e.fall("GFG", -20);
					default -> {
					}
				}
			}
			case RIFT_SURGE -> {
				e.riftMinutes = 20;
				e.riftTiers = 1;
				switch (response) {
					case 0 -> e.riftRewards = 1.5;
					case 1 -> e.riftMinRing = 2;
					case 2 -> e.fall("RWS", -25);
					default -> {
					}
				}
			}
			case MARKET_PANIC -> {
				e.spread = 2;
				e.bidsPaused = true;
				switch (response) {
					case 0 -> {
						e.spread = 1;
						e.bidsPaused = false;
						e.treasuryBuy = 500_000;
					}
					case 1 -> {
						e.exchangeHalted = true;
						e.endsAfterHours = 24;
					}
					default -> {
					}
				}
			}
			case NIGHT_OF_THE_RESTLESS -> {
				e.zombieSpawns = 3;
				e.zombieTiers = 2;
				switch (response) {
					case 0 -> {
						e.zombieTiers = 1;
						e.siegeRewards = 1.5;
					}
					case 1 -> e.holyLamps = true;
					default -> {
					}
				}
			}
			case HEATWAVE -> {
				e.fishingSpeed = -30;
				e.cropGrowth = 0.75;
				e.sunFireEvery = 10;
				switch (response) {
					case 0 -> e.cropGrowth = 1;
					case 1 -> {
						e.fishingSpeed = -15;
						e.cropGrowth = 0.875;
						e.sunFireEvery = 20;
						e.rain = true;
					}
					default -> {
					}
				}
			}
			case BANDIT_KINGS -> {
				e.ambush = 2;
				e.captains = true;
				switch (response) {
					case 0 -> e.bounty = true;
					case 1 -> e.golemEscorts = true;
					case 2 -> e.fall("LRC", -20);
					default -> {
					}
				}
			}
		}
		return e;
	}

	private void fall(String symbol, int percent) {
		stockSymbol = symbol;
		stockPercent = percent;
	}
}
