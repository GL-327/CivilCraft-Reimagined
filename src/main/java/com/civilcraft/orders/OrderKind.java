package com.civilcraft.orders;

/** What an order asks for. The label heads the order's tooltip. */
public enum OrderKind {
	GATHER("Gathering order"),
	KILL("Clearing order"),
	CRAFT("Crafting order"),
	SELL("Stores order"),
	DEPTH("Tunnel order"),
	FISH("Fishing order");

	public final String label;

	OrderKind(String label) {
		this.label = label;
	}
}
