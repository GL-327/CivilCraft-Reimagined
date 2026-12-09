package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Puppet.Face;
import com.civilcraft.assistant.Puppet.Glyph;
import com.civilcraft.assistant.Puppet.Pose;
import com.civilcraft.assistant.Puppet.Run;
import com.civilcraft.assistant.StageSheet.Parts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Her look, her parts and how they are put together, against the pictures that are really in the jar. */
class PuppetTest {
	private static final Pose REST = new Pose(Puppet.face(Puppet.REST), Stage.REST_ARMS, null, 0, 0, 0, 0);
	private static Parts body;
	private static Parts face;
	private static Parts back;

	/** One part as the client would draw it. */
	private record Drawn(String part, int x, int lift, int rgb) {
	}

	@BeforeAll
	static void load() throws Exception {
		StageSheet sheet = StageSheet.load();
		body = sheet.body;
		face = sheet.face;
		back = sheet.back;
	}

	private static Pose skirt(String frame) {
		return new Pose(Puppet.face(Puppet.REST), Stage.REST_ARMS, null, 0, 0, 0, 0,
			new Puppet.Frames(Puppet.Frames.AT_REST, Puppet.Frames.AT_REST, Puppet.Frames.AT_REST, frame, Puppet.Frames.AT_REST), "");
	}

	private static List<Glyph> parts(Parts parts, Look look, Pose pose, String part) {
		return Puppet.glyphs(parts, look, pose, Puppet.WHITE).stream().filter(glyph -> parts.parts.get(part) != null
			&& parts.parts.get(part).containsValue(glyph.tile())).toList();
	}

	@Test
	void theRaisedClothOfHerSkirtIsThereOnlyWhileItStandsUpAndOnlyWhereItWasDrawn() {
		Look look = new Look();
		assertEquals(List.of(), parts(body, look, skirt(Puppet.Frames.AT_REST), "flare"));
		assertEquals(List.of(), parts(body, look, skirt("up"), "flare"));
		// A skirt lifted only a little has no cloth standing up in front of her.
		assertEquals(List.of(), parts(body, look, skirt("lift1"), "flare"));
		for (String frame : List.of("lift4", "lift5")) {
			List<Glyph> flare = parts(body, look, skirt(frame), "flare");
			assertEquals(1, flare.size(), frame);
			assertEquals(body.tile("flare", look.bottom + "@" + frame), flare.getFirst().tile(), frame);
		}
		// Shorts have nothing to lift.
		look.bottom = "shorts";
		assertEquals(List.of(), parts(body, look, skirt("lift5"), "flare"));
	}

	@Test
	void fromBehindTheSeatOfHerSkirtGivesWayToWhatSheWearsUnderItOnceItIsLifted() {
		Look look = new Look();
		assertEquals(back.tile("rear", look.bottom), parts(back, look, skirt(Puppet.Frames.AT_REST), "rear").getFirst().tile());
		assertEquals(back.tile("rear", look.bottom), parts(back, look, skirt("up"), "rear").getFirst().tile());
		// Lifted a little, the skirt drawn on its own shows where the seat was.
		assertEquals(List.of(), parts(back, look, skirt("lift1"), "rear"));
		assertEquals(List.of(), parts(back, look, skirt("lift2"), "rear"));
		for (String frame : List.of("lift3", "lift4", "lift5")) {
			assertEquals(back.tile("rear", "under"), parts(back, look, skirt(frame), "rear").getFirst().tile(), frame);
		}
	}

