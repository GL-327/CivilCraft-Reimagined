package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class VoicedTest {
	@Test
	void herOwnWordsAreUsedWhenTheyKeepWhatMustStay() {
		String line = "Ooh, paperwork. \"Test report: Mk.VI\". I've put it in /records for you.";
		String hers = "[happy] New paperwork! \"Test report: Mk.VI\" is waiting in /records.";
		assertEquals("New paperwork! \"Test report: Mk.VI\" is waiting in /records.", Voiced.kept(line, hers));
	}

	@Test
	void theLineIsSaidAsWrittenWhenTheModelDropsACommandOrATitle() {
		String line = "Ooh, paperwork. \"Test report: Mk.VI\". I've put it in /records for you.";
		assertEquals(line, Voiced.kept(line, "I filed your report for you!"));
		assertEquals(line, Voiced.kept(line, "\"Test report: Mk.VI\" is in your records."));
	}

	@Test
	void theLineIsSaidAsWrittenWhenTheModelRamblesOrSaysNothing() {
		String line = "Rain. Lovely.";
		assertEquals(line, Voiced.kept(line, ""));
		assertEquals(line, Voiced.kept(line, "word ".repeat(60)));
	}

	@Test
	void numbersMustSurvive() {
		String line = "My charge is at 15 now.";
		assertEquals(line, Voiced.kept(line, "I'm running low."));
		assertEquals("Only 15 left in me.", Voiced.kept(line, "Only 15 left in me."));
	}

	@Test
	void rememberTagsComeOffAndHoldTheFacts() {
		Replies.Remembered kept = Replies.remembered("[smile] Nice to meet you, Sam! [remember: their name is Sam]");
		assertEquals("[smile] Nice to meet you, Sam!", kept.text());
		assertEquals(List.of("their name is Sam"), kept.facts());
		assertTrue(Replies.remembered("No tag here.").facts().isEmpty());
	}

	@Test
	void aLineToRewordGetsItsOwnShortPrompt() {
		String body = EndpointBrain.rephraseBody("Rain. Lovely.", "M.I.C.A", "", "m", false);
		assertTrue(body.contains("Rewrite it in your own voice"));
		assertTrue(body.contains("Rain. Lovely.\\n/no_think"), "the newline as JSON writes it");
		assertFalse(body.contains("Your personality"));
		assertTrue(EndpointBrain.rephraseBody("x", "M.I.C.A", "shy", "m", true).contains("Your personality: shy"));
	}

	@Test
	void withoutThinkingTheEndpointIsToldBothWays() {
		Brain.Context context = new Brain.Context(java.util.UUID.randomUUID(), "Sam", "the overworld", 100, 0, "none", false);
		Brain.Request request = new Brain.Request(Persona.MICA, context, "", List.of(), "", "hi", "", "", "", "");
		String quiet = EndpointBrain.body(request, "m", false);
		assertTrue(quiet.contains("/no_think"));
		assertTrue(quiet.contains("\"think\":false"));
		String normal = EndpointBrain.body(request, "m");
		assertFalse(normal.contains("/no_think"));
		assertFalse(normal.contains("\"think\""));
	}
}
