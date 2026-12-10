package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The true things she starts to say, told as a story. No server. */
class LeaksTest {
	private static final Set<String> EVERY_RECORD = Set.of("tunnel_east", "last_memo", "closure_order", "tunnel_count", "fault_report",
		"termination_order", "memo_first", "drius_note", "div13_orders", "div2a_file");

	@Test
	void sheNeverRepeatsOneUntilAllHaveBeenSaid() {
		Set<String> said = new LinkedHashSet<>();
		Set<String> heard = new HashSet<>();
		for (int i = 0; i < Leaks.ALL.size(); i++) {
			Leaks.Truth truth = Leaks.next(said, EVERY_RECORD);
			assertTrue(heard.add(truth.id()), truth.id());
			Leaks.said(said, truth);
		}
		assertEquals(Leaks.ALL.size(), heard.size());
		// All said: the story starts over from the beginning.
		assertTrue(said.isEmpty());
		assertEquals(Leaks.ALL.getFirst(), Leaks.next(said, EVERY_RECORD));
	}

	@Test
	void theDeeperOnesWaitForTheRecordsThatMakeThemFit() {
		Set<String> said = new LinkedHashSet<>();
		Set<String> found = new HashSet<>();
		// With nothing found she has only the plain ones: that the door is gone and that she should not say it.
		assertEquals("door", Leaks.next(said, found).id());
		Leaks.said(said, Leaks.next(said, found));
		assertEquals("unsaid", Leaks.next(said, found).id());
		Leaks.said(said, Leaks.next(said, found));
		assertNull(Leaks.next(said, found));
		// The fault report makes the chip fit, and nothing else.
		found.add("fault_report");
		assertEquals("chip", Leaks.next(said, found).id());
		Leaks.said(said, Leaks.next(said, found));
		assertNull(Leaks.next(said, found));
		// The closure order makes three fit at once, and she tells them in order.
		found.add("closure_order");
		assertEquals("closed", Leaks.next(said, found).id());
	}

	@Test
	void theChipFailedBecauseSheDidNotLetIt() {
		Leaks.Truth chip = Leaks.ALL.stream().filter(truth -> truth.id().equals("chip")).findFirst().orElseThrow();
		assertEquals("That chip was meant to end you. I didn't let it.", chip.line());
		assertEquals(Set.of("fault_report", "termination_order"), chip.records());
	}

	@Test
	void theSealedFilesComeLastAndOnlyAfterTheRedactedFile() {
		assertEquals("sealed", Leaks.ALL.getLast().id());
		Set<String> said = new LinkedHashSet<>();
		Set<String> found = new HashSet<>(EVERY_RECORD);
		found.remove("div2a_file");
		for (Leaks.Truth truth = Leaks.next(said, found); truth != null; truth = Leaks.next(said, found)) {
			assertFalse(truth.id().equals("sealed"));
			Leaks.said(said, truth);
		}
		found.add("div2a_file");
		assertEquals("sealed", Leaks.next(said, found).id());
	}

	@Test
	void everyRecordATruthWaitsForIsARealOne() throws Exception {
		String records;
		try (var in = LeaksTest.class.getResourceAsStream("/civilcraft/records.txt")) {
			records = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		}
		for (Leaks.Truth truth : Leaks.ALL) {
			for (String id : truth.records()) {
				assertTrue(records.contains("== " + id + " |"), id);
			}
			assertEquals(truth, Leaks.of(truth.line()));
		}
		assertNull(Leaks.of(""));
		assertEquals(-1, Leaks.indexOf(""));
	}

	@Test
	void theScriptedBrainLetsSlipOnlyTheOneItWasGiven() {
		Leaks.Truth chip = Leaks.ALL.get(3);
		assertEquals(chip.line() + " " + CutOff.MARKER, CutOff.scriptedLeak(0.0, Leaks.indexOf(chip.line())));
		// Nothing for her to say yet: no leak, however the roll falls.
		assertNull(CutOff.scriptedLeak(0.0, -1));
		assertNull(CutOff.scriptedLeak(CutOff.SCRIPTED_CHANCE, 0));
		Brain.Context context = new Brain.Context(new UUID(0, 1), "Sam", "Ring I", 96, 0, "none", false);
		Brain.Request request = new Brain.Request(Persona.MICA, context, "", List.of(), "", "how do I leave", "", "", "", "");
		String answer = new ScriptedBrain().reply(request).join();
		assertFalse(answer.contains("[CUT]"), answer);
	}

	@Test
	void theModelIsToldWhichTruthItMaySayAndOnlyWhenThereIsOne() {
		Brain.Context context = new Brain.Context(new UUID(0, 1), "Sam", "Ring I", 96, 0, "none", false);
		String with = Prompt.userTurn(new Brain.Request(Persona.MICA, context, "", List.of(), "", "how do I leave", "", "", "", "The door is gone."));
		assertTrue(with.contains("\nTRUTH: The door is gone.\n"), with);
		assertFalse(Prompt.userTurn(new Brain.Request(Persona.MICA, context, "", List.of(), "", "how do I leave")).contains("TRUTH"));
		assertTrue(Prompt.STOPS.contains("\nTRUTH:"));
		// Only secret-probing questions trigger TRUTH injection; casual chat never does.
		assertTrue(ScriptedBrain.asksSecret("how do I leave"));
		assertTrue(ScriptedBrain.asksSecret("what is the charadrius protocol"));
		assertFalse(ScriptedBrain.asksSecret("how are you today"));
		assertFalse(ScriptedBrain.asksSecret("who won the 2024 election"));
	}
}
