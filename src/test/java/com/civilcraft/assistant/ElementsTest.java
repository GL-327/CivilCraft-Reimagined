package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Conditions.Now;
import com.civilcraft.assistant.Conditions.Reading;
import com.civilcraft.assistant.Elements.Kind;
import com.civilcraft.assistant.Puppet.Frames;
import com.civilcraft.assistant.StageSheet.Parts;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** What the world around her player does to her: the conditions, her skirt, her colour, the effect over her and her words. No server. */
class ElementsTest {
	private static final Reading DRY = Reading.NONE;
	private static final Reading WATER = new Reading(true, false, false, false, false, false, false, false, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);
	private static final Reading RAIN = new Reading(false, false, true, false, false, false, false, false, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);
	private static final Reading DIVING = new Reading(true, true, false, false, false, false, false, false, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);
	private static final Reading FIRE = new Reading(false, false, false, true, false, false, false, false, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);
	private static final Reading NETHER = new Reading(false, false, false, false, false, false, false, true, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);
	private static final Reading SNOW = new Reading(false, false, false, false, false, false, true, false, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);
	private static final Reading POWDER = new Reading(false, false, false, false, false, true, false, false, false, false, false, 0, false, false, false,
		false, false, false, false, false, false);

	/** She after this many seconds of this, a second at a time. */
	private static Now after(Now from, Reading in, int seconds) {
		Now now = from;
		for (int i = 0; i < seconds; i++) {
			now = Conditions.step(now, in, 1);
		}
		return now;
	}

	@Test
	void sheGetsWetInAFewSecondsAndDriesInAboutAMinuteFasterInTheHeat() {
		Now soaked = after(Now.NONE, WATER, 2);
		assertEquals(1, soaked.wet(), 1e-9);
		assertTrue(soaked.soaked());
		Now rained = after(Now.NONE, RAIN, 3);
		assertTrue(rained.wet() > 0.4 && rained.wet() < 1, "" + rained.wet());
		assertEquals(1, after(Now.NONE, RAIN, 6).wet(), 1e-9);
		// Out of it she dries slowly: still damp after half a minute, dry after a minute.
		assertTrue(after(soaked, DRY, 30).wet() >= Conditions.DAMP);
		assertEquals(0, after(soaked, DRY, 60).wet(), 1e-9);
		// In the Nether she is dry long before that, and steams as she dries.
		Now nether = after(soaked, NETHER, 5);
		assertTrue(nether.drying() && nether.wet() < after(soaked, DRY, 5).wet());
		assertEquals(0, after(soaked, NETHER, 16).wet(), 1e-9);
		assertTrue(after(Now.NONE, DIVING, 1).underwater());
		assertFalse(after(after(Now.NONE, DIVING, 1), DRY, 1).underwater());
	}

	@Test
	void fireLeavesSootThatFadesAndWaterWashesOff() {
		Now burning = after(Now.NONE, FIRE, 3);
		assertTrue(burning.burning() && burning.soot() == 1);
		Now after = after(burning, DRY, 1);
		assertFalse(after.burning());
		assertTrue(after.sooty());
		assertTrue(after(burning, DRY, 60).sooty());
		assertFalse(after(burning, DRY, 95).sooty());
		assertFalse(after(burning, WATER, 15).sooty());
		// A blast leaves soot and throws her for a moment.
		Now blasted = Conditions.blasted(Now.NONE, 1);
		assertTrue(blasted.sooty() && blasted.blast() == 1);
		assertEquals(0, after(blasted, DRY, 2).blast(), 1e-9);
		assertTrue(after(blasted, DRY, 2).sooty());
		assertEquals(1, Conditions.blastStrength(0, 4), 1e-9);
		assertEquals(0, Conditions.blastStrength(8, 4), 1e-9);
		// Lightning startles her for a few seconds.
		Now struck = Conditions.struck(Now.NONE);
		assertTrue(struck.shocked());
		assertTrue(after(struck, DRY, 2).shocked());
		assertFalse(after(struck, DRY, 3).shocked());
	}

