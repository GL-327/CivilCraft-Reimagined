package com.civilcraft.settlement;

/** Who may invite new members. */
public enum Invites {
	MAYOR("Mayor only", Role.MAYOR),
	STEWARDS("Mayor and stewards", Role.STEWARD),
	MEMBERS("Any member", Role.MEMBER);

	public final String label;
	public final Role least;

	Invites(String label, Role least) {
		this.label = label;
		this.least = least;
	}

	public Invites next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
