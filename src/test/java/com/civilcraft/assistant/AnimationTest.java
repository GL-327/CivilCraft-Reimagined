package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Puppet.Frames;
import com.civilcraft.assistant.Puppet.Glyph;
import com.civilcraft.assistant.Puppet.Pose;
import com.civilcraft.assistant.StageSheet.Parts;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** That her pictures and her movements fit together: every frame a movement can ask for has been drawn. */
class AnimationTest {
	private static Parts body;
	private static Parts lying;

	@BeforeAll
	static void load() throws Exception {
		StageSheet sheet = StageSheet.load();
		body = sheet.body;
		lying = sheet.lying;
	}

	private static Set<Integer> drawn(Parts parts, Look look, Pose pose) {
		return Puppet.glyphs(parts, look, pose, Puppet.WHITE).stream().map(Glyph::tile).collect(Collectors.toSet());
	}

	private static Pose still(Frames frames, String gaze) {
		return new Pose(Puppet.face(Puppet.REST), Stage.REST_ARMS, null, 0, 0, 0, 0, frames, gaze);
	}

	@Test
	void herSoftPartsAreDrawnInTheFrameThePoseNames() {
		Look look = new Look();
		Set<Integer> tiles = drawn(body, look, still(new Frames("d2", "l2", "l1", "up", "land"), "l"));
		assertTrue(tiles.contains(body.tile("bust", look.top + "@d2")));
		assertTrue(tiles.contains(body.tile("hair_back", "default@l2")));
		assertTrue(tiles.contains(body.tile("hair_front", "default@l1")));
		assertTrue(tiles.contains(body.tile("bottom", look.bottom + "@up")));
		assertTrue(tiles.contains(body.tile("legs", look.legs + "@land")));
		assertTrue(tiles.contains(body.tile("eyes", "half_l")));
		assertTrue(tiles.contains(body.tile("iris", "half_l")));
		assertFalse(tiles.contains(body.tile("bust", look.top)));
		assertFalse(tiles.contains(body.tile("eyes", "half")));
	}

	@Test
	void aFrameNobodyDrewIsThePartAtRest() {
		Look look = new Look();
		Set<Integer> rest = drawn(body, look, still(Frames.REST, ""));
		assertEquals(rest, drawn(body, look, still(new Frames("sideways", "nowhere", "", "x", "y"), "up")));
		// Shorts are tight: they have no swing, so a swing leaves them as they are.
		look.bottom = "shorts";
		assertTrue(drawn(body, look, still(new Frames(Frames.AT_REST, Frames.AT_REST, Frames.AT_REST, "l1", Frames.AT_REST), "")).contains(body.tile("bottom", "shorts")));
	}

	@Test
	void everyFrameAMovementCanAskForHasBeenDrawn() {
		for (String frame : List.of("up", "d1", "d2")) {
			assertTrue(body.has("bust", "blouse@" + frame), frame);
		}
		for (String frame : List.of("l2", "l1", "r1", "r2", "up", "down")) {
			assertTrue(body.has("hair_back", "default@" + frame), frame);
		}
		for (String frame : List.of("l1", "r1", "up")) {
			assertTrue(body.has("hair_front", "default@" + frame), frame);
		}
		for (Look.Piece legs : Look.LEGS) {
			for (String frame : List.of("land", "step_l", "step_r")) {
				assertTrue(body.has("legs", legs.id() + "@" + frame), legs.id() + " " + frame);
			}
		}
		for (String arms : List.of("side", "clasp", "chest", "hips", "cheek", "think", "wave", "wave2", "cheer", "cheer2", "stretch", "yawn")) {
			assertTrue(body.has("top", "blouse/" + arms) && body.has("arm", "blouse/" + arms) && body.has("hand", arms), arms);
		}
		for (String sign : List.of("heart", "sweat", "question", "exclaim", "dots", "battery", "note")) {
			assertTrue(body.has("emote", sign), sign);
		}
		for (String eyes : List.of("half_l", "half_r", "open_l", "open_r")) {
			assertTrue(body.has("eyes", eyes) && body.has("iris", eyes) && body.has("glint", eyes), eyes);
		}
	}