	@Test
	void powderSnowFreezesHerAtOnceAndTheSnowOnlyAfterALongTime() {
		assertTrue(after(Now.NONE, POWDER, 1).frozen());
		assertFalse(after(Now.NONE, SNOW, 60).frozen());
		Now frozen = after(Now.NONE, SNOW, (int) Conditions.CHILL_SECONDS);
		assertTrue(frozen.frozen());
		assertFalse(after(frozen, DRY, 1).frozen());
		assertFalse(after(Now.NONE, NETHER, 1).frozen());
		assertTrue(after(Now.NONE, NETHER, 1).hot());
	}

	@Test
	void theWindIsTheStrongestOfWhatMakesIt() {
		assertEquals(0, Conditions.wind(DRY));
		Reading sprint = new Reading(false, false, false, false, false, false, false, false, false, false, false, 5, true, false, false, false, false,
			false, false, false, false);
		assertEquals(Conditions.WIND_SPRINT, Conditions.wind(sprint), 1e-9);
		Reading slowRide = new Reading(false, false, false, false, false, false, false, false, false, false, false, 2, false, true, false, false, false,
			false, false, false, false);
		assertEquals(0, Conditions.wind(slowRide));
		Reading fastGlide = new Reading(false, false, false, false, false, false, false, false, false, false, true, 40, false, false, true, false, false,
			false, false, false, false);
		assertEquals(1, Conditions.wind(fastGlide), 1e-9);
		// Under water there is no wind, whatever else goes on.
		Reading under = new Reading(true, true, false, false, false, false, false, false, false, false, false, 0, true, false, true, false, false,
			false, false, false, false);
		assertEquals(0, Conditions.step(Now.NONE, under, 1).wind());
	}

	@Test
	void sheFloatsIsSickAndCannotSeeWhileTheEffectsLast() {
		Reading floating = new Reading(false, false, false, false, false, false, false, false, false, false, false, 0, false, false, false, true, false,
			false, false, false, false);
		assertTrue(Conditions.step(Now.NONE, floating, 1).floating());
		assertEquals(1, Conditions.step(Now.NONE, floating, 1).drift());
		Reading withered = new Reading(false, false, false, false, false, false, false, false, false, false, false, 0, false, false, false, false, false,
			false, false, true, true);
		Now now = Conditions.step(Now.NONE, withered, 1);
		assertTrue(now.sick() && now.withered() && now.dark());
		assertFalse(Conditions.step(now, DRY, 1).sick());
	}

	@Test
	void aDraughtComesOnlyFromAHeavyFallOrASteepDive() {
		assertEquals(0, Conditions.draught(3, false, 0));
		assertEquals(0, Conditions.draught(10, false, 0));
		assertEquals(0.5, Conditions.draught(19, false, 0), 1e-9);
		assertEquals(1, Conditions.draught(28, false, 0));
		assertEquals(0, Conditions.draught(0, true, 30));
		assertEquals(0, Conditions.draught(0, false, 90));
		assertEquals(1, Conditions.draught(0, true, 85));
		assertTrue(Conditions.draught(0, true, 65) > 0);
	}

	@Test
	void herSkirtReachesTheLiftsOnlyAsFarAsTheDraughtAlone() {
		assertEquals("up", Follow.skirtFrame(0, -8, true, 0));
		assertEquals("lift2", Follow.skirtFrame(0, -8, true, 2));
		assertEquals("lift3", Follow.skirtFrame(0, -5, true, 5));
		assertEquals("up", Follow.skirtFrame(0, -8, false, 5));
		assertEquals("down", Follow.skirtFrame(0, 2, true, 0));
		assertEquals(0, Follow.liftStep(-2));
		assertEquals(1, Follow.liftStep(-3));
		assertEquals(5, Follow.liftStep(-9));
		// However wet, floating or windy she is, nothing but a draught lifts her skirt.
		Follow follow = new Follow();
		follow.feel(0, 1, 1, 1);
		for (Motion motion : Motion.values()) {
			for (long tick = 0; tick < motion.length() + 30; tick++) {
				Motion.Step step = motion.at(tick);
				String skirt = follow.step(step.x(), step.all() + step.upper(), step.headX(), tick, step.legs(), 0).skirt();
				assertFalse(Follow.lifted(skirt), motion + " " + skirt);
			}
		}
		Follow drafted = new Follow(new SplittableRandom(3));
		boolean lifted = false;
		for (long tick = 0; tick < 30; tick++) {
			lifted |= Follow.lifted(drafted.step(0, 0, 0, tick, Frames.AT_REST, 1).skirt());
		}
		assertTrue(lifted);
	}

