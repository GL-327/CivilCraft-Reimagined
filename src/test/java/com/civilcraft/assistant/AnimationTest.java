package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Puppet.Frames;
import com.civilcraft.assistant.Puppet.Glyph;
import com.civilcraft.assistant.Puppet.Pose;
import com.civilcraft.assistant.StageSheet.Parts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** That her pictures and her movements fit together: every frame a movement can ask for has been drawn. */
class AnimationTest {
	private static Parts body;
	private static Parts lying;
	private static Parts back;
	private static Parts left;
	private static Parts right;

	@BeforeAll
	static void load() throws Exception {
		StageSheet sheet = StageSheet.load();
		body = sheet.body;
		lying = sheet.lying;
		back = sheet.back;
		left = sheet.left;
		right = sheet.right;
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
		look.top = "blouse";
		look.bottom = "skirt";
		Set<Integer> tiles = drawn(body, look, still(new Frames("d2", "l2", "l1", "up", "land"), "l"));
		assertTrue(tiles.contains(body.tile("bust", look.top + "@d2")));
		assertTrue(tiles.contains(body.tile("hair_back", "default@l2")));
		assertTrue(tiles.contains(body.tile("hair_front", "default@l1")));
		assertTrue(tiles.contains(body.tile("bottom", look.bottom + "@up")));
		assertTrue(tiles.contains(body.tile("legs", look.legs + "@land")));
		assertTrue(tiles.contains(body.tile("eyes", "half_l")));
		assertTrue(tiles.contains(body.tile("iris", "half_l")));
		assertFalse(tiles.contains(body.tile("bust", look.top)));
		assertFalse(tiles.contains(body.tile("iris", "half")));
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
		for (String frame : List.of("up", "uph", "d0h", "d1", "d1h", "d2")) {
			assertTrue(body.has("bust", "blouse@" + frame), frame);
		}
		for (String frame : List.of("l4", "l3", "l2", "l1", "r1", "r2", "r3", "r4", "up", "uph", "down", "downh")) {
			assertTrue(body.has("hair_back", "default@" + frame), frame);
		}
		for (String frame : List.of("l2", "l1", "r1", "r2", "up", "uph")) {
			assertTrue(body.has("hair_front", "default@" + frame), frame);
			assertTrue(body.has("bottom", "skirt@" + frame), frame);
		}
		for (Look.Piece legs : Look.LEGS) {
			for (String frame : List.of("land", "step_l", "step_r", "step_lh", "step_rh")) {
				assertTrue(body.has("legs", legs.id() + "@" + frame), legs.id() + " " + frame);
			}
		}
		for (String arms : List.of("side", "clasp", "chest", "hips", "cheek", "think", "wave", "wave2", "cheer", "cheer2", "stretch", "yawn",
			"rain", "cold", "heat", "heat2", "guard")) {
			assertTrue(body.has("top", "blouse/" + arms) && body.has("arm", "blouse/" + arms) && body.has("hand", arms), arms);
		}
		for (Look.Piece top : Look.TOPS) {
			assertTrue(body.has("bust", top.id()) && body.has("top", top.id() + "/side") && body.has("arm", top.id() + "/wave"), top.id());
			assertTrue(back.has("top", top.id() + "/side") && lying.has("top", top.id() + "/cheek") && lying.has("bust", top.id() + "@up"), top.id());
		}
		for (Look.Piece bottom : Look.BOTTOMS) {
			assertTrue(back.has("rear", bottom.id()) && back.has("rear", bottom.id() + "@d2") && back.has("rear", bottom.id() + "@uph"), bottom.id());
		}
		assertTrue(body.has("eyes", "lid") && body.has("iris", "lid"));
		for (String mouth : List.of("ah", "ee")) {
			assertTrue(body.has("mouth", mouth), mouth);
		}
	}

	@Test
	void herArmsComeDownOutOfOnePoseAndGoUpIntoTheNext() {
		// From the pose she rests in there is nothing to come out of.
		assertEquals("wave~1", Stage.arms("clasp", "wave", 0));
		assertEquals("wave~4", Stage.arms("clasp", "wave", 3));
		assertEquals("wave", Stage.arms("clasp", "wave", 4));
		assertEquals("wave2", Stage.arms("clasp", "wave", 4 + Stage.BEAT_TICKS));
		// Back to it there is nothing to go into, and between two others she passes through it.
		assertEquals("wave~4", Stage.arms("wave", "clasp", 0));
		assertEquals("wave~1", Stage.arms("wave", "clasp", 3));
		assertEquals("clasp", Stage.arms("wave", "clasp", 4));
		assertEquals("hips~1", Stage.arms("wave", "hips", 4));
		assertEquals("hips", Stage.arms("wave", "hips", 8));
		assertEquals("clasp", Stage.arms("clasp", "clasp", 1));
		assertEquals("clasp", Stage.arms("wave", "clasp", 1000));
		for (String arms : List.of("side", "chest", "hips", "cheek", "think", "wave", "cheer", "stretch", "yawn", "rain", "cold", "heat", "guard")) {
			for (int step = 1; step <= Stage.WAY_STEPS; step++) {
				assertTrue(body.has("arm", "blouse/" + arms + "~" + step) && body.has("hand", arms + "~" + step), arms + " " + step);
			}
		}
	}

