package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class DropChimeTest {
	@Test
	void aPlayerRingsAtMostOnceASecond() {
		assertTrue(DropChime.ready(null, 100));
		assertFalse(DropChime.ready(100L, 119));
		assertTrue(DropChime.ready(100L, 120));
	}
}
