package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Motion.View;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Her walking, her places beside the hotbar and the pictures she is drawn from facing each way. No server, no pictures from the jar. */
class WalkTest {
	private static Walk.Gait gait(int frames, int stride, boolean nearFirst, boolean halves) {
		List<String> legs = IntStream.rangeClosed(1, frames).mapToObj(n -> "walk" + n).toList();
		return new Walk.Gait(legs, stride, nearFirst, true, halves);
	}

	/** A list of parts with a body, a face and, if given, a set seen from the left. */
	private static StageSheet sheet(String left) {
		String set = "{\"advance\": 60, \"lifts\": [0], \"order\": [\"legs\"], \"parts\": {\"legs\": {\"thigh_highs\": 0}}}";
		return StageSheet.parse("{\"body\": " + set + ", \"face\": " + set + (left == null ? "" : ", \"left\": " + left) + "}");
	}

	@Test
	void sheCoversTheWholeWayAndEndsExactlyOnHerTarget() {
		for (int to : new int[] {1, 37, 150, -260, -333}) {
			Walk walk = new Walk(0, to, gait(8, 70, true, true));
			assertEquals(0, walk.at(0).x());
			int last = 0;
			for (long tick = 0; tick < walk.ticks(); tick++) {
				int x = walk.at(tick).x();
				// She only ever goes towards her target, and never past it.
				assertTrue(Math.abs(x) >= Math.abs(last) && Math.abs(x) <= Math.abs(to), to + " at " + tick);
				last = x;
			}
			assertTrue(walk.over(walk.ticks()));
			assertFalse(walk.over(walk.ticks() - 1));
			assertEquals(to, walk.at(walk.ticks()).x());
			assertEquals(to, walk.at(walk.ticks() + 100).x());
		}
		Walk none = new Walk(30, 30, gait(4, 70, true, false));
		assertEquals(0, none.ticks());
		assertEquals(30, none.at(0).x());
	}

	@Test
	void herLegsGoThroughTheirPicturesInOrderAtTheRightPace() {
		assertEquals(2, gait(8, 70, true, true).frameTicks());
		assertEquals(3, gait(6, 70, true, true).frameTicks());
		assertEquals(4, gait(4, 70, true, true).frameTicks());
		for (int frames : new int[] {4, 6, 8}) {
			Walk.Gait gait = gait(frames, 70, true, true);
			Walk walk = new Walk(0, 1000, gait);
			for (long tick = 0; tick < 3L * gait.cycleTicks(); tick++) {
				assertEquals("walk" + (tick / gait.frameTicks() % frames + 1), walk.at(tick).legs(), frames + " at " + tick);
			}
		}
		// Arrived, she stands.
		Walk walk = new Walk(0, 20, gait(8, 70, true, true));
		assertEquals(Puppet.Frames.AT_REST, walk.at(walk.ticks()).legs());
		assertNull(walk.at(walk.ticks()).arms());
	}

	@Test
	void eachPictureCarriesHerHerShareOfTheStrideSoHerFeetDoNotSlide() {
		for (int frames : new int[] {4, 6, 8}) {
			for (int stride : new int[] {64, 70, 76}) {
				Walk.Gait gait = gait(frames, stride, true, false);
				Walk walk = new Walk(0, 10 * stride, gait);
				for (int picture = 0; picture <= 3 * frames; picture++) {
					int x = walk.at((long) picture * gait.frameTicks()).x();
					assertEquals(Math.round(picture * (double) stride / frames), x, frames + " " + stride + " " + picture);
				}
				// One whole cycle is exactly one stride.
				assertEquals(stride, walk.at(gait.cycleTicks()).x());
			}
		}
	}

	@Test
	void sheFacesTheWayShesGoingAndTheFrontWhenSheArrives() {
		Walk left = new Walk(0, -260, gait(8, 70, true, true));
		assertEquals(View.LEFT, left.view());
		assertEquals(View.LEFT, left.at(0).view());
		assertEquals(View.LEFT, left.at(left.ticks() - 1).view());
		assertEquals(View.FRONT, left.at(left.ticks()).view());
		Walk right = new Walk(-260, 0, gait(8, 70, true, true));
		assertEquals(View.RIGHT, right.view());
		assertEquals(View.RIGHT, right.at(5).view());
	}

