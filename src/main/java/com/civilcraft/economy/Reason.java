package com.civilcraft.economy;

/**
 * Why coins moved. Sources create coins ({@link Coins#give}), sinks destroy them ({@link Coins#take}),
 * transfers only move them between accounts. ADMIN may be used for any of the three.
 */
public enum Reason {
	MOB_KILL(Kind.SOURCE),
	SHOP_SALE(Kind.SOURCE),
	SHOP_PURCHASE(Kind.SINK),
	BAZAAR(Kind.TRANSFER),
	AUCTION(Kind.TRANSFER),
	AUCTION_FEE(Kind.SINK),
	TAX(Kind.TRANSFER),
	REFORGE(Kind.SINK),
	SLAYER_FEE(Kind.SINK),
	SLAYER_REWARD(Kind.SOURCE),
	BANK_INTEREST(Kind.TRANSFER),
	DEATH(Kind.SINK),
	PAY(Kind.TRANSFER),
	CARAVAN(Kind.SOURCE),
	SETTLEMENT(Kind.TRANSFER),
	UPKEEP(Kind.SINK),
	POLITICS(Kind.TRANSFER),
	STOCKS(Kind.TRANSFER),
	STARTING_PURSE(Kind.SOURCE),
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
