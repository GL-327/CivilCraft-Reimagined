package com.civilcraft.items.pet;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PetFindsTest {
	@Test
	void magicFindScalesTheOdds() {
		assertEquals(1 / 40_000.0, PetFinds.chance(40_000, 0), 1e-12);
		assertEquals(1.5 / 40_000.0, PetFinds.chance(40_000, 50), 1e-12);
	}
}
