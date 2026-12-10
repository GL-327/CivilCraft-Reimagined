package com.civilcraft.mobs;

/** How far away a player sees mob name plates. */
public enum NameplateMode {
	CLOSE("Up close", 16),
	ALWAYS("Always", 64),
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

	/** Mobs show inside the radius and hide once they are two blocks past it, so one on the edge does not flicker. */
	public boolean shows(double distanceSq, boolean wasShown) {
		if (this == OFF) {
			return false;
		}
		double reach = wasShown ? radius + 2 : radius;
		return distanceSq <= reach * reach;
	}
}
