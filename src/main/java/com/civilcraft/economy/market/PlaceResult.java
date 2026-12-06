package com.civilcraft.economy.market;

import java.util.List;

/**
 * Outcome of placing an order or trading instantly.
 *
 * Escrow contract: before the call the caller holds {@code escrowCoins} (buys: limit price times quantity)
 * or {@code escrowItems} (sells: the quantity). Afterwards the caller pays out every fill, hands back
 * {@code releaseCoins}/{@code releaseItems} (the unfilled part of an instant order, which does not rest),
 * and keeps whatever {@code resting} still covers escrowed. A rejected order moved nothing: return the escrow.
 */
public record PlaceResult(String rejected, Order resting, List<Fill> fills,
		long escrowCoins, int escrowItems, long releaseCoins, int releaseItems) {

	public static PlaceResult reject(String reason) {
		return new PlaceResult(reason, null, List.of(), 0, 0, 0, 0);
	}

	public boolean accepted() {
		return rejected == null;
	}

	public int filledQuantity() {
		int total = 0;
		for (Fill fill : fills) {
			total += fill.quantity();
		}
		return total;
	}

	public long filledCoins() {
		long total = 0;
		for (Fill fill : fills) {
			total += fill.coins();
		}
		return total;
	}
}
