package com.civilcraft.drius;

/** What a wearer is out on. The label starts the debrief line. */
public enum Mission {
	FIGHT("Fight"),
	RUN("Run"),
	CONTRACT("Contract"),
	HUNT("Hunt"),
	INCIDENT("Incident");

	private final String label;

	Mission(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}
}
