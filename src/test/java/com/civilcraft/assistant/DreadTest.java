package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.tunnel.Tunnel;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Her unease about a player deep in the copies or where fidelity is low. No server. */
class DreadTest {
	@Test
	void theDepthIsReadFromTheCopysName() {
		assertEquals(0, Dread.depth("overworld"));
		assertEquals(1, Dread.depth("copy_1"));
		assertEquals(Tunnel.DEPTHS, Dread.depth("copy_" + Tunnel.DEPTHS));
		assertEquals(0, Dread.depth("copy_x"));
	}

	@Test
	void sheGrowsUneasierTheDeeperAndTheLooserItGets() {
		// At home, and where things still hold, nothing troubles her.
		assertEquals(0, Dread.level(0, 100));
		assertEquals(0, Dread.level(0, Dread.UNEASY_BELOW));
		assertTrue(Dread.level(0, 74) > 0);
		assertTrue(Dread.level(0, 52) > Dread.level(0, 74));
		assertEquals(1, Dread.level(0, Dread.LOWEST_FIDELITY));
		assertTrue(Dread.level(2, 100) > Dread.level(1, 100));
		assertEquals(1, Dread.level(Tunnel.DEPTHS, 100));
		// The worse of the two counts.
		assertEquals(Dread.level(0, 52), Dread.level(1, 52), 1e-9);
	}

	@Test
	void sheSaysSoOnlyNowAndThenAndFlickersRarely() {
		assertFalse(Dread.due(0, 0, null, 0));
		assertTrue(Dread.due(1, 0, null, 0));
		assertFalse(Dread.due(1, 0, null, Dread.ODDS));
		// Half as uneasy, half as likely.
		assertFalse(Dread.due(0.5, 0, null, Dread.ODDS / 2));
		assertFalse(Dread.due(1, Dread.GAP_TICKS - 1, 0L, 0));
		assertTrue(Dread.due(1, Dread.GAP_TICKS, 0L, 0));
		assertFalse(Dread.glitches(Dread.GLITCH_FROM - 0.01, 0));
		assertTrue(Dread.glitches(Dread.GLITCH_FROM, 0));
		assertFalse(Dread.glitches(1, Dread.GLITCH_ODDS));
		assertEquals("glitch", Dread.GLITCH.face());
		assertEquals("shake", Dread.GLITCH.move());
		assertTrue(Puppet.knows(Dread.GLITCH.face()));
	}

	@Test
	void everyLineIsFilledIn() {
		for (List<String> lines : List.of(Dread.LINES, Dread.COPY_LINES)) {
			assertTrue(lines.size() >= 3);
			for (String line : lines) {
				assertFalse(Lines.fill(line, "name", "Sam").contains("{"), line);
			}
		}
	}
}
