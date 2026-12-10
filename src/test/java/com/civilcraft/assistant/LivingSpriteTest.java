package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LivingSpriteTest {
	@Test
	void sheGlitchesOnlyNearDeathWhileStillBeingHurt() {
		assertEquals(0, Stage.glitch(0, 20, 0));
		assertEquals(0, Stage.glitch(0, 2, Stage.HURT_TICKS + 1));
		double first = Stage.glitch(0, 2, 0);
		assertTrue(first > 0 && first <= Stage.GLITCH_RISE);
		double a = 0;
		double b = 0;
		for (int i = 0; i < 40; i++) {
			a = Stage.glitch(a, 3, 0);
			b = Stage.glitch(b, 0.5f, 0);
		}
		assertTrue(b > a, "lower health glitches harder");
		double settling = Stage.glitch(b, 0.5f, Stage.HURT_TICKS + 1);
		assertTrue(settling < b, "once the hurting stops she settles");
	}

	@Test
	void dryUnburntClothesKeepTheirColourAndWetOrCharredOnesDarken() {
		assertEquals(Puppet.WHITE, Stage.clothTint(0, 0));
		int wet = Stage.clothTint(1, 0);
		int burnt = Stage.clothTint(0, 1);
		assertNotEquals(Puppet.WHITE, wet);
		assertTrue((wet & 0xFF) > (wet >> 16 & 0xFF), "soaked cloth leans blue");
		assertTrue((burnt >> 16 & 0xFF) < 0x80, "charred cloth is dark");
	}

	@Test
	void asleepSheIsADotInHerEyeColourThatBreathes() {
		int eyes = 0xC060FF;
		int dim = Stage.sleepDot(eyes, Stage.SLEEP_BREATH_TICKS * 3L / 4);
		int bright = Stage.sleepDot(eyes, Stage.SLEEP_BREATH_TICKS / 4);
		assertTrue((bright >> 16 & 0xFF) > (dim >> 16 & 0xFF));
		assertTrue((bright & 0xFF) <= 0xFF);
	}

	@Test
	void aGlitchedFrameKeepsEveryLiftAndChangesWithTheTick() {
		List<Puppet.Glyph> glyphs = List.of(new Puppet.Glyph(1, 0, 0, Puppet.WHITE), new Puppet.Glyph(2, 4, 8, Puppet.WHITE),
			new Puppet.Glyph(3, -2, 0, Puppet.WHITE));
		assertEquals(glyphs, Stage.glitched(glyphs, 0, 7));
		List<Puppet.Glyph> torn = Stage.glitched(glyphs, 1, 7);
		torn.forEach(glyph -> assertTrue(glyph.dy() == 0 || glyph.dy() == 8));
		assertEquals(torn, Stage.glitched(glyphs, 1, 7), "the same tick tears her the same way");
	}
}
