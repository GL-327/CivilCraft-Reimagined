package com.civilcraft.settlement;

public enum Role {
	MAYOR("Mayor"),
	STEWARD("Steward"),
	MEMBER("Member");

	public final String label;

	Role(String label) {
		this.label = label;
	}

	/** Mayor outranks steward outranks member. */
	public boolean atLeast(Role other) {
		return ordinal() <= other.ordinal();
	}
}
