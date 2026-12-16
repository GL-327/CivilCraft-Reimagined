package com.civilcraft.automation.drill;

/** Why a Laser Drill is not cutting, in words the owner reads on the drill and in its menu. */
public enum Stop {
	RUNNING("&aRunning"),
	OFF("&7Switched off"),
	DISABLED("&7Drills are switched off on this server"),
	NO_BEAM("&cNo HPEBM in the mount"),
	NO_POWER("&cNo fuel and the emitter is spent. It recharges by itself"),
	OWNER_AWAY("&7Waiting for its owner or their team to come online"),
	PROTECTED("&cThe land ahead is protected"),
	UNBREAKABLE("&cUnbreakable block ahead"),
	TOO_HARD("&cThe beam is too weak for the rock ahead"),
	LIQUID("&cWater or lava ahead. It will not open that"),
	BLOCKED("&cA container or machine is in the way"),
	STORE_FULL("&cThe store is full"),
	REACH("&6Reached the end of its reach"),
	UNLOADED("&7The ground ahead is not loaded"),
	VOID("&cThe world ends here");

	public final String text;

	Stop(String text) {
		this.text = text;
	}

	public boolean running() {
		return this == RUNNING;
	}
}
