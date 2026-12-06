package com.civilcraft.items;

public enum Station {
	/** The crafting grid from {@code /craft}. */
	GRID("Crafting Grid"),
	/** The Runic Altar, which is a physical block handled elsewhere. */
	ALTAR("Runic Altar");

	private final String displayName;

	Station(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}
}
