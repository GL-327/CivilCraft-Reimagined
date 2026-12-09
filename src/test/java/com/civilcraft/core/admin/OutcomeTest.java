package com.civilcraft.core.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OutcomeTest {
	@Test
	void theCommandComesFirstThenWhatItSaid() {
		Outcome outcome = new Outcome("cca coins give GL327 500", true, List.of("Gave 500 coins to GL327."));
		assertEquals(List.of("&8/cca coins give GL327 500", "", "&fGave 500 coins to GL327."), outcome.lore());
	}

	@Test
	void aFailureIsRed() {
		Outcome outcome = new Outcome("cca crisis start nothing", false, List.of("Unknown crisis. Try /cca crisis list."));
		assertEquals(List.of("&8/cca crisis start nothing", "", "&cUnknown crisis. Try /cca crisis list."), outcome.lore());
	}

	@Test
	void aCommandThatSaidNothingPointsAtChat() {
		assertEquals(List.of("&8/cca drius body", "", "&7It ran and said nothing here. Look in chat."), new Outcome("cca drius body", true, List.of()).lore());
		assertEquals(List.of("&8/cca drius body", "", "&cIt did not go through. Look in chat."), new Outcome("cca drius body", false, List.of()).lore());
	}

	@Test
	void longLinesAreBroken() {
		Outcome outcome = new Outcome("cca economy", true, List.of("Money supply: 1,250,000 (players 1,000,000, treasuries 250,000)"));
		assertEquals(List.of("&8/cca economy", "", "&fMoney supply: 1,250,000 (players 1,000,000,", "&ftreasuries 250,000)"), outcome.lore());
	}

	@Test
	void aMessageOfSeveralLinesKeepsThem() {
		Outcome outcome = new Outcome("cca market status", true, List.of("Traders: 12\nOpen orders: 40"));
		assertEquals(List.of("&8/cca market status", "", "&fTraders: 12", "&fOpen orders: 40"), outcome.lore());
	}

	@Test
	void onlyTheFirstLinesAreShown() {
		List<String> said = new ArrayList<>();
		for (int i = 1; i <= 11; i++) {
			said.add("Settlement " + i);
		}
		List<String> lore = new Outcome("cca settlement list", true, said).lore();
		assertEquals(11, lore.size());
		assertEquals("&fSettlement 8", lore.get(9));
		assertEquals("&83 more in chat", lore.get(10));
	}

	@Test
	void anAmpersandInAReplyIsNotAColour() {
		List<String> lore = new Outcome("cca give GL327 salt", true, List.of("Gave Salt &cPepper")).lore();
		assertEquals("&fGave Salt &\u200ccPepper", lore.get(2));
		assertTrue(lore.get(0).startsWith("&8/cca give"));
	}
}
