package com.civilcraft.economy.stocks;

import java.util.List;

/** The tickers: what drives each one, how hard, and what it pays. Signals are activity ratios fed through MarketMakerService. */
public final class Listings {
	public record Listing(String symbol, String name, boolean crypto, long base, double weeklyYield, String signal, double elasticity,
			String driver) {
	}

	/** Shares (or coins) that move a price by half a percent. */
	public static final int STOCK_DEPTH = 100;
	public static final int CRYPTO_DEPTH = 5_000;
	/** 5% of the float: 100,000 shares, 1,000,000 coins. */
	public static final int STOCK_MAX_POSITION = 5_000;
	public static final int CRYPTO_MAX_POSITION = 50_000;

	public static final List<Listing> ALL = List.of(
		stock("DVM", "Deepvein Mining Co.", 1_000, 0.005, "ore_mined", 0.6, "Ore blocks mined server-wide"),
		stock("GFG", "Greenfield Granary", 800, 0.006, "crops_harvested", 0.5, "Mature crops harvested"),
		stock("NWT", "Northwood Timber", 700, 0.005, "logs_broken", 0.5, "Logs broken"),
		stock("SLF", "Saltline Fisheries", 900, 0.004, "fish_caught", 0.6, "Fish and creatures caught"),
		stock("ALT", "Altarworks Guild", 2_500, 0.003, "slayer_kills", 0.8, "Bounty bosses killed"),
		stock("LRC", "Long Road Caravans", 1_500, 0.008, "caravan_value", 0.7, "Caravan deliveries times payout"),
		stock("HSB", "Hearthstone Builders", 1_200, 0.007, "settlement_appeal", 0.4, "Total settlement appeal"),
		stock("RWS", "Riftward Security", 1_800, 0, "rift_balance", 0.9, "Tunnels sealed minus tunnels left open"),
		stock("RFA", "Runeforge Arms", 2_000, 0.004, "altar_crafts", 0.7, "Runic Altar crafts and reforges"),
		stock("CBT", "Capitol Bonds Trust", 5_000, 0.010, "treasury", 0.3, "National Treasury balance"),
		new Listing("SHRD", "Shardcoin", true, 120, 0, "rift_shards", 1.2, "Rift shards collected"),
		new Listing("DOOM", "Doomcoin", true, 80, 0, "deaths", 1.5, "Player deaths, rising with every one"),
		new Listing("GLOW", "Glowcoin", true, 200, 0, "activity", 1.0, "Players online and blocks placed"));

	private Listings() {
	}

	private static Listing stock(String symbol, String name, long base, double weeklyYield, String signal, double elasticity, String driver) {
		return new Listing(symbol, name, false, base, weeklyYield, signal, elasticity, driver);
	}

	public static Listing get(String symbol) {
		for (Listing listing : ALL) {
			if (listing.symbol().equals(symbol)) {
				return listing;
			}
		}
		throw new IllegalArgumentException("Unknown ticker " + symbol);
	}
}
