package com.civilcraft.core.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.admin.Groups.Group;
import com.civilcraft.core.admin.Groups.Section;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GroupsTest {
	/** The first words under /cca when the hub was written. */
	private static final List<String> WORDS = List.of("ai", "reload", "drius", "underground", "coins", "ledger", "economy", "market", "give",
		"boss", "crisis", "politics", "records", "caravan", "siege", "settlement", "war", "skills", "slayer", "event", "capitol", "miscopy",
		"nemesis", "rift", "season", "station", "tunnel", "vfx");

	@Test
	void everyKnownGroupHasASectionOfItsOwn() {
		for (String word : WORDS) {
			Group group = Groups.of(word);
			assertNotEquals(Section.OTHER, group.section(), word);
			assertFalse(group.title().isBlank(), word);
			assertFalse(group.about().isBlank(), word);
		}
	}

	@Test
	void groupsAreFiledWhereAnAdminLooksForThem() {
		assertEquals(Section.ECONOMY, Groups.of("coins").section());
		assertEquals(Section.ECONOMY, Groups.of("market").section());
		assertEquals(Section.POLITICS, Groups.of("settlement").section());
		assertEquals(Section.POLITICS, Groups.of("war").section());
		assertEquals(Section.WORLD, Groups.of("rift").section());
		assertEquals(Section.WORLD, Groups.of("tunnel").section());
		assertEquals(Section.PLAYERS, Groups.of("skills").section());
		assertEquals(Section.PLAYERS, Groups.of("give").section());
		assertEquals(Section.SYSTEM, Groups.of("reload").section());
		assertEquals(Section.SYSTEM, Groups.of("ai").section());
	}

	@Test
	void aNewCommandGoesUnderOtherByItsOwnName() {
		Group group = Groups.of("weather");
		assertEquals(Section.OTHER, group.section());
		assertEquals("Weather", group.title());
		assertEquals("Commands under /cca weather", group.about());
	}

	@Test
	void everyKnownGroupHasItsOwnPlace() {
		Set<Integer> places = new HashSet<>();
		for (String word : WORDS) {
			assertTrue(places.add(Groups.of(word).order()), word + " shares its place with another group");
			assertTrue(Groups.of(word).order() < Groups.of("weather").order(), word + " comes after an unlisted group");
		}
	}

	@Test
	void everySectionHasANameAndALine() {
		for (Section section : Section.values()) {
			assertFalse(section.title().isBlank(), section.name());
			assertFalse(section.about().isBlank(), section.name());
		}
	}
}