	/** Follows the glyphs the way the client does: where the cursor ends, and where each part was drawn. */
	private static int walk(Parts parts, List<Run> runs, List<Drawn> drawn) {
		Map<Integer, String> names = new HashMap<>();
		parts.parts.forEach((part, forms) -> forms.values().forEach(tile -> names.put(tile, part)));
		int cursor = 0;
		for (Run run : runs) {
			for (char glyph : run.glyphs().toCharArray()) {
				if (glyph >= Puppet.FIRST) {
					int at = glyph - Puppet.FIRST;
					drawn.add(new Drawn(names.get(at % Puppet.PER_LIFT), cursor, parts.lifts.get(at / Puppet.PER_LIFT), run.rgb()));
					cursor += parts.advance;
				} else if (glyph >= Puppet.LEFT) {
					cursor -= 1 << (glyph - Puppet.LEFT);
				} else {
					cursor += 1 << (glyph - Puppet.RIGHT);
				}
			}
		}
		return cursor;
	}

	private static List<Drawn> draw(Parts parts, Look look, Pose pose, int origin, int end) {
		List<Drawn> drawn = new ArrayList<>();
		assertEquals(end, walk(parts, Puppet.runs(parts, Puppet.glyphs(parts, look, pose, Puppet.WHITE), origin, end), drawn));
		return drawn;
	}

	@Test
	void everythingSheCanBeToldToDoHasAPicture() {
		for (Parts parts : List.of(body, face)) {
			for (String name : List.of("smile", "happy", "laugh", "soft", "smug", "worried", "sad", "surprised", "shy", "wink", "think", "serious", "sleepy",
				"glitch")) {
				Face made = Puppet.face(name);
				assertTrue(parts.has("eyes", made.eyes()), name + " eyes " + made.eyes());
				assertTrue(parts.has("mouth", made.mouth()), name + " mouth " + made.mouth());
				assertTrue(parts.has("brows", made.brows()), name + " brows " + made.brows());
			}
			assertTrue(parts.has("mouth", "small") && parts.has("mouth", "open"), "the mouths she talks with");
			assertTrue(parts.has("eyes", "closed"), "the blink");
			assertTrue(parts.has("head", "plain") && parts.has("head", "blush"));
		}
		for (String arms : List.of("wave", "chest", "hips", "cheek", "think", "cheer", "clasp", "side")) {
			assertTrue(body.has("top", "blouse/" + arms) && body.has("hand", arms), arms);
		}
		for (String sign : List.of("heart", "sweat", "question", "exclaim", "dots")) {
			assertTrue(body.has("emote", sign), sign);
		}
		for (Look.Piece piece : Look.BOTTOMS) {
			assertTrue(body.has("bottom", piece.id()), piece.id());
		}
		for (Look.Piece piece : Look.LEGS) {
			assertTrue(body.has("legs", piece.id()), piece.id());
		}
		assertTrue(body.lifts.contains(-3) && body.lifts.contains(3));
	}

	@Test
	void sheIsStackedFromTheBackAndWearsThePlayersColours() {
		Look look = new Look();
		look.hair = 0x112233;
		look.eyes = 0x445566;
		List<Drawn> drawn = draw(body, look, REST, 73, 0);
		List<String> order = drawn.stream().map(Drawn::part).toList();
		// No sign is made and her skirt is down, so neither the sign nor the raised cloth of her skirt is drawn.
		assertEquals(body.order.stream().filter(part -> !part.equals("emote") && !part.equals("flare")).toList(), order);
		for (Drawn part : drawn) {
			// Every part starts at her place, so the parts lie exactly on top of each other.
			assertEquals(73, part.x(), part.part());
			assertEquals(0, part.lift(), part.part());
			int expected = switch (part.part()) {
				case "hair_back", "hair_front", "brows" -> 0x112233;
				case "iris" -> 0x445566;
				default -> Puppet.WHITE;
			};
			assertEquals(expected, part.rgb(), part.part());
		}
	}

	@Test
	void aSignShowsOnlyWhileSheMakesIt() {
		Pose loving = new Pose(Puppet.face("happy"), "cheer", "heart", 0, 0, 0, 0);
		assertTrue(draw(body, new Look(), loving, 0, 0).stream().anyMatch(part -> part.part().equals("emote")));
		// Eyes shut in a smile have no iris to draw.
		assertFalse(draw(body, new Look(), loving, 0, 0).stream().anyMatch(part -> part.part().equals("iris")));
	}