	@Test
	void aBlinkGoesThroughHerLidsHalfDown() {
		assertEquals(List.of(0, 1, 2, 2, 1, 0), List.of(Stage.blink(5), Stage.blink(4), Stage.blink(3), Stage.blink(2), Stage.blink(1), Stage.blink(0)));
		Puppet.Face soft = Puppet.face("soft");
		assertEquals("lid", Stage.pose(soft, 1, null, "clasp", null, Motion.STILL, Frames.REST, "").face().eyes());
		assertEquals("closed", Stage.pose(soft, 2, null, "clasp", null, Motion.STILL, Frames.REST, "").face().eyes());
		assertEquals("happy", Stage.pose(Puppet.face("happy"), 1, null, "clasp", null, Motion.STILL, Frames.REST, "").face().eyes());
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
		Set<Integer> modestIn = drawn(lying, look, Stage.asleep(0, false));
		assertTrue(modestIn.contains(lying.tile("bust", "sweater@up")));
		look.top = "blouse";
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
		assertEquals("ee", Stage.viseme('E'));
		assertEquals("ah", Stage.viseme('t'));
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
		assertEquals("heat2", Stage.beat("heat", Stage.BEAT_TICKS));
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

	@Test
	void fromBehindSheIsHerHairAndHerClothesAndHasNoFace() {
		assertFalse(back.empty());
		// Her hair is over everything but the signs, because it is nearest to whoever is behind her.
		assertEquals(List.of("legs", "top", "under", "bottom", "rear", "hand", "hair_back", "shine", "emote"), back.order);
		Look look = new Look();
		look.top = "blouse";
		look.bottom = "skirt";
		Pose turned = new Pose(Puppet.face(Puppet.REST), "wave", "heart", 0, 0, 0, 0, new Frames("d2", "l2", "l1", "up", "step_l"), "l");
		Set<Integer> tiles = drawn(back, look, turned);
		assertTrue(tiles.contains(back.tile("hair_back", "default@l2")));
		assertTrue(tiles.contains(back.tile("bottom", look.bottom + "@up")));
		// The seat of her skirt gives with the same spring as her bust.
		assertTrue(tiles.contains(back.tile("rear", look.bottom + "@d2")));
		assertTrue(tiles.contains(back.tile("legs", look.legs + "@step_l")));
		assertTrue(tiles.contains(back.tile("emote", "heart")));
		// Whatever her arms were doing, from behind they hang at her sides.
		assertTrue(tiles.contains(back.tile("top", "blouse/side")));
		assertTrue(tiles.contains(back.tile("hand", "side")));
		// Side-view walking trousers animate in sync with her walk cycle.
		for (String trouser : List.of("pants", "jeans")) {
			assertTrue(left.has("bottom", trouser + "@walk1") && right.has("bottom", trouser + "@walk1"), trouser);
		}
		for (String part : List.of("head", "eyes", "iris", "mouth", "brows", "bust", "collar", "arm", "hair_front")) {
			assertFalse(back.parts.containsKey(part), part);
		}
		for (Look.Piece legs : Look.LEGS) {
			for (String frame : List.of("land", "step_l", "step_r")) {
				assertTrue(back.has("legs", legs.id()) && back.has("legs", legs.id() + "@" + frame), legs.id() + " " + frame);
			}
		}
		for (Look.Piece bottom : Look.BOTTOMS) {
			assertTrue(back.has("bottom", bottom.id()), bottom.id());
		}
		for (String frame : List.of("l2", "l1", "r1", "r2", "up", "down")) {
			assertTrue(back.has("hair_back", "default@" + frame), frame);
		}
	}

	@Test
	void sheTurnsHerBackAndComesRoundAgain() {
		assertEquals(Motion.TWIRL, Motion.of("twirl"));
		assertEquals(Motion.TURN, Motion.of("turn"));
		for (Motion motion : Motion.values()) {
			boolean shown = false;
			for (long tick = 0; tick < 80; tick++) {
				shown |= motion.at(tick).turned();
			}
			assertEquals(motion == Motion.TWIRL || motion == Motion.TURN, shown, motion.toString());
			// Every movement begins and ends with her facing the player.
			assertFalse(motion.at(0).turned(), motion.toString());
			assertFalse(motion.at(motion.length() - 1).turned(), motion.toString());
			assertFalse(motion.at(motion.length() + 5L).turned(), motion.toString());
		}
		assertEquals("twirl", Direction.parse("[happy twirl] Ta-da!").direction().move());
		assertEquals("twirl", Direction.parse("[spin] There.").direction().move());
		assertEquals("turn", Direction.parse("[sad turn] Hmph.").direction().move());
		// Without a model she still turns when she is asked to: the scripted answer carries its own tag.
		Direction.Parsed asked = Direction.parse(ScriptedBrain.answer("Sam", "can you turn around for me"));
		assertEquals("turn", asked.direction().move());
		assertEquals("Like this?", asked.text());
	}

	@Test
	void aTurnSwingsHerHairAfterHer() {
		Follow follow = new Follow();
		for (long tick = 0; tick < 60; tick++) {
			follow.step(0, 0, 0, tick, Frames.AT_REST);
		}
		follow.kick(Stage.TURN_KICK);
		Set<String> after = new HashSet<>();
		for (long tick = 60; tick < 90; tick++) {
			after.add(follow.step(0, 0, 0, tick, Frames.AT_REST).back());
		}
		assertTrue(after.contains("r2"), after.toString());
		// And it comes to rest again by itself.
		Frames settled = Frames.REST;
		for (long tick = 90; tick < 216; tick++) {
			settled = follow.step(0, 0, 0, tick, Frames.AT_REST);
		}
		assertEquals(Frames.AT_REST, settled.skirt());
	}

	@Test
	void herSkirtHasEveryFrameItSwingsAndLiftsInAndTheClothAndShortsThatShowWhenItIsUp() {
		List<String> frames = List.of("l1", "l2", "l3", "r1", "r2", "r3", "uph", "up", "downh", "down", "lift1", "lift2", "lift3", "lift4", "lift5");
		for (String skirt : List.of("skirt", "skirt_short", "skirt_long")) {
			for (String frame : frames) {
				assertTrue(body.has("bottom", skirt + "@" + frame), skirt + " " + frame);
			}
			assertTrue(body.has("flare", skirt + "@lift4") && body.has("flare", skirt + "@lift5"), skirt);
			assertFalse(body.has("flare", skirt + "@lift1"), skirt);
		}
		assertTrue(body.order.contains("flare"));
		// The raised cloth is in front of her top and her arms.
		assertTrue(body.order.indexOf("flare") > body.order.indexOf("arm") && body.order.indexOf("flare") > body.order.indexOf("top"));
		for (String seat : List.of("under", "under_tights")) {
			assertTrue(back.has("rear", seat), seat);
			for (String frame : List.of("uph", "up", "d0h", "d1", "d1h", "d2")) {
				assertTrue(back.has("rear", seat + "@" + frame), seat + " " + frame);
			}
		}
		// What she wears under her skirt is drawn right over her top, from every side.
		for (Parts parts : List.of(body, back, left, right)) {
			assertEquals(parts.order.indexOf("top") + 1, parts.order.indexOf("under"), parts.order.toString());
			assertTrue(parts.has("under", "briefs") && parts.has("under", "tights"), parts.order.toString());
		}
	}

	@Test
	void aTwirlTakesHerRoundThroughEverySide() {
		List<Motion.View> seen = new java.util.ArrayList<>();
		for (long tick = 0; tick < Motion.TWIRL.length(); tick++) {
			Motion.View view = Motion.TWIRL.at(tick).view();
			if (seen.isEmpty() || seen.getLast() != view) {
				seen.add(view);
			}
		}
		assertEquals(List.of(Motion.View.FRONT, Motion.View.LEFT, Motion.View.BACK, Motion.View.RIGHT, Motion.View.FRONT), seen);
		// She turns one way all round, so every turn of it swings her hair the same way.
		for (int i = 1; i < seen.size(); i++) {
			assertEquals(Stage.TURN_KICK, Stage.kick(seen.get(i - 1), seen.get(i)), seen.get(i).toString());
		}
		// Turning her back and coming round again swing it one way and then back.
		assertEquals(Stage.TURN_KICK, Stage.kick(Motion.View.FRONT, Motion.View.BACK));
		assertEquals(-Stage.TURN_KICK, Stage.kick(Motion.View.BACK, Motion.View.FRONT));
		assertEquals(-Stage.TURN_KICK, Stage.kick(Motion.View.FRONT, Motion.View.RIGHT));
		assertEquals(-Stage.TURN_KICK, Stage.kick(Motion.View.LEFT, Motion.View.FRONT));
		for (Motion motion : Motion.values()) {
			for (long tick = 0; tick < 80; tick++) {
				Motion.View view = motion.at(tick).view();
				assertTrue(motion == Motion.TWIRL || view == Motion.View.FRONT || view == Motion.View.BACK && motion == Motion.TURN, motion + " " + tick);
			}
		}
	}
}
