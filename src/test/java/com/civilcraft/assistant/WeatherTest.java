package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class WeatherTest {
	@Test
	void noRainOnHerMeansNoAir() {
		assertNull(Weather.puff(false, false, 0, 1, 1));
		assertNull(Weather.puff(false, true, 0, 1, 1));
	}

	@Test
	void aStormCatchesHerMoreOftenAndHarder() {
		double between = (Weather.RAIN_ODDS + Weather.STORM_ODDS) / 2;
		assertNull(Weather.puff(true, false, between, 1, 1));
		assertNotNull(Weather.puff(true, true, between, 1, 1));
		Weather.Puff rain = Weather.puff(true, false, 0, 1, 1);
		Weather.Puff storm = Weather.puff(true, true, 0, 1, 1);
		assertTrue(storm.lift() > rain.lift());
		assertTrue(Math.abs(storm.side()) > Math.abs(rain.side()));
		assertTrue(Weather.puff(true, false, 0, 1, 0).side() < 0);
		assertTrue(Weather.puff(true, false, 0, 1, 1).side() > 0);
	}

	@Test
	void evenTheHardestPuffNeverBlowsHerSkirtUp() {
		Follow follow = new Follow();
		double hardest = Weather.puff(true, true, 0, 1, 1).lift();
		boolean lifted = false;
		for (int tick = 0; tick < 200; tick++) {
			if (tick == 20) {
				follow.gust(hardest, Weather.STORM_SIDE);
			}
			String skirt = follow.step(0, 0, 0, tick, Puppet.Frames.AT_REST).skirt();
			assertFalse(Follow.bared(skirt), "tick " + tick + ": " + skirt);
			lifted |= !skirt.equals(Puppet.Frames.AT_REST);
		}
		assertTrue(lifted, "a storm moves her at all");
	}

	@Test
	void herRemarksAreRareAndFilledIn() {
		assertTrue(Weather.REMARK_GAP_TICKS >= 10 * 60 * 20);
		for (List<String> lines : List.of(Weather.RAIN_LINES, Weather.STORM_LINES)) {
			assertTrue(lines.size() >= 2);
			for (String line : lines) {
				assertEquals(-1, Lines.fill(line, "name", "Sam").indexOf('{'), line);
			}
		}
	}
}