	@Test
	void breathingMovesHerUpperBodyANodMovesHerHeadAndAHopMovesAllOfHer() {
		for (Drawn part : draw(body, new Look(), new Pose(Puppet.face("soft"), "clasp", null, 0, 1, 0, 0), 10, 0)) {
			assertEquals(body.group.get(part.part()).equals("lower") ? 0 : 1, part.lift(), part.part());
		}
		for (Drawn part : draw(body, new Look(), new Pose(Puppet.face("soft"), "clasp", null, 0, 0, 1, 2), 10, 0)) {
			boolean head = body.group.get(part.part()).equals("head");
			assertEquals(head ? 2 : 0, part.lift(), part.part());
			assertEquals(head ? 11 : 10, part.x(), part.part());
		}
		for (Drawn part : draw(body, new Look(), new Pose(Puppet.face("soft"), "clasp", null, -3, 0, 0, 0), 10, 0)) {
			assertEquals(-3, part.lift(), part.part());
		}
	}

	@Test
	void whatNobodyDrewFallsBackOrIsLeftOut() {
		Look odd = new Look();
		odd.bottom = "kilt";
		odd.legs = "stilts";
		List<Drawn> drawn = draw(body, odd, new Pose(Puppet.face("no such face"), "juggling", "confetti", 0, 0, 0, 0), 0, 0);
		List<String> parts = drawn.stream().map(Drawn::part).toList();
		assertTrue(parts.contains("bottom") && parts.contains("legs") && parts.contains("top") && parts.contains("eyes"));
		// Arms nobody drew are her arms at her sides, hands and all. A sign nobody drew is left out.
		assertTrue(parts.contains("hand"));
		assertFalse(parts.contains("emote"));
	}

	@Test
	void theSidebarPortraitTakesOneTileOfRoomAndGoesDimWhileSheIsOut() {
		Look look = new Look();
		List<Drawn> drawn = draw(face, look, new Pose(Puppet.face("happy"), "side", null, 0, 0, 0, 0), 0, face.advance);
		assertEquals(face.order.stream().filter(part -> !part.equals("iris") && !part.equals("glint")).toList(), drawn.stream().map(Drawn::part).toList());
		assertEquals(Puppet.WHITE, Puppet.times(Puppet.WHITE, Puppet.WHITE));
		assertEquals(0x804020, Puppet.times(0x804020, Puppet.WHITE));
		assertEquals(0x402010, Puppet.times(0x804020, 0x808080) & 0xFEFEFE);
		List<Glyph> dim = Puppet.glyphs(face, look, REST, Stage.DIMMED);
		assertTrue(dim.stream().allMatch(glyph -> glyph.rgb() != Puppet.WHITE));
	}

	@Test
	void theStepsAddUpToTheDistance() {
		assertEquals("", Puppet.steps(0));
		for (int distance : new int[] {1, -1, 2, 7, -61, 100, 139, -200, 512, 1023, -1023}) {
			int cursor = 0;
			for (char glyph : Puppet.steps(distance).toCharArray()) {
				cursor += glyph >= Puppet.LEFT ? -(1 << (glyph - Puppet.LEFT)) : 1 << (glyph - Puppet.RIGHT);
			}
			assertEquals(distance, cursor);
		}
	}

