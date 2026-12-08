package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.civilcraft.assistant.Surroundings.Threat;
import com.civilcraft.assistant.Surroundings.View;
import com.civilcraft.assistant.Worry.Kind;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SurroundingsTest {
	private static final View CALM = new View("", "plains", "day", "clear sky", 15, true, false, 20, 20, 20, List.of(), List.of(), "", List.of(), "", List.of());
	/** Everything wrong at once: hurt, starving, at sunset in the open, with a zombie at their back. */
	private static final View BAD = new View("Ashford", "dark forest", "sunset", "rain", 3, true, false, 4, 20, 2, List.of("in water"),
		List.of(new Threat("zombie", 2, 4), new Threat("creeper", 1, 9)), "zombie", List.of("Kim", "Lee"), "a chest",
		List.of("the menu bank open", "holding an iron pickaxe that is nearly broken", "armour 8 of 20"));

	@Test
	void aLineSaysEverythingSheCanSee() {
		assertEquals("plains, day, clear sky, under open sky, health 20 of 20, nothing hostile close", CALM.line());
		assertEquals("in the town of Ashford, dark forest, sunset, rain, dark, under open sky, health 4 of 20, starving, in water, "
			+ "hostile close by: 2 zombies and a creeper, the nearest 4 blocks off and behind them, people near: Kim and Lee, looking at a chest, "
			+ "on their screen: the menu bank open, holding an iron pickaxe that is nearly broken and armour 8 of 20", BAD.line());
		View cave = new View("", "dripstone caves", "", "", 6, false, true, 20, 20, 10, List.of(), List.of(), "", List.of(), "", List.of());
		assertEquals("dripstone caves, dim, underground, health 20 of 20, hungry, nothing hostile close", cave.line());
	}

	@Test
	void theHourComesFromTheClock() {
		assertEquals("sunrise", Surroundings.hour(0));
		assertEquals("day", Surroundings.hour(6_000));
		assertEquals("sunset", Surroundings.hour(12_000));
		assertEquals("night", Surroundings.hour(18_000));
		assertEquals("dawn", Surroundings.hour(23_500));
		assertEquals("day", Surroundings.hour(24_000 * 7 + 6_000));
	}

	@Test
	void thingsAreCountedTheWayPeopleSayThem() {
		assertEquals("a creeper", Surroundings.counted("creeper", 1));
		assertEquals("an enderman", Surroundings.counted("enderman", 1));
		assertEquals("3 zombies", Surroundings.counted("zombie", 3));
		assertEquals("2 endermen", Surroundings.counted("enderman", 2));
		assertEquals("2 witches", Surroundings.counted("witch", 2));
		assertEquals("2 wither skeletons", Surroundings.counted("wither skeleton", 2));
		assertEquals("something", Surroundings.counted("", 1));
		assertEquals("", Surroundings.listed(List.of()));
		assertEquals("a", Surroundings.listed(List.of("a")));
		assertEquals("a and b", Surroundings.listed(List.of("a", "b")));
		assertEquals("a, b and c", Surroundings.listed(List.of("a", "b", "c")));
		assertEquals("rot walker", Surroundings.plain("  Rot Walker "));
	}

	@Test
	void sheSpeaksOfTheWorstThingFirstAndOfEachOnlyOnce() {
		Map<Kind, Long> last = new EnumMap<>(Kind.class);
		assertNull(Worry.worst(CALM, 1_000, last));
		assertEquals(Kind.BEHIND, Worry.worst(BAD, 1_000, last));
		last.put(Kind.BEHIND, 1_000L);
		assertEquals(Kind.HURT, Worry.worst(BAD, 1_001, last));
		last.put(Kind.HURT, 1_001L);
		assertEquals(Kind.HUNGER, Worry.worst(BAD, 1_002, last));
		last.put(Kind.HUNGER, 1_002L);
		assertEquals(Kind.DUSK, Worry.worst(BAD, 1_003, last));
		last.put(Kind.DUSK, 1_003L);
		assertNull(Worry.worst(BAD, 1_004, last));
		// What is behind them comes round again soonest.
		assertEquals(Kind.BEHIND, Worry.worst(BAD, 1_000 + Worry.BEHIND_GAP_TICKS, last));
	}

	@Test
	void herWarningNamesWhatItIs() {
		assertEquals("Behind you, Sam! A creeper.", Worry.line(Worry.BEHIND_LINES, "Sam", "a creeper", 0));
		assertEquals("Sam, turn around. There is a creeper right behind you.", Worry.line(Worry.BEHIND_LINES, "Sam", "a creeper", 1));
		assertEquals(Worry.line(Worry.DUSK_LINES, "Sam", "", 0), Worry.line(Worry.DUSK_LINES, "Sam", "", Worry.DUSK_LINES.size()));
	}
}
