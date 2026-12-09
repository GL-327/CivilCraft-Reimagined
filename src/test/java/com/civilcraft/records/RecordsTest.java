package com.civilcraft.records;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecordsTest {
	private static final String FILE = """
		== a | MEMO | First Memo | join
		Line one.
		Line two.

		--
		After the break.
		== b | SPECIMEN | Hidden File | ring:2 | hidden
		Body.
		== c | SYSTEM | Another | ring:2
		Text.
		""";

	@Test
	void parsesHeadersAndBodies() {
		Catalog catalog = Catalog.parse(FILE);
		assertEquals(3, catalog.all().size());
		Doc a = catalog.get("a");
		assertEquals(Doc.Kind.MEMO, a.kind());
		assertEquals("First Memo", a.title());
		assertEquals("join", a.source());
		assertFalse(a.hidden());
		assertEquals(List.of("Line one.", "Line two.", "", "--", "After the break."), a.body());
		assertTrue(catalog.get("b").hidden());
		assertEquals(2, catalog.countable());
	}

	@Test
	void rejectsBadHeaders() {
		assertThrows(IllegalArgumentException.class, () -> Catalog.parse("== a | NOPE | T | join\nx"));
		assertThrows(IllegalArgumentException.class, () -> Catalog.parse("== a | MEMO | T\nx"));
		assertThrows(IllegalArgumentException.class, () -> Catalog.parse("== a | MEMO | T | join | secret\nx"));
		assertThrows(IllegalArgumentException.class, () -> Catalog.parse("stray\n== a | MEMO | T | join\nx"));
		assertThrows(IllegalArgumentException.class, () -> Catalog.parse("== a | MEMO | T | join\nx\n== a | MEMO | U | join\ny"));
	}

	@Test
	void shippedFileParsesAndUsesKnownSources() throws IOException {
		try (var in = RecordsTest.class.getResourceAsStream("/civilcraft/records.txt")) {
			Catalog catalog = Catalog.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			assertFalse(catalog.all().isEmpty());
			catalog.sources().forEach(source -> assertTrue(Records.knownSource(source), source));
		}
	}

	@Test
	void theDesignBriefAndTheRedactedFileAreInTheShippedFile() throws IOException {
		try (var in = RecordsTest.class.getResourceAsStream("/civilcraft/records.txt")) {
			Catalog catalog = Catalog.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			Doc brief = catalog.get("mica_brief");
			assertNotNull(brief);
			assertEquals("death:5", brief.source());
			assertFalse(brief.hidden());
			Doc sealed = catalog.get("div2a_file");
			assertNotNull(sealed);
			assertEquals(Doc.Kind.SYSTEM, sealed.kind());
			assertEquals("corpse", sealed.source());
			assertTrue(sealed.hidden());
			assertTrue(sealed.body().contains("Site assistant access: refused."));
			// Everything about the two Divisions themselves is blacked out.
			sealed.body().stream().filter(line -> line.contains(": ") && !line.startsWith("Site assistant"))
				.forEach(line -> assertTrue(line.endsWith("[REDACTED]"), line));
		}
	}

	@Test
	void theTunnelWasShutAndTheSealWentUnmaintained() throws IOException {
		try (var in = RecordsTest.class.getResourceAsStream("/civilcraft/records.txt")) {
			Catalog catalog = Catalog.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			String closure = String.join("\n", catalog.get("closure_order").body());
			assertTrue(closure.contains("The origin tunnel is to be shut today."), closure);
			assertFalse(closure.contains("destroyed"), closure);
			Doc seal = catalog.get("seal_log");
			assertNotNull(seal);
			assertEquals("monument_night", seal.source());
			assertTrue(seal.hidden());
			assertTrue(seal.body().contains("Seal status: no reading."));
			// The note gives the reason he went into the implants, not the reason he was made.
			String note = String.join("\n", catalog.get("drius_note").body());
			assertTrue(note.contains("the reason for putting DRIUS in the implants"), note);
		}
	}

	@Test
	void pagesStartWithTheTitleAndStayUnderTheLimit() {
		String words = ("alpha beta gamma delta ").repeat(60).strip();
		List<String> pages = Pages.split("Title", List.of(words));
		assertTrue(pages.size() > 1);
		assertTrue(pages.getFirst().startsWith("Title\n"));
		for (String page : pages) {
			assertTrue(page.length() <= Pages.LIMIT, page.length() + "");
		}
		List<String> broken = pages.subList(1, pages.size());
		for (String page : broken) {
			assertTrue(page.startsWith("alpha") || page.startsWith("beta") || page.startsWith("gamma") || page.startsWith("delta"));
			assertFalse(page.endsWith(" "));
		}
		String rebuilt = String.join(" ", pages).replace("Title\n", "").replace("\n", " ").replaceAll(" +", " ").strip();
		assertEquals(words, rebuilt);
	}

	@Test
	void breakLinesForceANewPage() {
		List<String> pages = Pages.split("T", List.of("one", "--", "two", "--", "--", "three"));
		assertEquals(List.of("T\n\none", "two", "three"), pages);
	}

	@Test
	void aWordLongerThanAPageIsCut() {
		List<String> pages = Pages.split("T", List.of("x".repeat(500)));
		assertTrue(pages.size() >= 2);
		pages.forEach(page -> assertTrue(page.length() <= Pages.LIMIT));
	}

	@Test
	void pickNeverRepeatsAPage() {
		Catalog catalog = Catalog.parse(FILE);
		Set<String> found = new HashSet<>();
		Random random = new Random(7);
		Doc first = catalog.pick("ring:2", found, random);
		assertNotNull(first);
		found.add(first.id());
		Doc second = catalog.pick("ring:2", found, random);
		assertNotNull(second);
		assertFalse(second.id().equals(first.id()));
		found.add(second.id());
		assertNull(catalog.pick("ring:2", found, random));
	}

	@Test
	void pickOnlyReturnsRecordsOfThatSource() {
		Catalog catalog = Catalog.parse(FILE);
		assertEquals("a", catalog.pick("join", Set.of(), new Random(1)).id());
		assertNull(catalog.pick("vote", Set.of(), new Random(1)));
		assertNull(catalog.pick("join", Set.of("a"), new Random(1)));
	}

	@Test
	void sourceNamesAreRecognised() {
		for (String source : List.of("join", "ring:1", "ring:4", "slayer:zombie", "worldboss:stone_colossus", "skill:fishing", "death:3", "far_return", "monument_night")) {
			assertTrue(Records.knownSource(source), source);
		}
		for (String source : List.of("ring:5", "skill:cooking", "wat", "death:x")) {
			assertFalse(Records.knownSource(source), source);
		}
	}
}
