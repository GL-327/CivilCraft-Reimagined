package com.civilcraft.core.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class VerbTest {
	@Test
	void commonWordsHaveTheirKind() {
		assertEquals(Verb.START, Verb.of("start"));
		assertEquals(Verb.START, Verb.of("open"));
		assertEquals(Verb.START, Verb.of("run"));
		assertEquals(Verb.STOP, Verb.of("stop"));
		assertEquals(Verb.STOP, Verb.of("end"));
		assertEquals(Verb.LIST, Verb.of("list"));
		assertEquals(Verb.LIST, Verb.of("status"));
		assertEquals(Verb.SET, Verb.of("set"));
		assertEquals(Verb.GIVE, Verb.of("give"));
		assertEquals(Verb.GIVE, Verb.of("add"));
		assertEquals(Verb.TAKE, Verb.of("take"));
		assertEquals(Verb.REMOVE, Verb.of("remove"));
		assertEquals(Verb.REMOVE, Verb.of("clear"));
		assertEquals(Verb.REMOVE, Verb.of("reset"));
		assertEquals(Verb.SPAWN, Verb.of("spawn"));
		assertEquals(Verb.RELOAD, Verb.of("reload"));
		assertEquals(Verb.TEST, Verb.of("preview"));
		assertEquals(Verb.STRIKE, Verb.of("shock"));
	}

	@Test
	void capitalsDoNotMatter() {
		assertEquals(Verb.START, Verb.of("Start"));
		assertTrue(Verb.destructive("RESET"));
	}

	@Test
	void aWordMadeOfSeveralCountsAsTheFirstKnownOne() {
		assertEquals(Verb.STRIKE, Verb.of("kill_all"));
		assertEquals(Verb.REMOVE, Verb.of("force-reset"));
		assertEquals(Verb.LIST, Verb.of("listTowns"));
	}

	@Test
	void aWordThatStartsWithAKnownOneCountsAsIt() {
		assertEquals(Verb.SET, Verb.of("settier"));
		assertEquals(Verb.REMOVE, Verb.of("clearall"));
		// "settings" starts with "set" too. Only the icon is at stake, so that is close enough.
		assertEquals(Verb.SET, Verb.of("settings"));
	}

	@Test
	void veryShortWordsOnlyCountWhenTheyAreTheWholeWord() {
		assertEquals(Verb.START, Verb.of("on"));
		assertEquals(Verb.OTHER, Verb.of("online"));
	}

	@Test
	void unknownWordsAreOther() {
		assertEquals(Verb.OTHER, Verb.of("body"));
		assertEquals(Verb.OTHER, Verb.of("sunrise"));
		assertEquals(Verb.OTHER, Verb.of(""));
	}

	@Test
	void wordsThatEndOrRemoveAreDestructive() {
		for (String word : List.of("reset", "clear", "remove", "stop", "end", "wipe", "delete", "kill", "shock", "take", "close")) {
			assertTrue(Verb.destructive(word), word);
		}
	}

	@Test
	void ordinaryWordsAreNotDestructive() {
		for (String word : List.of("start", "list", "status", "set", "give", "add", "spawn", "reload", "preview", "leave", "place", "")) {
			assertFalse(Verb.destructive(word), word);
		}
	}

	@Test
	void destructiveLooksAtWholeWordsOnly() {
		assertFalse(Verb.destructive("bank"));
		assertFalse(Verb.destructive("ender"));
		assertFalse(Verb.destructive("settier"));
		assertFalse(Verb.destructive("all"));
		assertTrue(Verb.destructive("kill_all"));
		assertTrue(Verb.destructive("force-reset"));
		assertTrue(Verb.destructive("wipeData"));
		assertTrue(Verb.destructive("clearall"));
	}

	@Test
	void aLineIsDestructiveWhenAnyOfItsWordsIs() {
		assertTrue(Verb.destructive(List.of("cca", "nemesis", "clear")));
		assertTrue(Verb.destructive(List.of("cca", "tunnel", "end")));
		assertFalse(Verb.destructive(List.of("cca", "coins", "give")));
		assertFalse(Verb.destructive(List.of()));
	}
}
