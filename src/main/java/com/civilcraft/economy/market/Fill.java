package com.civilcraft.economy.market;

import java.util.UUID;

/**
 * One match. The buyer receives {@code quantity} items plus {@code buyerRefund} coins (the escrow held at the
 * buyer's limit price that the better trade price did not use). The seller receives {@link #sellerProceeds()}.
 * Pay out to the non-NPC side by UUID, online or not; NPC sides are already settled by the market maker.
 */
public record Fill(String product, long buyOrderId, long sellOrderId, UUID buyer, UUID seller,
		boolean buyerNpc, boolean sellerNpc, int quantity, long price, long buyerRefund, long fee, long step) {

	public long coins() {
		return price * quantity;
	}

	public long sellerProceeds() {
		return coins() - fee;
	}
}
