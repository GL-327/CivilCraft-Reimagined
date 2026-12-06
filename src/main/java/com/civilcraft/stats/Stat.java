package com.civilcraft.stats;

import com.civilcraft.core.text.Txt;

public enum Stat {
	DAMAGE("Damage", "⚔", 0xFF5555, 0, false),
	HEALTH("Health", "❤", 0xFF5555, 100, false),
	DEFENSE("Defense", "❈", 0x55FF55, 0, false),
	STRENGTH("Strength", "❁", 0xFF5555, 0, false),
	CRIT_CHANCE("Crit Chance", "☣", 0x5555FF, 30, true),
	CRIT_DAMAGE("Crit Damage", "☠", 0x5555FF, 50, true),
	SPEED("Speed", "✦", 0xFFFFFF, 100, false),
	INTELLIGENCE("Intelligence", "✎", 0x55FFFF, 0, false),
	FEROCITY("Ferocity", "⫽", 0xFF5555, 0, false),
	MAGIC_FIND("Magic Find", "✯", 0x55FFFF, 0, false),
	ABILITY_DAMAGE("Ability Damage", "๑", 0xFF5555, 0, true),
	HEALTH_REGEN("Health Regen", "❣", 0xFF5555, 0, false),
	ATTACK_SPEED("Attack Speed", "⚡", 0xFFFF55, 0, true),
	MINING_SPEED("Mining Speed", "⸕", 0xFFAA00, 0, false),
	MINING_FORTUNE("Mining Fortune", "☘", 0xFFAA00, 0, false),
	FARMING_FORTUNE("Farming Fortune", "☘", 0xFFAA00, 0, false),
	FORAGING_FORTUNE("Foraging Fortune", "☘", 0xFFAA00, 0, false),
	FISHING_SPEED("Fishing Speed", "☂", 0x55FFFF, 0, false),
	SEA_CREATURE_CHANCE("Sea Creature Chance", "α", 0x00AAAA, 0, true);

	private final String displayName;
	private final String symbol;
	private final int color;
	private final double base;
	private final boolean percent;

	Stat(String displayName, String symbol, int color, double base, boolean percent) {
		this.displayName = displayName;
		this.symbol = symbol;
		this.color = color;
		this.base = base;
		this.percent = percent;
	}

	public String displayName() {
		return displayName;
	}

	public String symbol() {
		return symbol;
	}

	/** RGB colour used for this stat everywhere it is shown. */
	public int color() {
		return color;
	}

	public double base() {
		return base;
	}

	public boolean percent() {
		return percent;
	}

	/** "1,200" or "45%". */
	public String format(double value) {
		return Txt.num(value) + (percent ? "%" : "");
	}
}
