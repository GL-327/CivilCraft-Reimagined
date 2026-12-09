package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.Json;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The bond between her and her player: its sum, its stages, its lines and its habits. No server. */
class BondTest {
	@Test
	void eachThingDoneTogetherCountsForAFewPoints() {
		assertEquals(0, Bond.points(0, 0, 0, 0, 0, 0));
		assertEquals(Bond.PER_DAY, Bond.points(1, 0, 0, 0, 0, 0));
		assertEquals(Bond.PER_HOUR, Bond.points(0, 1, 0, 0, 0, 0));
		assertEquals(Bond.PER_QUESTION, Bond.points(0, 0, 1, 0, 0, 0));
		assertEquals(Bond.PER_BOSS, Bond.points(0, 0, 0, 1, 0, 0));
		assertEquals(Bond.PER_NIGHT, Bond.points(0, 0, 0, 0, 1, 0));
		assertEquals(Bond.PER_RESTART, Bond.points(0, 0, 0, 0, 0, 1));
		// A week of evenings: seven days, fourteen hours, fifty questions, ten bosses, seven nights and ten restarts.
		assertEquals(7 * 5 + 14 * 5 + 50 + 10 * 5 + 7 * 5 + 10 * 2, Bond.points(7, 14, 50, 10, 7, 10));
		// Nothing takes any away, and a huge count does not wrap round.
		assertEquals(0, Bond.points(-3, -1, -5, 0, 0, 0));
		assertEquals(Integer.MAX_VALUE, Bond.points(Long.MAX_VALUE / 2, 0, 0, 0, 0, 0));
	}

	@Test
	void theDaysCountFromWhenTheyMet() {
		long met = 1_000_000_000L;
		assertEquals(0, Bond.days(0, met));
		assertEquals(0, Bond.days(met, met + Bond.DAY_MILLIS - 1));
		assertEquals(1, Bond.days(met, met + Bond.DAY_MILLIS));
		assertEquals(12, Bond.days(met, met + 12 * Bond.DAY_MILLIS + 5));
		assertEquals(0, Bond.days(met, met - 1));
	}

	@Test
	void fiveStagesFromNewToInseparable() {
		assertEquals(5, Bond.LEVELS.size());
		assertEquals("New to each other", Bond.LEVELS.getFirst().name());
		assertEquals("Inseparable", Bond.LEVELS.getLast().name());
		for (int i = 1; i < Bond.LEVELS.size(); i++) {
			Bond.Level level = Bond.LEVELS.get(i);
			assertTrue(level.from() > Bond.LEVELS.get(i - 1).from(), level.name());
			assertEquals(i - 1, Bond.level(level.from() - 1));
			assertEquals(i, Bond.level(level.from()));
		}
		assertEquals(0, Bond.level(0));
		assertEquals(Bond.LEVELS.size() - 1, Bond.level(Integer.MAX_VALUE));
	}

	@Test
	void aStageIsHadOnceAndTheBondNeverGoesDown() {
		int friends = Bond.LEVELS.get(Bond.FRIENDS).from();
		assertEquals(-1, Bond.next(0, 0));
		assertEquals(1, Bond.next(0, Bond.LEVELS.get(1).from()));
		assertEquals(-1, Bond.next(1, Bond.LEVELS.get(1).from()));
		// A jump of more than one stage has one moment, for the highest.
		assertEquals(Bond.FRIENDS, Bond.next(0, friends));
		// Fewer points than the stage she has had never take it back.
		assertEquals(-1, Bond.next(Bond.CLOSE, 0));
	}

	@Test
	void askingOrDyingOverAndOverCountsOnceInAWhile() {
		java.util.Map<String, Long> last = new java.util.HashMap<>();
		assertTrue(Bond.counts(last, "question", 0, Bond.QUESTION_GAP_TICKS));
		// Spamming questions four seconds apart counts none of them until the gap is over.
		for (long tick = 80; tick < Bond.QUESTION_GAP_TICKS; tick += 80) {
			assertFalse(Bond.counts(last, "question", tick, Bond.QUESTION_GAP_TICKS));
		}
		assertTrue(Bond.counts(last, "question", Bond.QUESTION_GAP_TICKS, Bond.QUESTION_GAP_TICKS));
		// Each kind keeps its own pause.
		assertTrue(Bond.counts(last, "restart", 10, Bond.RESTART_GAP_TICKS));
		assertFalse(Bond.counts(last, "restart", 20, Bond.RESTART_GAP_TICKS));
		assertTrue(Bond.counts(last, "boss", 20, Bond.BOSS_GAP_TICKS));
	}