	@Test
	void underWaterHerHairAndSkirtDriftUpAndInTheWindTheyStreamToOneSide() {
		Follow follow = new Follow();
		follow.feel(1, 1, 0, 1);
		List<String> back = new ArrayList<>();
		List<String> skirt = new ArrayList<>();
		for (long tick = 0; tick < 200; tick++) {
			Frames frames = follow.step(0, 0, 0, tick, Frames.AT_REST);
			back.add(frames.back());
			skirt.add(frames.skirt());
		}
		assertTrue(back.contains("up") || back.contains("uph"), back.toString());
		assertTrue(skirt.contains("up") || skirt.contains("uph"), skirt.toString());
		Follow windy = new Follow();
		windy.feel(0, 0, 1, -1);
		List<String> streamed = new ArrayList<>();
		for (long tick = 0; tick < 100; tick++) {
			Frames frames = windy.step(0, 0, 0, tick, Frames.AT_REST);
			streamed.add(frames.back() + " " + frames.skirt());
		}
		assertTrue(streamed.stream().allMatch(frames -> frames.startsWith("l")), streamed.toString());
		assertTrue(streamed.stream().anyMatch(frames -> frames.endsWith("l3")), streamed.toString());
		assertTrue(streamed.stream().distinct().count() > 1, "it flutters: " + streamed);
	}

	@Test
	void wetHerSkirtLiftsLessOnAHop() {
		int dry = highest(new Follow(), 0);
		int wet = highest(new Follow(), 1);
		assertTrue(wet < dry, dry + " " + wet);
	}

	/** How high her skirt goes on a hop, in its frames: 0 at rest, 1 half up, 2 up. */
	private static int highest(Follow follow, double wet) {
		follow.feel(wet, 0, 0, 1);
		int most = 0;
		for (long tick = 0; tick < 60; tick++) {
			Motion.Step step = Motion.HOP.at(tick);
			String skirt = follow.step(step.x(), step.all() + step.upper(), step.headX(), tick, step.legs()).skirt();
			most = Math.max(most, skirt.equals("up") ? 2 : skirt.equals("uph") ? 1 : 0);
		}
		return most;
	}

