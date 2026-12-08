package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LightTest {
	private static int red(int rgb) {
		return rgb >> 16 & 0xFF;
	}

	private static int green(int rgb) {
		return rgb >> 8 & 0xFF;
	}

	private static int blue(int rgb) {
		return rgb & 0xFF;
	}

	@Test
	void daylightLeavesHerAsSheIsDrawn() {
		assertEquals(Puppet.WHITE, Light.shade(0, 15, 0, false));
		assertEquals(Puppet.WHITE, Light.shade(15, 15, 0, false));
	}

	@Test
	void theDarkIsDimAndColdButSheCanStillBeSeen() {
		int dark = Light.shade(0, 0, 0, false);
		assertTrue(red(dark) <= green(dark) && green(dark) < blue(dark));
		assertTrue(blue(dark) >= 90 && blue(dark) < 150);
		// A cave is as dark at noon as at midnight: the sky does not reach it.
		assertEquals(dark, Light.shade(0, 0, 11, false));
	}

	@Test
	void nightUnderTheSkyLiesBetweenDayAndTheDark() {
		int night = Light.shade(0, 15, 11, false);
		assertTrue(blue(night) < 255 && blue(night) > blue(Light.shade(0, 0, 0, false)));
		assertTrue(red(night) < blue(night));
	}

	@Test
	void aFlameIsWarmAndWaterIsBlue() {
		int torch = Light.shade(14, 0, 0, false);
		assertTrue(red(torch) > blue(torch));
		assertTrue(red(torch) > red(Light.shade(0, 0, 0, false)));
		int water = Light.shade(0, 15, 0, true);
		assertEquals(255, blue(water));
		assertTrue(red(water) < green(water) && green(water) < blue(water));
	}

	@Test
	void aBrighterPlaceIsNeverDarkerOnHer() {
		int last = 0;
		for (int block = 0; block <= 15; block++) {
			int now = Light.shade(block, 0, 0, false);
			assertTrue(red(now) >= last);
			assertEquals(0, red(now) % Light.STEP);
			assertEquals(0, green(now) % Light.STEP);
			assertEquals(0, blue(now) % Light.STEP);
			last = red(now);
		}
	}
}
