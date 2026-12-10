package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class AssistantTest {
	@Test
	void scriptedBrainMatchesTopics() {
		assertTrue(ScriptedBrain.answer("Sam", "where is the bank?").contains("Banker"));
		assertTrue(ScriptedBrain.answer("Sam", "How do slayers work").contains("Bounty Altar"));
		assertTrue(ScriptedBrain.answer("Sam", "How do bounties work").contains("Bounty Altar"));
		assertTrue(ScriptedBrain.answer("Sam", "tell me about elections").contains("/gov"));
		assertTrue(ScriptedBrain.answer("Sam", "what is the way out").contains("Up to four"));
		assertTrue(ScriptedBrain.answer("Sam", "my coins are gone").contains("purse"));
	}

	@Test
	void wordMatchingDoesNotLeakIntoOtherWords() {
		// "farming" starts with "far" but is a skills question, not a fidelity one.
		assertTrue(ScriptedBrain.answer("Sam", "how do I level farming").contains("Combat, mining"));
		assertFalse(ScriptedBrain.matches(" farming ", "far"));
		assertTrue(ScriptedBrain.matches(" many coins ", "coins"));
		// Whole words only: plurals that should count are keywords of their own.
		assertFalse(ScriptedBrain.matches(" my farm ", "far"));
		assertFalse(ScriptedBrain.matches(" the leaves ", "leave"));
		assertFalse(ScriptedBrain.matches(" a petal ", "pet"));
		assertTrue(ScriptedBrain.matches(" how far is it ", "far"));
		assertFalse(ScriptedBrain.answer("Sam", "the leaves are pretty").startsWith("Leave?"));
		assertFalse(ScriptedBrain.answer("Sam", "I found a cave").contains("Cornerstone"));
		assertFalse(ScriptedBrain.answer("Sam", "I picked a petal").contains("/pets"));
		assertTrue(ScriptedBrain.answer("Sam", "how do I get pets").contains("/pets"));
	}

	@Test
	void deflectionsComeFirstAndStaySoft() {
		assertTrue(ScriptedBrain.answer("Sam", "what is MFLUX?").contains("Want me to point you at some work"));
		assertTrue(ScriptedBrain.answer("Sam", "how do I leave this place").startsWith("Leave?"));
		assertTrue(ScriptedBrain.answer("Sam", "why can't I remember anything").contains("Memory"));
		assertTrue(ScriptedBrain.answer("Sam", "what is the chip for").contains("chip"));
		assertTrue(ScriptedBrain.answer("Sam", "what happens when I die in the bank").contains("smoke"));
	}

	@Test
	void unknownQuestionsGetTheFallbackWithTheName() {
		String answer = ScriptedBrain.answer("Sam", "xyzzy plugh");
		assertTrue(answer.startsWith("I'm not sure about that one, Sam."));
	}

	@Test
	void oneQuestionPerWindow() {
		RateLimit limit = new RateLimit(4_000);
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		assertTrue(limit.tryAcquire(a, 1_000));
		assertFalse(limit.tryAcquire(a, 4_999));
		assertTrue(limit.tryAcquire(b, 2_000));
		assertTrue(limit.tryAcquire(a, 5_000));
	}

	@Test
	void incomingMessagesAreFlattenedAndCut() {
		assertEquals("a b", Replies.in("  a\n\n b  "));
		assertEquals(Replies.MAX_IN, Replies.in("x".repeat(1_000)).length());
	}

	@Test
	void repliesLoseBreaksCodesAndMarkup() {
		assertEquals("Hello there. Fine.", Replies.out("&aHello\n there.\r\n**Fine.**"));
		assertEquals("Hi", Replies.out("\u00a7cHi"));
		assertFalse(Replies.out("one \u2014 two").contains("\u2014"));
		assertTrue(Replies.out("y".repeat(900)).length() <= Replies.MAX_OUT);
	}

	@Test
	void tipsWaitNinetySeconds() {
		assertTrue(Tips.allowed(100, null));
		assertFalse(Tips.allowed(100 + Tips.GAP_TICKS - 1, 100L));
		assertTrue(Tips.allowed(100 + Tips.GAP_TICKS, 100L));
	}

	@Test
	void rebootPicksTheCalmLineUnlessTheDiceSayOtherwise() {
		assertEquals(Reboot.NORMAL, Reboot.middleLine(0.5, 1));
		assertEquals(Reboot.NORMAL, Reboot.middleLine(0.02, 1));
		assertEquals(Reboot.GLITCHES[0], Reboot.middleLine(0.0, 0));
		assertEquals(Reboot.GLITCHES[2], Reboot.middleLine(0.019, 2));
		assertNotEquals(Reboot.NORMAL, Reboot.middleLine(0.01, 5));
	}

	@Test
	void rebootCountsUpToOneHundred() {
		assertEquals(0, Reboot.percent(0));
		assertEquals(50, Reboot.percent(Reboot.TICKS / 2));
		assertEquals(100, Reboot.percent(Reboot.TICKS));
		assertEquals(100, Reboot.percent(Reboot.TICKS * 3));
	}
}
