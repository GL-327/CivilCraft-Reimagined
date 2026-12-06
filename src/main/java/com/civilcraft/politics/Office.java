package com.civilcraft.politics;

public enum Office {
	CHAIR("Chair"),
	VICE_CHAIR("Vice Chair"),
	JUDGE("Judge");

	public final String title;

	Office(String title) {
		this.title = title;
	}
}
