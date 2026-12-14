package com.civilcraft.world.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The clock is always a plain number here: no test waits for anything. */
class ScheduleTest {
	private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
	private static final long MINUTE = 60_000L;
	private static final long HOUR = 60 * MINUTE;
	private static final long LEAD = 5 * MINUTE;
	private static final long LATE = 3 * MINUTE;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private final Schedule bosses = Schedule.daily(ZONE, List.of("21:00", "14:00"));

	private static long at(int year, int month, int day, int hour, int minute) {
		return LocalDateTime.of(year, month, day, hour, minute).atZone(ZONE).toInstant().toEpochMilli();
	}

	private static ZonedDateTime local(long millis) {
		return Instant.ofEpochMilli(millis).atZone(ZONE);
	}

	@Test
	void twoSlotsADayAtTheConfiguredTimes() {
		Schedule.Slot first = bosses.firstAtOrAfter(at(2026, 3, 10, 0, 0));
		assertEquals(at(2026, 3, 10, 14, 0), first.start());
		Schedule.Slot second = bosses.slot(first.ordinal() + 1);
		assertEquals(at(2026, 3, 10, 21, 0), second.start());
		assertEquals(at(2026, 3, 11, 14, 0), bosses.slot(first.ordinal() + 2).start());
	}

	@Test
	void ordinalsAreConsecutiveAcrossDaysAndTimeChanges() {
		long start = at(2026, 3, 25, 12, 0);
		Schedule.Slot slot = bosses.firstAtOrAfter(start);
		for (int i = 0; i < 20; i++) {
			Schedule.Slot next = bosses.firstAtOrAfter(slot.start() + 1);
			assertEquals(slot.ordinal() + 1, next.ordinal());
			assertTrue(next.start() > slot.start());
			slot = next;
		}
	}

	@Test
	void eachBossComesRoundOncePerRotation() {
		long start = at(2026, 6, 1, 0, 0);
		Schedule.Slot slot = bosses.firstAtOrAfter(start);
		int count = WorldBosses.ALL.size();
		// Two slots a day: a boss's turns are a whole rotation of slots apart, and two of them make a day for every boss.
		long next = bosses.slot(slot.ordinal() + count).start() - slot.start();
		long after = bosses.slot(slot.ordinal() + 2L * count).start() - bosses.slot(slot.ordinal() + count).start();
		assertEquals(count * 24 * HOUR, next + after);
		assertEquals(WorldBosses.rotation(slot.ordinal()).id(), WorldBosses.rotation(slot.ordinal() + count).id());
		assertNotEquals(WorldBosses.rotation(slot.ordinal()).id(), WorldBosses.rotation(slot.ordinal() + 1).id());
		for (int i = 0; i < 12; i++) {
			Set<String> ids = new HashSet<>();
			for (int j = 0; j < count; j++) {
				ids.add(WorldBosses.rotation(slot.ordinal() + i + j).id());
			}
			assertEquals(count, ids.size());
		}
	}

	@Test
	void theCountdownStartsFiveMinutesBeforeAndTheEventAtTheTime() {
		long start = at(2026, 3, 10, 14, 0);
		long handled = bosses.firstAtOrAfter(start).ordinal() - 1;
		assertEquals(Schedule.Stage.IDLE, bosses.step(start - 6 * MINUTE, handled, LEAD, LATE).stage());
		assertEquals(Schedule.Stage.COUNTDOWN, bosses.step(start - 5 * MINUTE, handled, LEAD, LATE).stage());
		assertEquals(Schedule.Stage.COUNTDOWN, bosses.step(start - 1, handled, LEAD, LATE).stage());
		assertEquals(Schedule.Stage.START, bosses.step(start, handled, LEAD, LATE).stage());
		assertEquals(start, bosses.step(start - 3 * MINUTE, handled, LEAD, LATE).slot().start());
	}

	@Test
	void aRestartInTheMiddleOfTheCountdownResumesTheSameSlot() {
		long start = at(2026, 3, 10, 21, 0);
		long handled = bosses.firstAtOrAfter(start).ordinal() - 1;
		Schedule.Step before = bosses.step(start - 4 * MINUTE, handled, LEAD, LATE);
		Schedule.Step after = bosses.step(start - 2 * MINUTE, handled, LEAD, LATE);
		assertEquals(before.slot(), after.slot());
		assertEquals(Schedule.Stage.COUNTDOWN, after.stage());
	}

