package com.civilcraft.economy.market;

import java.util.UUID;

/** A resting order. The id doubles as arrival order for time priority. */
public final class Order {
	public long id;
	public UUID owner;
	public boolean npc;
	public boolean buy;
	/** Limit price in coins per item. */
	public long price;
	/** Items still open. */
	public int quantity;
	public int originalQuantity;
	public long placedStep;

	/** Coins the caller is holding for this order (buy orders escrow their limit price for every open item). */
	public long escrowedCoins() {
		return buy ? price * quantity : 0;
	}

	/** Items the caller is holding for this order (sell orders escrow the items). */
	public int escrowedItems() {
		return buy ? 0 : quantity;
	}
}
