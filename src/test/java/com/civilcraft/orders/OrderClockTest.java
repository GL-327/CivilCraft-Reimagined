package com.civilcraft.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class OrderClockTest {
	private static final ZoneId UTC = ZoneId.of("UTC");
	private static final ZoneId LONDON = ZoneId.of("Europe/London");

	private static Instant at(int year, int month, int day, int hour, int minute, ZoneId zone) {
		return LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant();
	}

	@Test
	void theDayTurnsOverAtTheFixedTime() {
		long dec10 = LocalDate.of(2026, 12, 10).toEpochDay();
		assertEquals(dec10 - 1, OrderClock.day(at(2026, 12, 10, 5, 59, UTC), UTC), "before 06:00 is still yesterday");
		assertEquals(dec10, OrderClock.day(at(2026, 12, 10, 6, 0, UTC), UTC));
		assertEquals(dec10, OrderClock.day(at(2026, 12, 10, 23, 59, UTC), UTC));
		assertEquals(dec10, OrderClock.day(at(2026, 12, 11, 0, 30, UTC), UTC), "after midnight the orders stay until 06:00");
	}

	@Test
	void theNextPostIsAlwaysTheComingSixOClock() {
		assertEquals(at(2026, 12, 10, 6, 0, UTC), OrderClock.nextPost(at(2026, 12, 10, 2, 0, UTC), UTC));
		assertEquals(at(2026, 12, 11, 6, 0, UTC), OrderClock.nextPost(at(2026, 12, 10, 6, 0, UTC), UTC));
		assertEquals(at(2026, 12, 11, 6, 0, UTC), OrderClock.nextPost(at(2026, 12, 10, 18, 30, UTC), UTC));
	}

	@Test
	void secondsLeftCountDownToThePost() {
		assertEquals(60, OrderClock.secondsLeft(at(2026, 12, 10, 5, 59, UTC), UTC));
		assertEquals(24 * 3600, OrderClock.secondsLeft(at(2026, 12, 10, 6, 0, UTC), UTC));
		for (int hour = 0; hour < 24; hour++) {
			long left = OrderClock.secondsLeft(at(2026, 6, 1, hour, 17, UTC), UTC);
			assertTrue(left > 0 && left <= 24 * 3600);
		}
	}

	@Test
	void clockChangesStillGiveOnePostADay() {
		// The clocks go forward at 01:00 on 29 March 2026 in London, so that night is an hour short.
		Instant before = at(2026, 3, 28, 12, 0, LONDON);
		Instant next = OrderClock.nextPost(before, LONDON);
		assertEquals(at(2026, 3, 29, 6, 0, LONDON), next);
		assertEquals(OrderClock.day(before, LONDON) + 1, OrderClock.day(next, LONDON));
		// 12 hours to midnight, one to the change, then four from 02:00 to 06:00.
		assertEquals(17 * 3600, OrderClock.secondsLeft(before, LONDON));
	}
}
