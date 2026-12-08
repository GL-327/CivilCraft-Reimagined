package com.civilcraft.drius;

/** The things a wearer can do that Drius answers. */
public enum Breach {
	STRIKE_PLAYER("Wearer. No war window is open. Do not strike."),
	ABANDON("Wearer. A contract is not to be abandoned."),
	COUP("Wearer. An irregular appointment is a protocol breach."),
	RECORD("Restricted."),
	MONUMENT("Wearer. The monument is closed at night.");

	private final String warning;

	Breach(String warning) {
		this.warning = warning;
	}

	public String warning() {
		return warning;
	}
}
