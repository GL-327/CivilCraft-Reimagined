package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Her pride in her player's town and her siege warnings. No server. */
class TownTest {
	@Test
	void sheNoticesATierGoUpOrDownInTheSameTownOnly() {
		assertEquals(1, Town.moved("oak", 2, "oak", 3));
		assertEquals(-1, Town.moved("oak", 3, "oak", 2));
		assertEquals(0, Town.moved("oak", 3, "oak", 3));
		// Never looked before, a new town, or no town at all: nothing changed.
		assertEquals(0, Town.moved("", 0, "oak", 3));
		assertEquals(0, Town.moved("oak", 2, "elm", 4));
		assertEquals(0, Town.moved("oak", 2, "", 0));
	}

	@Test
	void sheWarnsOfASiegeEarlyEnoughToActOnAndNotBefore() {
		LocalDateTime day = LocalDateTime.of(2026, 12, 9, 0, 0);
		assertFalse(Town.warnNow(day.withHour(20).withMinute(29), 21, Town.WARN_MINUTES));
		assertTrue(Town.warnNow(day.withHour(20).withMinute(30), 21, Town.WARN_MINUTES));
		assertTrue(Town.warnNow(day.withHour(20).withMinute(59), 21, Town.WARN_MINUTES));
		// Once the hour has come the check is running: too late to warn.
		assertFalse(Town.warnNow(day.withHour(21), 21, Town.WARN_MINUTES));
		assertFalse(Town.warnNow(day.withHour(22), 21, Town.WARN_MINUTES));
		assertEquals("21:00", Town.clock(21));
		assertEquals("07:00", Town.clock(7));
	}

	@Test
	void everyLineIsFilledIn() {
		for (List<String> lines : List.of(Town.UP_LINES, Town.DOWN_LINES, Town.SIEGE_LINES)) {
			assertTrue(lines.size() >= 2);
			for (String line : lines) {
				String said = Lines.fill(line, "name", "Sam", "town", "Oakhold", "tier", "Village", "hour", "21:00");
				assertFalse(said.contains("{"), said);
			}
		}
		assertEquals(Direction.Place.OUT, Town.SIEGE.place());
		assertEquals(Direction.Place.OUT, Town.UP.place());
	}
}