	@Test
	void sheIsLowestAsAFootComesDownAndHighestOnThePassingStep() {
		List<Integer> eight = new ArrayList<>();
		List<Integer> six = new ArrayList<>();
		List<Integer> four = new ArrayList<>();
		for (int frame = 0; frame < 8; frame++) {
			eight.add(Walk.rise(gait(8, 70, true, true), frame));
		}
		for (int frame = 0; frame < 6; frame++) {
			six.add(Walk.rise(gait(6, 70, true, true), frame));
		}
		for (int frame = 0; frame < 4; frame++) {
			four.add(Walk.rise(gait(4, 70, true, true), frame));
		}
		assertEquals(List.of(0, 0, -1, 0, 0, 0, -1, 0), eight);
		assertEquals(List.of(0, -1, -1, 0, -1, -1), six);
		assertEquals(List.of(0, -1, 0, -1), four);
	}

	@Test
	void herNearArmSwingsAgainstHerNearLeg() {
		List<String> eight = new ArrayList<>();
		List<String> other = new ArrayList<>();
		List<String> four = new ArrayList<>();
		for (int frame = 0; frame < 8; frame++) {
			eight.add(Walk.arm(gait(8, 70, true, true), frame));
			other.add(Walk.arm(gait(8, 70, false, true), frame));
		}
		for (int frame = 0; frame < 4; frame++) {
			four.add(Walk.arm(gait(4, 70, true, false), frame));
		}
		// Her near leg forward in the first picture: her near arm is back there, forward half way through, at her side between.
		assertEquals(List.of("swing_b", "swing_bh", "side", "swing_fh", "swing_f", "swing_fh", "side", "swing_bh"), eight);
		assertEquals(List.of("swing_f", "swing_fh", "side", "swing_bh", "swing_b", "swing_bh", "side", "swing_fh"), other);
		// Without the half way pictures she uses the three there are.
		assertEquals(List.of("swing_b", "side", "swing_f", "side"), four);
		Walk walk = new Walk(0, 500, gait(4, 70, true, false));
		assertEquals("swing_b", walk.at(0).arms());
		assertEquals(-1, walk.at(4).rise());
	}

	@Test
	void howSheWalksIsReadFromThePicturesOfHerFromTheSide() {
		StageSheet sheet = sheet("{\"advance\": 60, \"lifts\": [0], \"order\": [\"legs\", \"arm\"], \"stride\": 64, \"near_first\": false, \"parts\": "
			+ "{\"legs\": {\"thigh_highs@walk1\": 0, \"thigh_highs@walk2\": 1, \"thigh_highs@walk3\": 2, \"thigh_highs@walk4\": 3, "
			+ "\"thigh_highs@walk5\": 4, \"thigh_highs@walk6\": 5, \"socks@walk7\": 6}, \"arm\": {\"blouse/side\": 7, \"blouse/swing_f\": 8}}}");
		Walk.Gait gait = Walk.Gait.of(sheet.left);
		assertEquals(List.of("walk1", "walk2", "walk3", "walk4", "walk5", "walk6"), gait.legs());
		assertEquals(64, gait.stride());
		assertFalse(gait.nearFirst());
		assertTrue(gait.arms());
		assertFalse(gait.halves());
		// Nobody drew her walking from the front, and nothing from the right.
		assertNull(Walk.Gait.of(sheet.body));
		assertNull(Walk.Gait.of(sheet.right));
	}

	@Test
	void whereNobodyDrewHerFromASideSheIsDrawnFromTheFront() {
		StageSheet plain = sheet(null);
		assertTrue(plain.left.empty() && plain.right.empty() && plain.back.empty());
		for (View view : View.values()) {
			assertSame(plain.body, Stage.parts(plain, view), view.toString());
		}
		StageSheet left = sheet("{\"advance\": 60, \"lifts\": [0], \"order\": [\"legs\"], \"parts\": {\"legs\": {\"thigh_highs@walk1\": 0}}}");
		assertSame(left.left, Stage.parts(left, View.LEFT));
		assertSame(left.body, Stage.parts(left, View.RIGHT));
		assertSame(left.body, Stage.parts(left, View.FRONT));
		// A set that does not say how far she strides or which leg leads gets the usual.
		assertEquals(70, left.left.stride);
		assertTrue(left.left.nearFirst);
		// The real list of parts reads, with or without the sides in it.
		assertTrue(Stage.parts(Stage.sheet(), View.LEFT) != null);
	}