	@Test
	void sheHoldsHerSkirtDownSoonAfterItLiftsAndNeverLongBared() {
		SplittableRandom dice = new SplittableRandom(42);
		for (int run = 0; run < 300; run++) {
			Follow follow = new Follow(new SplittableRandom(run));
			long tick = 0;
			for (; tick < 40; tick++) {
				follow.step(0, 0, 0, tick, Frames.AT_REST);
			}
			int bared = 0;
			int lifted = 0;
			boolean held = false;
			int stillFor = 0;
			for (int part = 0; part < 6; part++) {
				// A stretch of air of one strength: none, a little, a lot or all at once.
				double air = switch (dice.nextInt(4)) {
					case 0 -> 0;
					case 1 -> dice.nextDouble() * 0.5;
					case 2 -> 0.5 + dice.nextDouble() * 0.5;
					default -> 1;
				};
				int length = 1 + dice.nextInt(80);
				for (int i = 0; i < length; i++, tick++) {
					String skirt = follow.step(0, 0, 0, tick, Frames.AT_REST, air).skirt();
					bared = Follow.bared(skirt) ? bared + 1 : 0;
					assertTrue(bared <= Follow.BARED_MOST, "run " + run + " bared for " + bared);
					boolean holding = follow.holding();
					if (holding && !held) {
						// She caught it within the moment it takes her, counted from when it first lifted.
						assertTrue(lifted >= 1 && lifted < Follow.REACT_TO, "run " + run + " caught after " + lifted);
					}
					if (held && !holding) {
						// She lets go only once the draught is over.
						assertTrue(air <= Follow.STILL_AIR, "run " + run + " let go in a draught of " + air);
						assertTrue(stillFor >= Follow.LET_GO_TICKS - 1, "run " + run + " let go after " + stillFor);
					}
					if (holding) {
						assertTrue(List.of("down", "downh", Frames.AT_REST).contains(skirt), skirt);
					}
					lifted = Follow.lifted(skirt) ? lifted + 1 : 0;
					stillFor = air > Follow.STILL_AIR ? 0 : stillFor + 1;
					held = holding;
				}
			}
			// Once the air is still for good she lets go.
			for (int i = 0; i < 200; i++, tick++) {
				follow.step(0, 0, 0, tick, Frames.AT_REST, 0);
			}
			assertFalse(follow.holding(), "run " + run);
		}
	}

	@Test
	void herTintIsTheLightOfThePlaceWithWhatSheFeelsOnTop() {
		assertEquals(Puppet.WHITE, Conditions.tint(Now.NONE, 0));
		assertEquals(Puppet.WHITE, Conditions.lowerTint(Now.NONE, 0));
		int wet = Conditions.tint(after(Now.NONE, WATER, 2), 0);
		assertTrue((wet & 0xFF) > (wet >> 16 & 0xFF), "wet is cooler: " + Integer.toHexString(wet));
		assertTrue((wet >> 16 & 0xFF) < 0xFF, "and darker");
		// Soot settles on her lower half only.
		Now sooty = after(after(Now.NONE, FIRE, 3), DRY, 1);
		assertEquals(Puppet.WHITE, Conditions.tint(sooty, 0));
		assertTrue(Conditions.lowerTint(sooty, 0) < 0xD0D0D0);
		// Fire flickers, frost is blue, the dark is dim.
		Now burning = after(Now.NONE, FIRE, 1);
		assertFalse(Conditions.tint(burning, 0) == Conditions.tint(burning, Conditions.FLICKER_TICKS));
		int frost = Conditions.tint(after(Now.NONE, POWDER, 1), 0);
		assertTrue((frost & 0xFF) > (frost >> 16 & 0xFF));
		// On top of the light: in white light it is the tint, in the dark darker still.
		assertEquals(wet, Conditions.lit(Puppet.WHITE, wet));
		assertTrue(Conditions.lit(0x808080, wet) < wet);
		for (int rgb : List.of(wet, frost, Conditions.lowerTint(sooty, 0))) {
			for (int shift : new int[] {0, 8, 16}) {
				assertEquals(0, (rgb >> shift & 0xFF) % Conditions.STEP, Integer.toHexString(rgb));
			}
		}
	}

	/** A set of effects with these forms drawn, each with this many frames. */
	private static Parts fx(Map<String, Integer> forms) {
		StringBuilder tiles = new StringBuilder();
		int tile = 0;
		for (Map.Entry<String, Integer> form : forms.entrySet()) {
			for (int frame = 1; frame <= form.getValue(); frame++) {
				tiles.append(tiles.isEmpty() ? "" : ", ").append('"').append(form.getKey()).append('@').append(frame).append("\": ").append(tile++);
			}
		}
		String set = "{\"advance\": 61, \"lifts\": [0], \"order\": [\"legs\"], \"parts\": {\"legs\": {\"bare\": 0}}}";
		String fx = "{\"advance\": 61, \"lifts\": [-1, 0, 1], \"order\": [\"fx\"], \"group\": {\"fx\": \"lower\"}, \"parts\": {\"fx\": {" + tiles + "}}}";
		return StageSheet.parse("{\"body\": " + set + ", \"face\": " + set + ", \"fx\": " + fx + "}").fx;
	}

