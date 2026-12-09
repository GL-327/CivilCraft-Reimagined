package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The way back to a town for a player lost far out at night. No server. */
class WayHomeTest {
	@Test
	void sheGivesTheWayOnEightPointsOfTheCompass() {
		// North is towards smaller z, as in the game.
		assertEquals("north", WayHome.compass(0, -100));
		assertEquals("south", WayHome.compass(0, 100));
		assertEquals("east", WayHome.compass(100, 0));
		assertEquals("west", WayHome.compass(-100, 0));
		assertEquals("north-east", WayHome.compass(100, -100));
		assertEquals("south-west", WayHome.compass(-100, 100));
		assertEquals("north", WayHome.compass(10, -100));
	}

	@Test
	void sheRoundsTheDistanceTheWayAPersonWould() {
		assertEquals("about 350 blocks", WayHome.rough(362));
		assertEquals("about 50 blocks", WayHome.rough(3));
		assertEquals("about 1200 blocks", WayHome.rough(1_234));
	}

	@Test
	void theNearestPlaceWins() {
		List<WayHome.Spot> spots = List.of(new WayHome.Spot(WayHome.CAPITOL, 0, 0), new WayHome.Spot("Oakhold", 1_000, 0));
		WayHome.Way way = WayHome.nearest(spots, 800, 300);
		assertEquals("Oakhold", way.place());
		assertEquals("north-east", way.compass());
		assertEquals(361, way.distance());
		assertEquals(WayHome.CAPITOL, WayHome.nearest(spots, -500, 0).place());
		assertNull(WayHome.nearest(List.of(), 0, 0));
	}

	@Test
	void sheOffersItOnlyAtNightAfterAWhileFarOutAndOnce() {
		assertTrue(WayHome.lost(true, WayHome.FAR_BLOCKS, WayHome.WANDER_TICKS, false));
		assertFalse(WayHome.lost(false, WayHome.FAR_BLOCKS, WayHome.WANDER_TICKS, false));
		assertFalse(WayHome.lost(true, WayHome.FAR_BLOCKS - 1, WayHome.WANDER_TICKS, false));
		assertFalse(WayHome.lost(true, WayHome.FAR_BLOCKS, WayHome.WANDER_TICKS - 1, false));
		assertFalse(WayHome.lost(true, WayHome.FAR_BLOCKS, WayHome.WANDER_TICKS, true));
	}

	@Test
	void theWayGoesWithWhatSheSeesAndTheScriptedBrainCanSayIt() {
		WayHome.Way way = new WayHome.Way(WayHome.CAPITOL, 812, "south");
		String around = "plains, night, under open sky, " + WayHome.around(way);
		assertEquals("The Capitol is about 800 blocks to the south.", WayHome.fromAround(around));
		assertEquals("", WayHome.fromAround("plains, night"));
		String said = ScriptedBrain.answer(Persona.MICA, "Sam", "I'm lost which way is the nearest town", "", 1, 0, around);
		assertEquals("The Capitol is about 800 blocks to the south.", said);
		// Going home in the other sense is still a question about leaving.
		assertFalse(ScriptedBrain.answer(Persona.MICA, "Sam", "how do I go home", "", 1, 0, around).contains("Capitol"));
	}

	@Test
	void lostMeansThePlayerIsLostAndNotSomethingTheyLost() {
		for (String lost : List.of("I'm lost", "im lost", "I am lost", "we're lost", "I got lost", "lost", "help I'm so lost")) {
			assertTrue(ScriptedBrain.asksWay(" " + lost.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim() + " "), lost);
		}
		for (String thing : List.of("I lost my sword", "lost all my coins", "we lost the siege", "what happens to the items I lost", "my sword got lost")) {
			assertFalse(ScriptedBrain.asksWay(" " + thing.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim() + " "), thing);
		}
		WayHome.Way way = new WayHome.Way(WayHome.CAPITOL, 812, "south");
		String around = "plains, night, under open sky, " + WayHome.around(way);
		assertFalse(ScriptedBrain.answer(Persona.MICA, "Sam", "I lost my sword", "", 1, 0, around).contains("Capitol"));
	}

	@Test
	void everyLineIsFilledIn() {
		WayHome.Way way = new WayHome.Way(WayHome.CAPITOL, 500, "north-west");
		for (String line : WayHome.LOST_LINES) {
			String said = WayHome.line(line, "Sam", way);
			assertFalse(said.contains("{"), said);
			assertTrue(said.contains("about 500 blocks") || said.contains("About 500 blocks"), said);
		}
		for (String line : WayHome.WAY_LINES) {
			assertFalse(WayHome.line(line, "Sam", way).contains("{"), line);
		}
		assertTrue(WayHome.line(WayHome.LOST_LINES.getFirst(), "Sam", way).contains("The Capitol is"));
		assertFalse(Lines.fill(WayHome.HERE, "town", "Oakhold", "name", "Sam").contains("{"));
		assertFalse(Lines.fill(WayHome.NOWHERE, "name", "Sam").contains("{"));
	}
}
