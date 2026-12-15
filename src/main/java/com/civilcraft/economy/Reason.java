package com.civilcraft.economy;

/**
 * Why coins moved. Sources create coins ({@link Coins#give}), sinks destroy them ({@link Coins#take}),
 * transfers only move them between accounts. ADMIN may be used for any of the three, and so may DEATH:
 * the coins of a death drop move into note escrow (a transfer) and are destroyed when the note expires or is redeemed by a stranger.
 */
public enum Reason {
	MOB_KILL(Kind.SOURCE),
	SHOP_SALE(Kind.SOURCE),
	SHOP_PURCHASE(Kind.SINK),
	/** Taking back a recent sale: the exact coins the stores paid for it go back. */
	SHOP_BUYBACK(Kind.SINK),
	/** Coins returned for shop goods that did not fit in the pack. */
	SHOP_REFUND(Kind.SOURCE),
	BAZAAR(Kind.TRANSFER),
	BAZAAR_FEE(Kind.SINK),
	AUCTION(Kind.TRANSFER),
	AUCTION_FEE(Kind.SINK),
	TAX(Kind.TRANSFER),
	REFORGE(Kind.SINK),
	ENCHANT(Kind.SINK),
	RELIC_BAG(Kind.SINK),
	SLAYER_FEE(Kind.SINK),
	SLAYER_REWARD(Kind.SOURCE),
	BANK_INTEREST(Kind.TRANSFER),
	/** Credit-scaled interest earned on a 6-hour Locked Savings balance. */
	SAVINGS_INTEREST(Kind.SOURCE),
	/** Principal disbursed to a player taking out a bank loan. */
	LOAN_DISBURSE(Kind.SOURCE),
	/** Principal and interest paid back on a bank loan. */
	LOAN_REPAY(Kind.SINK),
	/** One-time starter stipend awarded for completing M.I.C.A's new-player tutorial. */
	TUTORIAL_REWARD(Kind.SOURCE),
	DEATH(Kind.ANY),
	PAY(Kind.TRANSFER),
	CARAVAN(Kind.SOURCE),
	WAR(Kind.SINK),
	SIEGE(Kind.ANY),
	SETTLEMENT(Kind.TRANSFER),
	UPKEEP(Kind.SINK),
	POLITICS(Kind.TRANSFER),
	STOCKS(Kind.TRANSFER),
	BANK_UPGRADE(Kind.SINK),
	/** A survey mark filed with the survey desk: a waypoint on the map. */
	WAYPOINT(Kind.SINK),
	STARTING_PURSE(Kind.SOURCE),
	/** The fee to sign on for a tunnel run and what the sample case pays out. */
	TUNNEL_RUN(Kind.ANY),
	/** What a work order pays and the fee to swap one. */
	WORK_ORDER(Kind.ANY),
	ADMIN(Kind.ANY),
	OTHER(Kind.TRANSFER);

	public enum Kind {
		SOURCE, SINK, TRANSFER, ANY
	}

	public final Kind kind;

	Reason(Kind kind) {
		this.kind = kind;
	}

	boolean allows(Kind wanted) {
		return kind == wanted || kind == Kind.ANY;
	}
}