	@Test
	void asleepSheLiesOnHerSideBreathesAndDreams() {
		assertFalse(lying.empty());
		Look look = new Look();
		Set<Integer> in = drawn(lying, look, Stage.asleep(0, false));
		assertTrue(in.contains(lying.tile("shadow", "default")));
		assertTrue(in.contains(lying.tile("eyes", "closed")));
		assertTrue(in.contains(lying.tile("hand", "cheek")));
		assertTrue(in.contains(lying.tile("bust", "blouse@up")));
		assertTrue(in.contains(lying.tile("emote", "zzz1")));
		Set<Integer> out = drawn(lying, look, Stage.asleep(Stage.SLEEP_BREATH_TICKS / 2, false));
		assertTrue(out.contains(lying.tile("bust", "blouse")));
		assertEquals("zzz2", Stage.asleep(Stage.ZZZ_TICKS, false).sign());
		assertEquals("zzz3", Stage.asleep(2L * Stage.ZZZ_TICKS, false).sign());
		assertNull(Stage.asleep(3L * Stage.ZZZ_TICKS, false).sign());
		// Called without the charge to get up, her eyes open a little and the Z's stop.
		Pose stirring = Stage.asleep(0, true);
		assertEquals("half", stirring.face().eyes());
		assertNull(stirring.sign());
		assertTrue(drawn(lying, look, stirring).contains(lying.tile("iris", "half")));
		// Whatever she wears, she wears it lying down too.
		for (Look.Piece bottom : Look.BOTTOMS) {
			assertTrue(lying.has("bottom", bottom.id()), bottom.id());
		}
		for (Look.Piece legs : Look.LEGS) {
			assertTrue(lying.has("legs", legs.id()), legs.id());
		}
	}

	@Test
	void herMouthTakesTheShapeOfTheLetterSheIsSaying() {
		assertEquals("open", Stage.viseme('a'));
		assertEquals("open", Stage.viseme('E'));
		assertEquals("o", Stage.viseme('o'));
		assertEquals("o", Stage.viseme('w'));
		assertEquals("small", Stage.viseme('m'));
		assertEquals("small", Stage.viseme('7'));
		assertNull(Stage.viseme((char) 0));
		for (String mouth : List.of("open", "o", "small")) {
			assertTrue(body.has("mouth", mouth), mouth);
		}
	}

	@Test
	void aWaveAndACheerHaveTwoBeats() {
		assertEquals("wave", Stage.beat("wave", 0));
		assertEquals("wave2", Stage.beat("wave", Stage.BEAT_TICKS));
		assertEquals("wave", Stage.beat("wave", 2L * Stage.BEAT_TICKS));
		assertEquals("cheer2", Stage.beat("cheer", Stage.BEAT_TICKS + 1));
		// She does not wave for ever, and other arms have one picture.
		assertEquals("wave", Stage.beat("wave", Stage.BEATS_TICKS + Stage.BEAT_TICKS));
		assertEquals("clasp", Stage.beat("clasp", Stage.BEAT_TICKS));
	}

	@Test
	void lyingDownAndGettingUpSheDimsAwayAndComesBack() {
		assertEquals(1, Stage.fade(-1));
		assertEquals(1, Stage.fade(0));
		assertEquals(Stage.FADE_FLOOR, Stage.fade(Stage.FADE_TICKS), 1e-9);
		assertEquals(1, Stage.fade(2L * Stage.FADE_TICKS));
		for (long tick = 1; tick <= Stage.FADE_TICKS; tick++) {
			assertTrue(Stage.fade(tick) < Stage.fade(tick - 1));
		}
		for (long tick = Stage.FADE_TICKS + 1; tick < 2L * Stage.FADE_TICKS; tick++) {
			assertTrue(Stage.fade(tick) > Stage.fade(tick - 1));
		}
	}

	@Test
	void herFaceChoosesHerMovementWhenNobodyElseDoes() {
		assertEquals(Motion.LAUGH, Motion.forFace("laugh"));
		assertEquals(Motion.JUMP, Motion.forFace("surprised"));
		assertEquals(Motion.TREMBLE, Motion.forFace("worried"));
		assertEquals(Motion.DROOP, Motion.forFace("sad"));
		assertEquals(Motion.TILT, Motion.forFace("think"));
		assertEquals(Motion.IDLE, Motion.forFace("smug"));
		assertEquals(Motion.IDLE, Motion.forFace(null));
		assertEquals(Motion.YAWN, Motion.of("yawn"));
		// She skips in exactly as long as she takes to arrive.
		assertEquals(Stage.ENTER_TICKS, Motion.SKIP.length());
		assertEquals(Stage.EXIT_TICKS, Motion.SKIP.length());
	}
}
