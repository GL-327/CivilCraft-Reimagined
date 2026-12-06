package com.civilcraft.slayer;

/**
 * A player's one active quest, saved with their profile. It charges by kills, then the ritual runs, then it is
 * completed or failed and removed. A restart in the middle of the fight puts it back at full charge: the fight is gone
 * through no fault of the player.
 */
public final class Quest {
	public String family;
	public int tier;
	public double charge;
	public double needed;
	public boolean fighting;

	Quest() {
	}

	public Quest(String family, int tier, double needed) {
		this.family = family;
		this.tier = tier;
		this.needed = needed;
	}

	/** Adds a kill's worth of charge; kills do nothing once the quest is full or in its fight. */
	public void add(double amount) {
		if (!isFull()) {
			charge = Math.min(needed, charge + amount);
		}
	}

	public boolean isFull() {
		return charge >= needed;
	}

	public double progress() {
		return needed <= 0 ? 1 : Math.min(1, charge / needed);
	}

	/** True while the quest can still take kills. */
	public boolean isCharging() {
		return !isFull() && !fighting;
	}

	public void fill() {
		charge = needed;
	}

	public void beginFight() {
		fighting = true;
	}

	/** The fight did not survive (restart, crash): the player keeps the full charge and summons again. */
	public void restore() {
		fighting = false;
		fill();
	}
}
