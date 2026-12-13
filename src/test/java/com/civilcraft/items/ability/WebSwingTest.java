package com.civilcraft.items.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class WebSwingTest {
	@Test
	void aSlackLineLeavesThePlayerAlone() {
		assertNull(WebSwing.taut(new Vec3(1, 0, 0), new Vec3(0, 5, 0), 6, 0.1, new Vec3(1, 0, 0)));
	}

	@Test
	void aTautLineStopsAFallAndPullsThePlayerIn() {
		// The anchor is 10 above on a line 8 long, and the player falls at half a block a tick.
		Vec3 next = WebSwing.taut(new Vec3(0, -0.5, 0), new Vec3(0, 10, 0), 8, 0.1, new Vec3(0, 1, 0));
		assertEquals(0.2, next.y, 1e-9);
		assertEquals(0, next.x, 1e-9);
	}

	@Test
	void speedAcrossTheLineIsKeptAndLookingAcrossItAddsToIt() {
		Vec3 next = WebSwing.taut(new Vec3(0.6, 0, 0), new Vec3(0, 10, 0), 9.5, 0.1, new Vec3(1, 0, 0));
		assertEquals(0.635, next.x, 1e-9);
		assertEquals(0.05, next.y, 1e-9);
	}

	@Test
	void theLineNeverSendsMoreThanItsTopSpeed() {
		Vec3 next = WebSwing.taut(new Vec3(5, 0, 0), new Vec3(0, 10, 0), 2.5, 0.1, new Vec3(1, 0, 0));
		assertTrue(next.length() <= 1.9 + 1e-9);
	}
}