package com.civilcraft.mobs;

/** How far away a player sees mob name plates. The constant names are saved in profiles, so they stay as they are. */
public enum NameplateMode {
	CLOSE("Near", 10),
	ALWAYS("Far", 64),
	OFF("Off", 0);

	private final String label;
	private final int radius;

	NameplateMode(String label, int radius) {
		this.label = label;
		this.radius = radius;
	}

	public String label() {
		return label;
	}

	public int radius() {
		return radius;
	}

	public NameplateMode next() {
		return values()[(ordinal() + 1) % values().length];
	}

	/** A mob shows while it is inside the radius and hides as soon as it is outside. */
	public boolean shows(double distanceSq) {
		return this != OFF && distanceSq <= (double) radius * radius;
	}
}