	@Test
	void eachStageHasLinesOfItsOwnAllFilledIn() {
		for (int i = 1; i < Bond.LEVELS.size(); i++) {
			Bond.Level level = Bond.LEVELS.get(i);
			for (List<String> lines : List.of(level.reached(), level.hellos(), level.welcomes(), level.nights())) {
				assertTrue(lines.size() >= 2, level.name());
				for (String line : lines) {
					String said = Lines.fill(line, "name", "Sam", "away", "5 hours");
					assertFalse(said.contains("{"), said);
				}
			}
			for (String line : level.welcomes()) {
				String said = Lines.fill(line, "name", "Sam", "away", "5 hours");
				assertTrue(said.contains("5 hours") || said.contains("5 Hours"), said);
			}
		}
		Bond.Level first = Bond.LEVELS.getFirst();
		assertTrue(first.reached().isEmpty() && first.hellos().isEmpty() && first.welcomes().isEmpty() && first.nights().isEmpty());
	}

	@Test
	void herOwnLinesComeOnTopOfTheUsualOnes() {
		assertSame(Welcome.SHORT_LINES, Bond.with(Welcome.SHORT_LINES, List.of()));
		List<String> close = Bond.with(Welcome.SHORT_LINES, Bond.LEVELS.get(Bond.CLOSE).hellos());
		assertTrue(close.containsAll(Welcome.SHORT_LINES));
		assertTrue(close.containsAll(Bond.LEVELS.get(Bond.CLOSE).hellos()));
		assertEquals(Welcome.SHORT_LINES.size() + Bond.LEVELS.get(Bond.CLOSE).hellos().size(), close.size());
	}

	@Test
	void eachHabitComesWithItsStage() {
		assertEquals(0, Bond.linger(Bond.FRIENDS - 1));
		assertEquals(Bond.LINGER_TICKS, Bond.linger(Bond.FRIENDS));
		assertFalse(Bond.hearts(Bond.CLOSE - 1));
		assertTrue(Bond.hearts(Bond.CLOSE));
		assertFalse(Bond.waves(Bond.INSEPARABLE - 1));
		assertTrue(Bond.waves(Bond.INSEPARABLE));
		assertEquals(null, Welcome.shortWay(Bond.CLOSE - 1).sign());
		assertEquals("heart", Welcome.shortWay(Bond.CLOSE).sign());
		assertEquals(Welcome.SHORT_WAY.arms(), Welcome.shortWay(Bond.CLOSE).arms());
		assertEquals(Direction.Place.OUT, Bond.REACHED.place());
		assertEquals(Direction.Place.OUT, Bond.REACHED_CLOSE.place());
	}

	@Test
	void theModelAndThePlayerSeeTheStageAndTheDays() {
		assertEquals("your bond with them: friends, together 12 days", Bond.state(Bond.FRIENDS, 12));
		assertEquals("your bond with them: new to each other, together 1 day", Bond.state(0, 1));
		List<String> lines = Bond.summary("M.I.C.A", Bond.FRIENDS, 140, 12);
		assertTrue(lines.getFirst().contains("Friends") && lines.getFirst().contains("12 days"), lines.getFirst());
		assertTrue(lines.get(1).contains("Close") && lines.get(1).contains("250") && lines.get(1).contains("140"), lines.get(1));
		assertTrue(Bond.summary("M.I.C.A", Bond.FRIENDS, 260, 12).get(1).contains("already"));
		List<String> top = Bond.summary("M.I.C.A", Bond.INSEPARABLE, 900, 40);
		assertEquals(2, top.size());
		for (String line : lines) {
			assertTrue(line.startsWith("&7") || line.startsWith("&8"), line);
		}
		assertTrue(Bond.brief("M.I.C.A", Bond.CLOSE, 30).contains("Close, 30 days together"));
	}

	@Test
	void aProfileFromBeforeTheBondLoadsWithNothingCounted() {
		AssistantData data = Json.GSON.fromJson("{\"tips\": false, \"power\": 40}", AssistantData.class);
		assertEquals(0, data.met);
		assertEquals(0, data.together);
		assertEquals(0, data.bond);
		assertEquals(0, Bond.points(data, 5_000_000_000L));
		assertFalse(data.tips);
	}
}
