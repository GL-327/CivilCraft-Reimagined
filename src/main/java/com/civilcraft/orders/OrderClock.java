package com.civilcraft.orders;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** When work orders change over. A new day's orders go up at {@link #POSTED} server time. */
public final class OrderClock {
	public static final LocalTime POSTED = LocalTime.of(6, 0);

	private OrderClock() {
	}

	/** The order day {@code now} falls in, as an epoch day. The hours before {@link #POSTED} belong to the day before. */
	public static long day(Instant now, ZoneId zone) {
		ZonedDateTime local = now.atZone(zone);
		LocalDate date = local.toLocalDate();
		return (local.toLocalTime().isBefore(POSTED) ? date.minusDays(1) : date).toEpochDay();
	}

	/** When the next orders go up. */
	public static Instant nextPost(Instant now, ZoneId zone) {
		return LocalDate.ofEpochDay(day(now, zone) + 1).atTime(POSTED).atZone(zone).toInstant();
	}

	/** Whole seconds until the next orders, never below zero. */
	public static long secondsLeft(Instant now, ZoneId zone) {
		return Math.max(0, nextPost(now, zone).getEpochSecond() - now.getEpochSecond());
	}

	/** "06:00", for the menu. */
	public static String postedAt() {
		return String.format("%02d:%02d", POSTED.getHour(), POSTED.getMinute());
	}
}