	@Test
	void sheStandsOnEitherSideOfTheHotbarAndNoFurtherThanSheMayRoam() {
		assertEquals(-260, Stage.MIRROR);
		assertFalse(Stage.onLeft(0));
		assertFalse(Stage.onLeft(60));
		assertTrue(Stage.onLeft(Stage.MIRROR));
		assertTrue(Stage.onLeft(Stage.MIRROR - 60));
		assertEquals(60, Stage.keep(100, 60, true));
		assertEquals(0, Stage.keep(-5, 60, true));
		assertEquals(-320, Stage.keep(-400, 60, true));
		assertEquals(-260, Stage.keep(-200, 60, true));
		// Not allowed across, she is brought back to her own side.
		assertEquals(0, Stage.keep(-300, 60, false));
		assertEquals(0, Stage.keep(40, 0, true));
		// Across is the mirror image of where she stands.
		assertEquals(-260, Stage.across(0, 60, true));
		assertEquals(-320, Stage.across(60, 60, true));
		assertEquals(60, Stage.across(-320, 60, true));
		assertEquals(0, Stage.across(-260, 0, true));
		assertEquals(30, Stage.across(30, 60, false));
		// Wandering keeps her on her own side unless she goes across.
		assertEquals(60, Stage.wanderTo(30, 60, true, false, 1.0));
		assertEquals(0, Stage.wanderTo(30, 60, true, false, 0.0));
		assertEquals(-320, Stage.wanderTo(30, 60, true, true, 0.0));
		assertEquals(-260, Stage.wanderTo(-300, 60, true, false, 1.0));
		assertEquals(30, Stage.wanderTo(-300, 60, true, true, 0.5));
		assertEquals(0, Stage.wanderTo(30, 60, false, true, 0.0));
		assertEquals(0, Stage.wanderTo(30, 0, true, false, 0.7));
		for (double where = 0; where <= 1; where += 0.05) {
			int place = Stage.wanderTo(10, 60, true, false, where);
			assertTrue(place >= 0 && place <= 60, String.valueOf(where));
		}
		// From the other side of the hotbar, what the player looks at is the other way.
		assertEquals("r", Stage.glance("l", true));
		assertEquals("l", Stage.glance("r", true));
		assertEquals("", Stage.glance("", true));
		assertEquals("l", Stage.glance("l", false));
	}

	@Test
	void airComesUpUnderHerOnlyOnceHerPlayerIsReallyFalling() {
		assertEquals(0, Stage.draught(0));
		assertEquals(0, Stage.draught(2.5));
		assertEquals(0.5, Stage.draught(6.75), 1e-9);
		assertEquals(1, Stage.draught(11));
		assertEquals(1, Stage.draught(40));
		for (double fallen = 0.5; fallen < 12; fallen += 0.5) {
			assertTrue(Stage.draught(fallen) >= Stage.draught(fallen - 0.5));
		}
	}

	@Test
	void aReplyCanSendHerWalking() {
		assertEquals("cross", Direction.parse("[happy cross] On my way.").direction().move());
		assertEquals("home", Direction.parse("[soft home] Back to my spot.").direction().move());
		assertEquals("wander", Direction.parse("[smile wander] Just stretching my legs.").direction().move());
		assertEquals("wander", Direction.parse("[walk] Hm.").direction().move());
		assertEquals("[happy cross] ", Direction.of("happy", null, "cross", null, null).tag());
		assertTrue(Stage.WALKS.containsAll(List.of("wander", "cross", "home")));
		// None of them is a movement on the spot.
		for (String move : Stage.WALKS) {
			assertEquals(Motion.IDLE, Motion.of(move));
		}
		Direction.Parsed asked = Direction.parse(ScriptedBrain.answer("Sam", "can you come over to the other side"));
		assertEquals("cross", asked.direction().move());
		assertEquals("home", Direction.parse(ScriptedBrain.answer("Sam", "go back to your spot")).direction().move());
	}

	@Test
	void sheNeverComesToRestInFrontOfTheHotbar() {
		// On either side she may stop where she is.
		for (int place : new int[] {0, 30, 60, Stage.MIRROR, Stage.MIRROR - 40}) {
			assertEquals(place, Stage.restAt(place));
		}
		// Between them she walks on to the nearer side.
		assertEquals(0, Stage.restAt(-1));
		assertEquals(0, Stage.restAt(Stage.MIRROR / 2 + 1));
		assertEquals(Stage.MIRROR, Stage.restAt(Stage.MIRROR / 2 - 1));
		assertEquals(Stage.MIRROR, Stage.restAt(Stage.MIRROR + 1));
		for (int place = Stage.MIRROR + 1; place < 0; place++) {
			int rest = Stage.restAt(place);
			assertTrue(rest == 0 || rest == Stage.MIRROR, "from " + place);
			assertTrue(Math.abs(rest - place) <= -Stage.MIRROR / 2, "from " + place);
		}
	}
}
