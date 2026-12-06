package com.civilcraft.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

class TxtTest {
	private static Component part(Component text, int index) {
		return text.getSiblings().get(index);
	}

	@Test
	void plainTextIsOneNonItalicPart() {
		Component text = Txt.of("hello");
		assertEquals("hello", text.getString());
		assertEquals(Boolean.FALSE, text.getStyle().isItalic());
		assertEquals(1, text.getSiblings().size());
	}

	@Test
	void colourAndStyleCodes() {
		Component text = Txt.of("&aGreen &lBold&r plain");
		List<Component> parts = text.getSiblings();
		assertEquals(3, parts.size());
		assertEquals("Green ", parts.get(0).getString());
		assertEquals(TextColor.fromRgb(0x55FF55), parts.get(0).getStyle().getColor());
		assertFalse(parts.get(0).getStyle().isBold());
		assertEquals("Bold", parts.get(1).getString());
		assertTrue(parts.get(1).getStyle().isBold());
		assertEquals(TextColor.fromRgb(0x55FF55), parts.get(1).getStyle().getColor());
		assertEquals(" plain", parts.get(2).getString());
		assertEquals(null, parts.get(2).getStyle().getColor());
		assertFalse(parts.get(2).getStyle().isBold());
		assertEquals(Boolean.FALSE, parts.get(2).getStyle().isItalic());
	}

	@Test
	void colourClearsEarlierFormats() {
		Component text = Txt.of("&lBold&cRed");
		assertTrue(part(text, 0).getStyle().isBold());
		assertFalse(part(text, 1).getStyle().isBold());
	}

	@Test
	void hexColour() {
		Component text = Txt.of("&#ff8800Orange");
		assertEquals("Orange", text.getString());
		assertEquals(TextColor.fromRgb(0xFF8800), part(text, 0).getStyle().getColor());
	}

	@Test
	void unknownCodesStayAsText() {
		assertEquals("Fish & chips &z &#12 end", Txt.of("Fish & chips &z &#12 end").getString());
		assertEquals("trailing &", Txt.of("trailing &").getString());
	}

	@Test
	void gradientEndsOnTheGivenColours() {
		Component text = Txt.gradient("abc", 0xFF0000, 0x0000FF);
		assertEquals("abc", text.getString());
		assertEquals(TextColor.fromRgb(0xFF0000), part(text, 0).getStyle().getColor());
		assertEquals(TextColor.fromRgb(0x800080), part(text, 1).getStyle().getColor());
		assertEquals(TextColor.fromRgb(0x0000FF), part(text, 2).getStyle().getColor());
	}

	@Test
	void numbers() {
		assertEquals("12,500", Txt.num(12500));
		assertEquals("0", Txt.num(0));
		assertEquals("1,234,567", Txt.num(1234567.4));
		assertEquals("2.5", Txt.num(2.5));
		assertEquals("-3", Txt.num(-3));
	}

	@Test
	void compactNumbers() {
		assertEquals("999", Txt.compact(999));
		assertEquals("1k", Txt.compact(1000));
		assertEquals("12.5k", Txt.compact(12500));
		assertEquals("1.2M", Txt.compact(1_234_567));
		assertEquals("1M", Txt.compact(999_960));
		assertEquals("3B", Txt.compact(3_000_000_000.0));
		assertEquals("1.5T", Txt.compact(1.5e12));
		assertEquals("-2.5k", Txt.compact(-2500));
	}

	@Test
	void durations() {
		assertEquals("0s", Txt.time(0));
		assertEquals("45s", Txt.time(45));
		assertEquals("5m 30s", Txt.time(330));
		assertEquals("2m", Txt.time(120));
		assertEquals("2h 5m", Txt.time(2 * 3600 + 5 * 60 + 40));
		assertEquals("1d 3h", Txt.time(86400 + 3 * 3600));
		assertEquals("0s", Txt.time(-5));
	}

	@Test
	void romanNumerals() {
		assertEquals("I", Txt.roman(1));
		assertEquals("IV", Txt.roman(4));
		assertEquals("IX", Txt.roman(9));
		assertEquals("XLII", Txt.roman(42));
		assertEquals("MCMXCIV", Txt.roman(1994));
		assertEquals("0", Txt.roman(0));
	}

	@Test
	void barSplitsByFraction() {
		Component bar = Txt.bar(0.5, 10, 0x00FF00, 0x333333);
		assertEquals("||||||||||", bar.getString());
		assertEquals(5, part(bar, 0).getString().length());
		assertEquals(5, part(bar, 1).getString().length());
		assertEquals(10, Txt.bar(2.0, 10, 0, 0).getSiblings().get(0).getString().length());
		assertEquals(0, Txt.bar(-1.0, 10, 0, 0).getSiblings().get(0).getString().length());
	}
}
