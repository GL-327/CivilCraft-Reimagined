package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GrudgeTest {
	@Test
	void sheHoldsItForAWhileAndThenLetsGo() {
		long died = 1_000_000;
		assertTrue(Grudges.held(died, died));
		assertTrue(Grudges.held(died, died + Grudges.HELD_MILLIS - 1));
		assertFalse(Grudges.held(died, died + Grudges.HELD_MILLIS));
		// Never died, or a clock that went back: nothing to hold.
		assertFalse(Grudges.held(0, died));
		assertFalse(Grudges.held(died, died - 1));
	}

	@Test
	void sheKnowsItByTheNameSheWouldSay() {
		assertTrue(Grudges.matches("zombie", "Zombie"));
		assertTrue(Grudges.matches("gorrak the patient", "Gorrak the Patient"));
		assertTrue(Grudges.matches("Sam", " sam "));
		assertFalse(Grudges.matches("zombie", "zombie villager"));
		assertFalse(Grudges.matches("", ""));
	}

	@Test
	void everyLineNamesTheKillerAndThePlayer() {
		for (Grudges.Kind kind : Grudges.Kind.values()) {
			for (List<String> lines : List.of(Grudges.backLines(kind), Grudges.nearLines(kind))) {
				assertTrue(lines.size() >= 2, kind + " needs variants");
				for (int i = 0; i < lines.size(); i++) {
					String line = Grudges.line(lines, i, "Sam", "a zombie");
					assertFalse(line.contains("{"), line);
					assertTrue(line.toLowerCase().contains("a zombie"), line);
				}
			}
		}
	}

	@Test
	void aKillerAtTheStartOfALineGetsACapital() {
		assertEquals("A zombie did that to you. I'll be watching for the next one.", Grudges.line(Grudges.BACK_CREATURE, 1, "Sam", "a zombie"));
		assertEquals("A fall. Really, Sam? Let's never do that again.", Grudges.line(Grudges.BACK_CAUSE, 1, "Sam", "a fall"));
	}

	@Test
	void aGrudgeWaitsForQuietAndForItsOwnPause() {
		java.util.Map<Worry.Kind, Long> last = new java.util.EnumMap<>(Worry.Kind.class);
		assertTrue(Worry.quiet(1_000, last, Worry.QUIET_TICKS));
		last.put(Worry.Kind.BEHIND, 950L);
		assertFalse(Worry.quiet(1_000, last, Worry.QUIET_TICKS));
		assertTrue(Worry.quiet(950 + Worry.QUIET_TICKS, last, Worry.QUIET_TICKS));
		assertFalse(Worry.rested(1_000, 1_000 - Grudges.GAP_TICKS + 1, Grudges.GAP_TICKS));
	}

	@Test
	void sheKnowsANemesisByNameAndTheKillerByItsKind() {
		List<String> nemeses = List.of("Grothak the Hungry");
		assertEquals(new Grudges.Sighting(Grudges.Kind.NEMESIS, "Grothak the Hungry"), Grudges.sighting(true, "Grothak the Hungry", nemeses, ""));
		// A Nemesis is watched for after a death to a player too, when there is no creature grudge.
		assertEquals(Grudges.Kind.NEMESIS, Grudges.sighting(true, "grothak the hungry", nemeses, "").kind());
		assertEquals(Grudges.Kind.CREATURE, Grudges.sighting(false, "Zombie", nemeses, "zombie").kind());
		assertNull(Grudges.sighting(false, "Zombie", nemeses, ""));
		assertNull(Grudges.sighting(false, "Grothak the Hungry", nemeses, ""));
	}

	@Test
	void sheSpeaksOfEachDeathOnceAfterTheRestart() {
		long died = 1_000_000;
		assertTrue(Grudges.speaksOf(died, 0, died + 5_000, "a zombie"));
		// A restart in a copy records no new death: the one she spoke of is not told again.
		assertFalse(Grudges.speaksOf(died, died, died + 60_000, "a zombie"));
		assertFalse(Grudges.speaksOf(died, 0, died + Grudges.FRESH_MILLIS + 1, "a zombie"));
		assertFalse(Grudges.speaksOf(0, 0, 5_000, "a zombie"));
		assertFalse(Grudges.speaksOf(died, 0, died + 5_000, ""));
	}

	@Test
	void sheLooksAroundForAGrudgeEveryFewSeconds() {
		int looks = 0;
		for (long tick = 0; tick < 20L * 20; tick += 20) {
			looks += Worry.grudgeScan(tick) ? 1 : 0;
		}
		assertEquals(20 / Worry.GRUDGE_SCANS, looks);
	}
}
