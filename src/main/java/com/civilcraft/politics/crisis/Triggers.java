package com.civilcraft.politics.crisis;

import com.civilcraft.world.season.Season;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** When a crisis may begin: the daily chances by season and the conditions the world has to meet. */
public final class Triggers {
	public static final int RIFTS_FESTERED = 3;
	public static final int CARAVANS_AMBUSHED = 5;
	public static final long TREASURY_FLOOR = 50_000;
	/** CBT falling this far from its 3-day high starts a Market Panic. */
	public static final double CBT_FALL = 0.30;
	public static final long CBT_WINDOW = 3 * 24 * 60 * 60 * 1000L;
	/** Chance that a Night of the Restless follows a Rift Surge. */
	public static final double NIGHT_AFTER_SURGE = 0.5;

	private Triggers() {
	}

	/** The chance per day that {@code type} starts, given the season; 0 for the crises that only start on an event. */
	public static double daily(CrisisType type, @Nullable Season season) {
		if (season == null) {
			return 0;
		}
		return switch (type) {
			case BLIGHT -> season == Season.BLOOMTIDE || season == Season.EMBERFALL ? 0.05 : 0;
			case NIGHT_OF_THE_RESTLESS -> season == Season.DEEPFROST ? 0.03 : 0;
			case HEATWAVE -> season == Season.HIGHSUN ? 0.04 : 0;
			default -> 0;
		};
	}

	public static boolean riftSurge(int festeredInDay) {
		return festeredInDay >= RIFTS_FESTERED;
	}

	public static boolean banditKings(int ambushesInDay) {
		return ambushesInDay >= CARAVANS_AMBUSHED;
	}

	/** True when the price now is 30% below the highest reading of the last 3 days. */
	public static boolean cbtFell(List<CrisisState.Sample> samples, long now, long price) {
		long high = 0;
		for (CrisisState.Sample sample : samples) {
			if (now - sample.time <= CBT_WINDOW) {
				high = Math.max(high, sample.price);
			}
		}
		return high > 0 && price > 0 && price <= high * (1 - CBT_FALL);
	}

	/** The Treasury crossing below the floor; sitting under it from the start (a new world) does not count. */
	public static boolean treasuryDropped(long before, long now) {
		return before >= TREASURY_FLOOR && now < TREASURY_FLOOR;
	}
}