	@Test
	void aHandledSlotIsNeverRunTwice() {
		long start = at(2026, 3, 10, 14, 0);
		Schedule.Slot slot = bosses.firstAtOrAfter(start);
		Schedule.Step step = bosses.step(start + MINUTE, slot.ordinal(), LEAD, LATE);
		assertEquals(slot.ordinal() + 1, step.slot().ordinal());
		assertEquals(Schedule.Stage.IDLE, step.stage());
	}

	@Test
	void aShortOutageStillRunsTheEventALittleLate() {
		long start = at(2026, 3, 10, 14, 0);
		Schedule.Slot slot = bosses.firstAtOrAfter(start);
		Schedule.Step step = bosses.step(start + 2 * MINUTE, slot.ordinal() - 1, LEAD, LATE);
		assertEquals(slot, step.slot());
		assertEquals(Schedule.Stage.START, step.stage());
	}

	@Test
	void aLongOutageSkipsWhatItMissedAndDoesNotReplayIt() {
		long start = at(2026, 3, 10, 14, 0);
		long handled = bosses.firstAtOrAfter(start).ordinal() - 1;
		// Down for three days: the next event is the next real one, not one of the dozen that passed.
		long back = start + 3 * 24 * HOUR + 30 * MINUTE;
		Schedule.Step step = bosses.step(back, handled, LEAD, LATE);
		assertTrue(step.slot().start() > back - LATE);
		assertTrue(step.slot().start() - back <= 24 * HOUR);
		assertEquals(Schedule.Stage.IDLE, step.stage());
	}

	@Test
	void timesAreServerLocalAcrossAClockChange() {
		// 2026-03-29 is the spring-forward day in Berlin: 14:00 is still 14:00 on the wall clock.
		Schedule.Slot slot = bosses.firstAtOrAfter(at(2026, 3, 29, 0, 0));
		assertEquals(14, local(slot.start()).getHour());
		assertEquals(21, local(bosses.slot(slot.ordinal() + 1).start()).getHour());
	}

	@Test
	void theHuntIsWeeklyOnItsDay() {
		Schedule hunt = Schedule.weekly(ZONE, "SAT 19:00");
		Schedule.Slot slot = hunt.firstAtOrAfter(at(2026, 3, 10, 12, 0));
		ZonedDateTime when = local(slot.start());
		assertEquals(DayOfWeek.SATURDAY, when.getDayOfWeek());
		assertEquals(19, when.getHour());
		assertEquals(7 * 24 * HOUR, hunt.slot(slot.ordinal() + 1).start() - slot.start());
		// Just after the start the same hunt is still the one in progress; a day after it the next one is a week off.
		assertEquals(slot, hunt.next(slot.start() + MINUTE, slot.ordinal() - 1, 30 * MINUTE));
		assertEquals(slot.ordinal() + 1, hunt.next(slot.start() + 24 * HOUR, slot.ordinal(), 30 * MINUTE).ordinal());
	}

	@Test
	void everyWeekdayNameWorks() {
		String[] names = {"MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"};
		for (int i = 0; i < names.length; i++) {
			Schedule weekly = Schedule.weekly(ZoneOffset.UTC, names[i] + " 06:30");
			assertEquals(DayOfWeek.of(i + 1), Instant.ofEpochMilli(weekly.firstAtOrAfter(0).start()).atZone(ZoneOffset.UTC).getDayOfWeek());
		}
	}

	@Test
	void badConfigFallsBackToSomethingSane() {
		assertEquals(12, local(Schedule.daily(ZONE, List.of("noon")).firstAtOrAfter(0).start()).getHour());
		assertEquals(DayOfWeek.SATURDAY, local(Schedule.weekly(ZONE, "whenever").firstAtOrAfter(0).start()).getDayOfWeek());
	}

	@Test
	void announcementsGoOutOncePerRungAndOnlyTheMostUrgentAfterDowntime() {
		List<Integer> ladder = List.of(1440, 60, 5);
		int none = Integer.MAX_VALUE;
		assertEquals(-1, Schedule.rungDue(ladder, 25 * 60, none));
		assertEquals(1440, Schedule.rungDue(ladder, 23 * 60, none));
		assertEquals(-1, Schedule.rungDue(ladder, 22 * 60, 1440));
		assertEquals(60, Schedule.rungDue(ladder, 59, 1440));
		assertEquals(5, Schedule.rungDue(ladder, 5, 60));
		// The server was down since yesterday and is back three minutes before the start.
		assertEquals(5, Schedule.rungDue(ladder, 3, none));
		assertEquals(-1, Schedule.rungDue(ladder, 3, 5));
	}
}
