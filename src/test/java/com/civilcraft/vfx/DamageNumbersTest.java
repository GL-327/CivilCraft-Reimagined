package com.civilcraft.vfx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DamageNumbersTest {
	@Test
	void formatsWithThousandsSeparators() {
		assertEquals("0", DamageNumbers.format(0));
		assertEquals("999", DamageNumbers.format(999));
		assertEquals("1,000", DamageNumbers.format(1000));
		assertEquals("12,500", DamageNumbers.format(12_500));
		assertEquals("1,234,567", DamageNumbers.format(1_234_567));
		assertEquals("-1,200", DamageNumbers.format(-1200));
	}
}
