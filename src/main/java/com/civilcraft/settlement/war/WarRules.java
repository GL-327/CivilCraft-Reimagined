package com.civilcraft.settlement.war;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.jspecify.annotations.Nullable;

/** Who may fight whom, when, and what winning is worth. No world access, so every rule here has a unit test. */
public final class WarRules {
	public static final long HOUR = 60 * 60 * 1000L;
	public static final long DAY = 24 * HOUR;
	public static final int ATTACKER_MIN_TIER = 3;
	public static final int TARGET_MIN_TIER = 2;
	public static final int MAX_TIER_GAP = 2;
	public static final long COST_PER_TIER = 100_000;
	public static final long PREPARATION = 48 * HOUR;
	public static final long WINDOW_LENGTH = HOUR;
	public static final int FIRST_WINDOW_HOUR = 18;
	/** A window must end by 23:00, so the last start is 22:00. */
	public static final int LAST_WINDOW_HOUR = 22;
	public static final int DEFAULT_HOUR = 20;
	/** Windows may be picked up to this many days after the declaration. */
	public static final int WINDOW_DAYS = 4;
	public static final long UNJUST_MARK_WITHIN = 12 * HOUR;
	public static final long UNJUST_PAY_WITHIN = 12 * HOUR;
	public static final int MAX_ALLIES = 3;
	public static final int HOLD_SECONDS = 10 * 60;
	public static final double HOLD_RADIUS = 4;
	public static final double DEFENDER_RADIUS = 8;
	public static final long ATTACKER_COOLDOWN = 7 * DAY;
	public static final long DEFENDER_COOLDOWN = 14 * DAY;
	public static final long FORTIFIED = 14 * DAY;
	public static final long APPEAL_BONUS = 7 * DAY;
	public static final int APPEAL_BONUS_PERCENT = 10;
	public static final int PLUNDER_PERCENT = 20;
	public static final long PLUNDER_CAP = 2_000_000;
	public static final int GOODS_PLUNDER_PERCENT = 50;

	private WarRules() {
	}

	public static long cost(int attackerTier) {
		return COST_PER_TIER * attackerTier;
	}

	/** What stops this declaration, or null when it may go ahead. */
	public static @Nullable String declareProblem(int attackerTier, int targetTier, boolean attackerAtWar, boolean targetAtWar,
		long attackerCooldownEnds, long targetShieldEnds, long attackerBank, long now) {
		if (attackerTier < ATTACKER_MIN_TIER) {
			return "Only a Village or bigger can declare war.";
		}
		if (targetTier < TARGET_MIN_TIER) {
			return "A Camp cannot be attacked.";
		}
		if (Math.abs(attackerTier - targetTier) > MAX_TIER_GAP) {
			return "The target must be within " + MAX_TIER_GAP + " tiers of yours.";
		}
		if (attackerAtWar) {
			return "Your settlement is already at war.";
		}
		if (targetAtWar) {
			return "That settlement is already at war.";
		}
		if (now < attackerCooldownEnds) {
			return "Your settlement cannot declare again for " + daysLeft(attackerCooldownEnds - now) + ".";
		}
		if (now < targetShieldEnds) {
			return "That settlement cannot be declared on for " + daysLeft(targetShieldEnds - now) + ".";
		}
		if (attackerBank < cost(attackerTier)) {
			return "The treasury needs " + cost(attackerTier) + " coins.";
		}
		return null;
	}

	private static String daysLeft(long millis) {
		long hours = (millis + HOUR - 1) / HOUR;
		return hours >= 48 ? (hours + 23) / 24 + " more days" : hours + " more hours";
	}

	/** 20:00 on the third and fourth day after the declaration, when the defender picks nothing. */
	public static long[] defaultWindows(long declaredAt, ZoneId zone) {
		LocalDate day = Instant.ofEpochMilli(declaredAt).atZone(zone).toLocalDate();
		return new long[] {at(day.plusDays(3), DEFAULT_HOUR, zone), at(day.plusDays(4), DEFAULT_HOUR, zone)};
	}

	public static long at(LocalDate day, int hour, ZoneId zone) {
		return day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli();
	}

	/** Why this start time is not a valid siege window, or null. */
	public static @Nullable String windowProblem(long start, long declaredAt, long now, ZoneId zone) {
		ZonedDateTime time = Instant.ofEpochMilli(start).atZone(zone);
		if (time.getMinute() != 0 || time.getHour() < FIRST_WINDOW_HOUR || time.getHour() > LAST_WINDOW_HOUR) {
			return "Windows start on the hour between 18:00 and 22:00.";
		}
		LocalDate declared = Instant.ofEpochMilli(declaredAt).atZone(zone).toLocalDate();
		if (time.toLocalDate().isAfter(declared.plusDays(WINDOW_DAYS))) {
			return "Windows must fall within " + WINDOW_DAYS + " days of the declaration.";
		}
		if (start < declaredAt + PREPARATION) {
			return "Preparation lasts 48 hours.";
		}
		if (start < now + HOUR) {
			return "Pick a time at least an hour away.";
		}
		return null;
	}

	/** Both windows must be valid and must not overlap. */
	public static @Nullable String windowsProblem(long first, long second, long declaredAt, long now, ZoneId zone) {
		String problem = windowProblem(first, declaredAt, now, zone);
		if (problem == null) {
			problem = windowProblem(second, declaredAt, now, zone);
		}
		if (problem == null && Math.abs(first - second) < WINDOW_LENGTH) {
			return "The two windows cannot overlap.";
		}
		return problem;
	}

	/** The defender may still change windows until an hour before the first one. */
	public static boolean windowsLocked(long[] windows, long now) {
		return now >= Math.min(windows[0], windows[1]) - HOUR;
	}

	/** Index of the window that is open at {@code now}, or -1. */
	public static int openWindow(long[] windows, long now) {
		for (int i = 0; i < windows.length; i++) {
			if (now >= windows[i] && now < windows[i] + WINDOW_LENGTH) {
				return i;
			}
		}
		return -1;
	}

	public static long lastEnd(long[] windows) {
		return Math.max(windows[0], windows[1]) + WINDOW_LENGTH;
	}

	/** One second of the siege: the timer runs only with an attacker at the Cornerstone and no defender within 8 blocks of it. */
	public static int advance(int held, boolean attackerAtStone, boolean defenderNear) {
		return attackerAtStone && !defenderNear ? held + 1 : held;
	}

	public static boolean won(int held) {
		return held >= HOLD_SECONDS;
	}

	public static long plunderCoins(long bank) {
		return Math.min(PLUNDER_CAP, Math.max(0, bank) * PLUNDER_PERCENT / 100);
	}

	public static int plunderGoods(int goods) {
		return Math.max(0, goods) * GOODS_PLUNDER_PERCENT / 100;
	}

	public static boolean maySayUnjust(long declaredAt, long now) {
		return now - declaredAt <= UNJUST_MARK_WITHIN;
	}

	/** An unjust declaration is cancelled, with no refund, when the attacker has not paid again by this time. */
	public static boolean unjustExpired(boolean unjust, boolean paid, long markedAt, long now) {
		return unjust && !paid && now >= markedAt + UNJUST_PAY_WITHIN;
	}
}