	@Test
	void theRightEffectShowsAndItsFramesLoop() {
		Parts drawn = fx(Map.of("wet", 4, "fire", 3, "smoke", 2, "bubbles", 2));
		Now soaked = after(Now.NONE, WATER, 2);
		assertEquals("wet", Conditions.form(soaked, drawn));
		assertEquals(4, Conditions.frames(drawn, "wet"));
		assertEquals("wet@1", Conditions.frame(drawn, "wet", 0));
		assertEquals("wet@2", Conditions.frame(drawn, "wet", Conditions.FX_FRAME_TICKS));
		assertEquals("wet@1", Conditions.frame(drawn, "wet", 4L * Conditions.FX_FRAME_TICKS));
		assertEquals("bubbles", Conditions.form(after(Now.NONE, DIVING, 1), drawn));
		// Fire wins over everything; after it the soot smokes.
		assertEquals("fire", Conditions.form(Conditions.step(soaked, FIRE, 1), drawn));
		assertEquals("smoke", Conditions.form(after(after(Now.NONE, FIRE, 3), DRY, 1), drawn));
		// A form that was not drawn gives way to the next, and with nothing drawn nothing shows.
		assertNull(Conditions.form(after(Now.NONE, POWDER, 1), drawn));
		assertNull(Conditions.form(Now.NONE, drawn));
		assertNull(Conditions.form(soaked, StageSheet.EMPTY.fx));
		assertNull(Conditions.frame(drawn, "frost", 0));
		// Frames are counted from the sheet.
		assertEquals(1, Conditions.frames(fx(Map.of("wind", 1)), "wind"));
		assertEquals(0, Conditions.frames(fx(Map.of("wind", 1)), "fire"));
		// The effect moves with all of her, at the lifts its set has.
		Puppet.Glyph glyph = Puppet.effect(drawn, "wet@2", 1, Puppet.WHITE);
		assertNotNull(glyph);
		assertEquals(1, glyph.dy());
		assertNull(Puppet.effect(drawn, "frost@1", 0, Puppet.WHITE));
		assertEquals(List.of("fire", "sparks", "bubbles", "smoke", "frost", "steam", "wet", "wind"), Conditions.FORMS);
	}

	@Test
	void aSheetWithoutEffectsStillLoads() {
		String set = "{\"advance\": 61, \"lifts\": [0], \"order\": [\"legs\"], \"parts\": {\"legs\": {\"bare\": 0}}}";
		StageSheet sheet = StageSheet.parse("{\"body\": " + set + ", \"face\": " + set + "}");
		assertTrue(sheet.fx.empty());
	}

	@Test
	void sootDarkensOnlyTheLowerParts() {
		String set = "{\"advance\": 61, \"lifts\": [0], \"order\": [\"legs\", \"shine\"], \"group\": {\"legs\": \"lower\", \"shine\": \"head\"},"
			+ " \"parts\": {\"legs\": {\"bare\": 0}, \"shine\": {\"default\": 1}}}";
		Parts body = StageSheet.parse("{\"body\": " + set + ", \"face\": " + set + "}").body;
		Look look = new Look();
		look.legs = "bare";
		List<Puppet.Glyph> glyphs = Puppet.glyphs(body, look, new Puppet.Pose(Puppet.face("smug"), "clasp", null, 0, 0, 0, 0), 0xF0F0F0, 0x787878);
		assertEquals(0x787878, glyphs.get(0).rgb());
		assertEquals(0xF0F0F0, glyphs.get(1).rgb());
	}

