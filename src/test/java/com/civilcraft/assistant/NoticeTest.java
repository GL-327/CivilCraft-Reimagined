package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Assistants noticing each other when their players stand close. No server. */
class NoticeTest {
	private static UUID id(int n) {
		return new UUID(0, n);
	}

	private static Notice.Spot at(int n, String level, double x, double z) {
		return new Notice.Spot(id(n), level, x, 64, z);
	}

	private static Set<String> keys(List<Notice.Spot[]> pairs) {
		Set<String> out = new HashSet<>();
		for (Notice.Spot[] pair : pairs) {
			assertTrue(out.add(Notice.key(pair[0].id(), pair[1].id())), "each pair once");
		}
		return out;
	}

	@Test
	void onlyPlayersStandingCloseInTheSameLevelArePaired() {
		List<Notice.Spot> spots = List.of(at(1, "overworld", 0, 0), at(2, "overworld", 4, 3), at(3, "overworld", 40, 0), at(4, "nether", 1, 1),
			at(5, "overworld", -5, 0));
		Set<String> pairs = keys(Notice.pairs(spots, Notice.RANGE));
		assertEquals(Set.of(Notice.key(id(1), id(2)), Notice.key(id(1), id(5))), pairs);
		// Across the edge of a square counts as well as inside one.
		assertEquals(1, Notice.pairs(List.of(at(1, "overworld", 5.9, 0), at(2, "overworld", 6.1, 0)), Notice.RANGE).size());
		assertEquals(0, Notice.pairs(List.of(at(1, "overworld", 0, 0)), Notice.RANGE).size());
		// Up a tower is not close.
		assertEquals(0, Notice.pairs(List.of(at(1, "overworld", 0, 0), new Notice.Spot(id(2), "overworld", 0, 90, 0)), Notice.RANGE).size());
	}

	@Test
	void theWorkGrowsWithThePlayersNearEachOtherNotWithEveryone() {
		// A thousand players spread out in a line, each one close only to the next: one pair each, no more.
		List<Notice.Spot> spots = new ArrayList<>();
		for (int i = 0; i < 1_000; i++) {
			spots.add(at(i + 1, "overworld", i * 5.0, 0));
		}
		assertEquals(999, keys(Notice.pairs(spots, Notice.RANGE)).size());
	}

	@Test
	void aPairIsKeyedTheSameEitherWayRound() {
		assertEquals(Notice.key(id(1), id(2)), Notice.key(id(2), id(1)));
		assertFalse(Notice.key(id(1), id(2)).equals(Notice.key(id(1), id(3))));
	}

	@Test
	void oncePerPairInALongWhileAndNotTooOftenForAnyone() {
		long now = 1_000_000;
		assertTrue(Notice.due(now, null, null, null));
		assertFalse(Notice.due(now, now - Notice.PAIR_GAP_TICKS + 1, null, null));
		assertTrue(Notice.due(now, now - Notice.PAIR_GAP_TICKS, null, null));
		assertFalse(Notice.due(now, null, now - Notice.PLAYER_GAP_TICKS + 1, null));
		assertFalse(Notice.due(now, null, null, now - 1));
		assertTrue(Notice.PAIR_GAP_TICKS >= 20 * 60 * 20);
	}

	@Test
	void pairsThatHaveRestedAreLetGoAndStayDue() {
		long now = 1_000_000;
		java.util.Map<String, Long> pairs = new java.util.HashMap<>();
		pairs.put("old", now - Notice.PAIR_GAP_TICKS);
		pairs.put("new", now - 1);
		Notice.forget(pairs, now, Notice.PAIR_GAP_TICKS);
		assertEquals(Set.of("new"), pairs.keySet());
		// A pair let go is as due as one that rested.
		assertTrue(Notice.due(now, pairs.get("old"), null, null));
		assertFalse(Notice.due(now, pairs.get("new"), null, null));
	}

	@Test
	void mostlyALookSometimesAWaveRarelyAWord() {
		assertEquals(Notice.Act.LINE, Notice.act(0));
		assertEquals(Notice.Act.WAVE, Notice.act(Notice.LINE_ODDS));
		assertEquals(Notice.Act.LOOK, Notice.act(Notice.LINE_ODDS + Notice.WAVE_ODDS));
		assertEquals(Notice.Act.LOOK, Notice.act(0.99));
		assertTrue(Notice.LINE_ODDS < Notice.WAVE_ODDS);
	}

	@Test
	void sheLooksToTheSideTheOtherPlayerIsOn() {
		// Facing south (yaw 0), east is on the left and west on the right.
		assertEquals("l", Notice.side(0, 5, 0));
		assertEquals("r", Notice.side(0, -5, 0));
		// Facing west (yaw 90), north is on the right.
		assertEquals("r", Notice.side(90, 0, -5));
		assertEquals("l", Notice.side(90, 0, 5));
		// Facing north (yaw 180), east is on the right.
		assertEquals("r", Notice.side(180, 5, 0));
	}

	@Test
	void everyLineIsFilledInAndKind() {
		assertTrue(Notice.LINES.size() >= 3);
		for (String line : Notice.LINES) {
			String said = Lines.fill(line, "name", "Sam", "other", "Ann", "me", "M.I.C.A");
			assertFalse(said.contains("{"), said);
			assertTrue(said.contains("Ann"), said);
		}
		assertEquals(null, Notice.SAYING.place());
	}
}
