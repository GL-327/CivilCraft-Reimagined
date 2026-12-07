package com.civilcraft.world.boss;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Wall-clock event times: every day at some clock times, or every week on one day. Every occurrence is a
 * {@link Slot} with an ordinal that rises by one from slot to slot, so a rotation (three bosses over two slots a day)
 * is just {@code ordinal mod 3} and survives any amount of downtime without stored state beyond the last ordinal handled.
 */
public final class Schedule {
	/** {@code start} is epoch milliseconds. */
	public record Slot(long ordinal, long start) {
	}

	private static final List<String> DAYS = List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");
	private static final long THURSDAY_OFFSET = 4;

	private final ZoneId zone;
	private final List<LocalTime> times;
	private final @Nullable DayOfWeek weekday;

	private Schedule(ZoneId zone, List<LocalTime> times, @Nullable DayOfWeek weekday) {
		this.zone = zone;
		this.times = times;
		this.weekday = weekday;
	}

	/** Every day at each of {@code clockTimes} ("14:00"); bad entries are ignored, and an empty list gives 12:00. */
	public static Schedule daily(ZoneId zone, List<String> clockTimes) {
		List<LocalTime> times = new ArrayList<>();
		for (String text : clockTimes) {
			LocalTime time = parseTime(text);
			if (time != null) {
				times.add(time);
			}
		}
		if (times.isEmpty()) {
			times.add(LocalTime.NOON);
		}
		times.sort(null);
		return new Schedule(zone, List.copyOf(times), null);
	}

	/** Every week at {@code spec}, such as "SAT 19:00"; anything unreadable gives Saturday 19:00. */
	public static Schedule weekly(ZoneId zone, String spec) {
		String[] parts = spec.trim().split("\\s+");
		int day = parts.length == 2 ? DAYS.indexOf(parts[0].toUpperCase(java.util.Locale.ROOT)) : -1;
		LocalTime time = parts.length == 2 ? parseTime(parts[1]) : null;
		return new Schedule(zone, List.of(time != null ? time : LocalTime.of(19, 0)), DayOfWeek.of(day >= 0 ? day + 1 : 6));
	}

	private static @Nullable LocalTime parseTime(String text) {
		try {
			return LocalTime.parse(text.trim());
		} catch (RuntimeException e) {
			return null;
		}
	}

	public Slot slot(long ordinal) {
		long day = weekday == null ? Math.floorDiv(ordinal, times.size()) : ordinal * 7 + residue();
		LocalTime time = weekday == null ? times.get((int) Math.floorMod(ordinal, (long) times.size())) : times.getFirst();
		long start = LocalDate.ofEpochDay(day).atTime(time).atZone(zone).toInstant().toEpochMilli();
		return new Slot(ordinal, start);
	}

	/** The first slot that starts at or after {@code millis}. */
	public Slot firstAtOrAfter(long millis) {
		long day = millis / 86_400_000L;
		long ordinal = weekday == null ? (day - 2) * times.size() : Math.floorDiv(day - residue(), 7) - 1;
		Slot slot = slot(ordinal);
		while (slot.start() < millis) {
			slot = slot(slot.ordinal() + 1);
		}
		return slot;
	}

	/**
	 * The slot to prepare for or run now: the first one not yet handled that did not start more than
	 * {@code lateMillis} ago. Slots missed while the server was down are skipped, not replayed.
	 */
	public Slot next(long now, long handled, long lateMillis) {
		Slot slot = firstAtOrAfter(now - lateMillis);
		return slot.ordinal() <= handled ? slot(handled + 1) : slot;
	}

	/** What the clock says about the next slot: {@code IDLE} until the lead time, {@code COUNTDOWN} until it starts, then {@code START}. */
	public enum Stage {
		IDLE, COUNTDOWN, START
	}

	public record Step(Stage stage, Slot slot) {
	}

	/** The single decision the runtime acts on, from the clock alone: the same answer before and after any restart. */
	public Step step(long now, long handled, long leadMillis, long lateMillis) {
		Slot slot = next(now, handled, lateMillis);
		Stage stage = now >= slot.start() ? Stage.START : now >= slot.start() - leadMillis ? Stage.COUNTDOWN : Stage.IDLE;
		return new Step(stage, slot);
	}

	/**
	 * Which announcement is due: the smallest rung of {@code ladder} (minutes before the start) that the clock has
	 * reached and that has not been announced yet, or -1. After downtime only the most urgent rung is returned.
	 */
	public static int rungDue(List<Integer> ladder, long minutesLeft, int announcedRung) {
		int due = -1;
		for (int rung : ladder) {
			if (minutesLeft <= rung && rung < announcedRung && (due < 0 || rung < due)) {
				due = rung;
			}
		}
		return due;
	}

	/** Epoch days of the chosen weekday, modulo seven, so that {@code day = ordinal * 7 + residue}. */
	private long residue() {
		return Math.floorMod(weekday.getValue() - THURSDAY_OFFSET, 7L);
	}
}
