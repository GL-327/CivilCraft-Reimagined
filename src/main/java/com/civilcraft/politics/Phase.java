package com.civilcraft.politics;

public enum Phase {
	TERM("Term"),
	NOMINATION("Nomination"),
	VOTING("Voting");

	public final String label;

	Phase(String label) {
		this.label = label;
	}

	Phase next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
