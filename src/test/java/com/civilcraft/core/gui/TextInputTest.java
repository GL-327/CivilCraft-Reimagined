package com.civilcraft.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class TextInputTest {
	private static OptionalLong parse(String text) {
		return TextInput.parseAmount(text);
	}

	@Test
	void plainAndSeparated() {
		assertEquals(1500, parse("1500").getAsLong());
		assertEquals(1500, parse(" 1,500 ").getAsLong());
		assertEquals(0, parse("0").getAsLong());
	}

	@Test
	void suffixes() {
		assertEquals(1500, parse("1.5k").getAsLong());
		assertEquals(2_000_000, parse("2m").getAsLong());
		assertEquals(2_000_000, parse("2M").getAsLong());
		assertEquals(3_500_000_000L, parse("3.5b").getAsLong());
		assertEquals(1_000_000_000_000L, parse("1t").getAsLong());
	}

	@Test
	void fractionsRoundDown() {
		assertEquals(1, parse("1.9").getAsLong());
		assertEquals(1234, parse("1.2345k").getAsLong());
	}

	@Test
	void invalidInput() {
		assertTrue(parse("").isEmpty());
		assertTrue(parse("abc").isEmpty());
		assertTrue(parse("k").isEmpty());
		assertTrue(parse("-5").isEmpty());
		assertTrue(parse("1.2.3").isEmpty());
		assertTrue(parse("99999999999999999999").isEmpty());
	}

	@Test
	void nothingAboveAFullPurse() {
		assertEquals(10_000_000_000_000L, parse("10t").getAsLong());
		assertTrue(parse("10000000000001").isEmpty());
		assertTrue(parse("281474976710656").isEmpty());
	}
}