	@Test
	void sheBlinksAndHerMouthMovesWhileSheTalks() {
		Face soft = Puppet.face("soft");
		assertEquals("closed", Stage.pose(soft, true, -1, "clasp", null, Motion.STILL).face().eyes());
		assertEquals("half", Stage.pose(soft, false, -1, "clasp", null, Motion.STILL).face().eyes());
		// Eyes already shut in a smile stay as they are.
		assertEquals("happy", Stage.pose(Puppet.face("happy"), true, -1, "clasp", null, Motion.STILL).face().eyes());
		List<String> mouths = new ArrayList<>();
		for (long tick = 0; tick < 12; tick += 3) {
			mouths.add(Stage.pose(soft, false, tick, "clasp", null, Motion.STILL).face().mouth());
		}
		assertEquals(List.of("small", "open", "small", soft.mouth()), mouths);
		assertEquals(soft.mouth(), Stage.pose(soft, false, -1, "clasp", null, Motion.STILL).face().mouth());
	}

	@Test
	void herMovementsEndAndStayInsideWhatTheFontCanDraw() {
		assertEquals(Motion.IDLE, Motion.of("no such move"));
		assertEquals(Motion.IDLE, Motion.of(null));
		assertEquals(Motion.HOP, Motion.of("hop"));
		assertFalse(Motion.IDLE.over(1_000_000));
		assertFalse(Motion.HOP.over(13));
		assertTrue(Motion.HOP.over(14));
		assertEquals(-3, Motion.HOP.at(4).all());
		assertEquals(Motion.STILL, Motion.HOP.at(500));
		for (Motion motion : Motion.values()) {
			for (long tick = 0; tick < 80; tick++) {
				Motion.Step step = motion.at(tick);
				int most = Math.abs(step.all()) + Math.abs(step.upper()) + Math.abs(step.headY());
				assertTrue(most <= 3, motion + " at " + tick);
			}
		}
	}

	@Test
	void sheSlidesInAndTalksAsLongAsTheLineTakes() {
		assertEquals(Stage.SLIDE, Stage.slide(0, -1));
		assertEquals(0, Stage.slide(Stage.ENTER_TICKS, -1));
		assertEquals(0, Stage.slide(500, 0));
		assertEquals(Stage.SLIDE, Stage.slide(500, Stage.EXIT_TICKS));
		assertEquals(Stage.MIN_TALK_TICKS, Stage.talkTicks(3));
		assertEquals(90, Stage.talkTicks(60));
		assertEquals(Stage.MAX_TALK_TICKS, Stage.talkTicks(400));
	}

	@Test
	void herLookInColoursAndInWords() {
		assertEquals(OptionalInt.of(0xB98CE0), Look.colour("lilac", Look.HAIR));
		assertEquals(OptionalInt.of(0x5AA8FF), Look.colour(" #5AA8FF ", Look.EYES));
		assertEquals(OptionalInt.of(0x5AA8FF), Look.colour("5aa8ff", Look.EYES));
		assertTrue(Look.colour("#12", Look.HAIR).isEmpty());
		assertTrue(Look.colour("zzzzzz", Look.HAIR).isEmpty());
		// Hair too dark to see is lifted, with its hue kept.
		assertEquals(OptionalInt.of(0x585858), Look.colour("#000000", Look.HAIR));
		assertEquals(0x580000, Look.readable(0x200000));
		assertEquals(0xB98CE0, Look.readable(0xB98CE0));
		assertEquals("0a0b0c", Look.hex(0x0A0B0C));
		assertEquals("lilac", Look.nameOf(0xBA8DE1, Look.HAIR));
		assertEquals("lilac hair and pink eyes, a blouse, a skirt and thigh-high stockings", new Look().describe());
		Look other = new Look();
		other.bottom = "shorts";
		other.legs = "bare";
		other.eyes = 0x5AA8FF;
		assertEquals("lilac hair and blue eyes, a blouse, shorts and bare legs", other.describe());
		other.top = "tube";
		assertEquals("lilac hair and blue eyes, a tube top, shorts and bare legs", other.describe());
		// The pieces kept for staff say so, and what a new player is given is not one of them.
		assertTrue(Look.TOPS.stream().anyMatch(Look.Piece::staff));
		assertFalse(Look.TOPS.getFirst().staff());
	}
}
