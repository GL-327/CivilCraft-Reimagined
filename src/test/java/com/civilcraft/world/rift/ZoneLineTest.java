package com.civilcraft.world.rift;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.hud.ResearchLines;
import com.civilcraft.mobs.Danger;
import org.junit.jupiter.api.Test;

class ZoneLineTest {
	/** The line used to be cut off before the number it is there for. */
	@Test
	void everyRingFitsTheSidebar() {
		for (Danger.Ring ring : Danger.RINGS) {
			String line = Rifts.zoneLine(ring.name(), 100);
			assertTrue(ResearchLines.visible(line) <= ResearchLines.MAX_WIDTH, line);
		}
	}
}
