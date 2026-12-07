package com.civilcraft.economy.bank;

public enum BankTier {
	COPPER("Copper", 100_000, 50_000, 0, 0, "Starting tier"),
	SILVER("Silver", 1_000_000, 300_000, 15_000, 10, "Combat or any gathering skill 10"),
	GOLD("Gold", 10_000_000, 2_000_000, 200_000, 20, "Any skill 20"),
	PLATINUM("Platinum", 50_000_000, 5_000_000, 2_000_000, 30, "Any skill 30"),
	SOVEREIGN("Sovereign", 250_000_000, 10_000_000, 10_000_000, 40, "Any skill 40");

	public final String label;
	public final long depositCap;
	public final long interestCap;
	public final long upgradeCost;
	public final int skill;
	public final String requirement;

	BankTier(String label, long depositCap, long interestCap, long upgradeCost, int skill, String requirement) {
		this.label = label;
		this.depositCap = depositCap;
		this.interestCap = interestCap;
		this.upgradeCost = upgradeCost;
		this.skill = skill;
		this.requirement = requirement;
	}

	public BankTier next() {
		return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
	}
}
