package com.civilcraft.items;

public enum Trigger {
	RIGHT_CLICK("RIGHT CLICK"),
	SNEAK_RIGHT_CLICK("SNEAK RIGHT CLICK"),
	LEFT_CLICK("LEFT CLICK"),
	ON_HIT("ON HIT"),
	ON_KILL("ON KILL"),
	ON_DAMAGED("ON DAMAGED"),
	/** Runs once a second while the item is held or worn. Costs nothing and ignores cooldowns. */
	PASSIVE("PASSIVE");

	private final String label;

	Trigger(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

	/** Triggers the player causes on purpose get action bar feedback when they cannot fire. */
	public boolean isClick() {
		return this == RIGHT_CLICK || this == SNEAK_RIGHT_CLICK || this == LEFT_CLICK;
	}
}
