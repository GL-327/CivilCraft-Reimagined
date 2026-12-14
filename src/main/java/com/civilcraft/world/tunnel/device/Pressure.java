package com.civilcraft.world.tunnel.device;

import com.civilcraft.mobs.MobTiers;
import com.civilcraft.world.tunnel.Depth;
import java.util.Locale;

/**
 * What the wild mobs of a copy are like, read from the same curves that spawn them: {@link Depth#mobLevel} sets their level,
 * {@link MobTiers} turns the level into health and damage and {@link Depth#tierChance} says how often a named, stronger one
 * comes through. Shown in the device so a player knows what a copy asks before going.
 */
public final class Pressure {
	private Pressure() {
	}

	/** The level a wild mob of this copy has before the spread around it. */
	public static int level(int copy) {
		return (int) Math.round(Depth.mobLevel(copy));
	}

	/** How many times harder wild mobs hit here than in copy 1. */
	public static double damageFactor(int copy) {
		return MobTiers.levelDamage(level(copy)) / MobTiers.levelDamage(level(1));
	}

	/** How many times the health wild mobs have here compared with copy 1. */
	public static double healthFactor(int copy) {
		return MobTiers.levelScale(level(copy)) / MobTiers.levelScale(level(1));
	}

	/** The chance a wild mob here comes through named and stronger than its level says. */
	public static double namedChance(int copy) {
		return Depth.tierChance(Depth.wear(copy));
	}

	public static String times(double factor) {
		if (factor < 1.05) {
			return "1";
		}
		return factor < 10 ? String.format(Locale.ROOT, "%.1f", factor) : Long.toString(Math.round(factor));
	}

	/** One plain line: "Mobs here hit 2.4 times harder". Copy 1 is the base the rest are counted from. */
	public static String hitsLine(int copy) {
		double factor = damageFactor(copy);
		return factor < 1.05 ? "Mobs here hit at the base rate" : "Mobs here hit " + times(factor) + " times harder";
	}

	public static String healthLine(int copy) {
		double factor = healthFactor(copy);
		return factor < 1.05 ? "Mobs here have the base health" : "Mobs here have " + times(factor) + " times the health";
	}

	public static String namedLine(int copy) {
		return "About " + Math.round(namedChance(copy) * 100) + " in 100 are named and stronger";
	}
}
