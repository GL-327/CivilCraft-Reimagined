package com.civilcraft.slayer;

/** The gear a boss is tuned for: a matched player's HP and defense turn a share of their bar into raw damage. */
public enum Gear {
	G1("G1", 300, 160),
	G1_PLUS("G1+", 350, 200),
	G2("G2", 550, 325),
	G2_PLUS("G2+", 650, 400),
	G3("G3", 950, 550),
	G3_PLUS("G3+", 1_100, 650),
	G4("G4", 1_600, 825);

	public final String label;
	public final int hp;
	public final int defense;

	Gear(String label, int hp, int defense) {
		this.label = label;
		this.hp = hp;
		this.defense = defense;
	}

	/** Damage before defense that takes {@code percent} of a matched player's max HP. */
	public double raw(double percent) {
		return percent * hp * (1 + defense / 100.0) / 100;
	}
}