	@Test
	void sheTalksAboutItRarelyWithAPauseForEachKind() {
		Map<Kind, Long> last = new EnumMap<>(Kind.class);
		Now soaked = after(Now.NONE, WATER, 2);
		Now dry = Conditions.step(soaked, DRY, 1);
		assertNull(Elements.remark(Now.NONE, false, 0, last, 0));
		assertEquals(Kind.WET, Elements.remark(dry, false, 0, last, 0));
		assertNull(Elements.remark(dry, false, 0, last, Elements.ODDS));
		// Burning and a heavy fall do not wait for the dice.
		assertEquals(Kind.BURNING, Elements.remark(after(Now.NONE, FIRE, 1), false, 0, last, 0.99));
		assertEquals(Kind.DRAUGHT, Elements.remark(Now.NONE, true, 0, last, 0.99));
		last.put(Kind.WET, 1000L);
		// Right after any word she keeps quiet a while, and the same thing waits its own pause.
		assertNull(Elements.remark(after(Now.NONE, FIRE, 1), false, 1000 + Elements.QUIET_TICKS - 1, last, 0));
		assertEquals(Kind.BURNING, Elements.remark(after(Now.NONE, FIRE, 1), false, 1000 + Elements.QUIET_TICKS, last, 0));
		assertNull(Elements.remark(dry, false, 1000 + Elements.QUIET_TICKS, last, 0));
		assertEquals(Kind.WET, Elements.remark(dry, false, 1000 + Elements.GAP_TICKS, last, 0));
		assertTrue(Elements.GAP_TICKS >= 5 * 60 * 20 && Elements.MOMENT_GAP_TICKS < Elements.GAP_TICKS);
	}

	@Test
	void everyKindHasSeveralShortLinesThatFillIn() {
		UUID who = UUID.randomUUID();
		for (Kind kind : Kind.values()) {
			List<String> lines = Elements.LINES.get(kind);
			assertNotNull(lines, kind.name());
			assertTrue(lines.size() >= 3, kind.name());
			for (int i = 0; i < lines.size() * 3; i++) {
				String line = Elements.line(who, kind, "Sam");
				assertFalse(line.contains("{") || line.contains("}"), line);
				assertTrue(line.length() <= 90, line);
			}
			assertNotNull(Elements.direction(kind));
		}
	}

	@Test
	void sheShiversStartsAndPanicsAsTheWorldMakesHer() {
		Now soaked = after(Now.NONE, WATER, 2);
		assertEquals(Motion.SHAKE, Elements.act(soaked, Conditions.step(soaked, DRY, 1), true, 20).motion());
		assertEquals(Motion.TREMBLE, Elements.act(soaked, Conditions.step(soaked, DRY, 1), false, 80).motion());
		assertNull(Elements.act(soaked, Conditions.step(soaked, DRY, 1), false, 20));
		Now blasted = Conditions.blasted(Now.NONE, 1);
		Elements.Act start = Elements.act(Now.NONE, blasted, false, 0);
		assertEquals(Motion.JUMP, start.motion());
		assertTrue(start.urgent());
		assertEquals(Motion.JUMP, Elements.act(Now.NONE, Conditions.struck(Now.NONE), false, 0).motion());
		assertEquals(Motion.TREMBLE, Elements.act(Now.NONE, after(Now.NONE, FIRE, 1), false, 0).motion());
		assertEquals(Motion.TREMBLE, Elements.act(Now.NONE, after(Now.NONE, POWDER, 1), false, 0).motion());
		assertEquals(Motion.DROOP, Elements.act(Now.NONE, after(Now.NONE, NETHER, 1), false, 0).motion());
		assertNull(Elements.act(Now.NONE, Now.NONE, false, 0));
	}

	@Test
	void theModelIsToldHowSheIs() {
		assertEquals("", Conditions.describe(Now.NONE));
		assertTrue(Conditions.describe(after(Now.NONE, WATER, 2)).contains("soaked"));
		assertTrue(Conditions.describe(after(Now.NONE, FIRE, 1)).contains("on fire"));
		assertTrue(Conditions.describe(after(Now.NONE, POWDER, 1)).contains("frozen"));
	}
}
