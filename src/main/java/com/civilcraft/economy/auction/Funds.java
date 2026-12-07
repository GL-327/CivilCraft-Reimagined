package com.civilcraft.economy.auction;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import java.util.UUID;

/** Bids and fees draw on the purse first and then on the bank, so a player never has to withdraw by hand. */
final class Funds {
	private Funds() {
	}

	static long available(UUID player) {
		return Coins.purse(player) + Coins.bank(player);
	}

	/** Moves {@code amount} from the player into the escrow account. False and no change if they cannot cover it. */
	static boolean lock(Treasury escrow, UUID player, long amount, String note) {
		return fillPurse(player, amount) && escrow.collectFrom(player, amount, Reason.AUCTION, note);
	}

	/** Destroys {@code amount} of the player's coins. */
	static boolean fee(UUID player, long amount, String note) {
		return fillPurse(player, amount) && Coins.take(player, amount, Reason.AUCTION_FEE, note);
	}

	private static boolean fillPurse(UUID player, long amount) {
		long purse = Coins.purse(player);
		if (purse >= amount) {
			return true;
		}
		long missing = amount - purse;
		return Coins.bank(player) >= missing && Coins.withdraw(player, missing);
	}
}
