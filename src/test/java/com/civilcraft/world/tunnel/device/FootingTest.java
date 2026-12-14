package com.civilcraft.world.tunnel.device;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FootingTest {
	@Test
	void openDryGroundIsFine() {
		assertTrue(Footing.ok(true, true, true, false, false, 70, -64, 320));
	}

	@Test
	void anythingWrongRefuses() {
		assertFalse(Footing.ok(false, true, true, false, false, 70, -64, 320));
		assertFalse(Footing.ok(true, false, true, false, false, 70, -64, 320));
		assertFalse(Footing.ok(true, true, false, false, false, 70, -64, 320));
		assertFalse(Footing.ok(true, true, true, true, false, 70, -64, 320));
		assertFalse(Footing.ok(true, true, true, false, true, 70, -64, 320));
	}

	@Test
	void theVoidAndTheCeilingRefuse() {
		assertFalse(Footing.ok(true, true, true, false, false, -64, -64, 320));
		assertFalse(Footing.ok(true, true, true, false, false, -63, -64, 320));
		assertTrue(Footing.ok(true, true, true, false, false, -62, -64, 320));
		assertFalse(Footing.ok(true, true, true, false, false, 318, -64, 320));
	}
}
