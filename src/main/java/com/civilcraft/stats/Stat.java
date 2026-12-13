package com.civilcraft.stats;

import com.civilcraft.core.text.Txt;

public enum Stat {
	DAMAGE("Damage", "⚔", 0xE0705A, 0, false),
	HEALTH("Health", "❤", 0xD9576B, 100, false),
	DEFENSE("Defense", "⛨", 0x7FB7A0, 0, false),
	STRENGTH("Strength", "✹", 0xC9684A, 0, false),
	CRIT_CHANCE("Crit Chance", "◎", 0x7C9CD6, 30, true),
	CRIT_DAMAGE("Crit Damage", "☠", 0x6A8FD8, 50, true),
	SPEED("Speed", "✦", 0xE6E0C8, 100, false),
	INTELLIGENCE("Intelligence", "✎", 0x5CC8D0, 0, false),
	FEROCITY("Ferocity", "✂", 0xD2754F, 0, false),
	MAGIC_FIND("Magic Find", "✧", 0xC9A0E8, 0, false),
	ABILITY_DAMAGE("Ability Damage", "✺", 0xE08FA0, 0, true),
	HEALTH_REGEN("Health Regen", "❣", 0xE88C9C, 0, false),
	ATTACK_SPEED("Attack Speed", "↯", 0xE6D36A, 0, true),
	MINING_SPEED("Mining Speed", "⸕", 0xD9A441, 0, false),
	MINING_FORTUNE("Mining Fortune", "☘", 0xC8A35A, 0, false),
	FARMING_FORTUNE("Farming Fortune", "❦", 0xA9C46A, 0, false),
	FORAGING_FORTUNE("Foraging Fortune", "♣", 0x7DAF6A, 0, false),
	FISHING_SPEED("Fishing Speed", "☂", 0x5DB6C9, 0, false),
	SEA_CREATURE_CHANCE("Sea Creature Chance", "α", 0x3FA39A, 0, true),
	SKILL_WISDOM("Skill Wisdom", "☯", 0x4FB8C4, 0, false);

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

	/** The colour as a {@code &#rrggbb} code for {@link com.civilcraft.core.text.Txt}. */
	public String code() {
		return String.format("&#%06x", color);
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
