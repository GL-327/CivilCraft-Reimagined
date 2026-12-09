package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Puppet.Frames;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class FollowTest {
	/** She stands for this long first, as she does in the game. It ends between two breaths, so a breath does not blur what follows. */
	private static final int LEAD = 60;

	/** Her soft parts through one movement and a while after it. */
	private static List<Frames> play(Follow follow, Motion motion, int after) {
		for (long tick = 0; tick < LEAD; tick++) {
			follow.step(0, 0, 0, tick, Frames.AT_REST);
		}
		List<Frames> out = new ArrayList<>();
		for (long tick = 0; tick < motion.length() + after; tick++) {
			Motion.Step step = motion.at(tick);
			out.add(follow.step(step.x(), step.all() + step.upper(), step.headX(), LEAD + tick, step.legs()));
		}
		return out;
	}

	private static List<String> of(List<Frames> frames, Function<Frames, String> part) {
		return frames.stream().map(part).toList();
	}

	@Test
	void aSpringIsLeftBehindSwingsPastAndSettles() {
		Spring spring = new Spring(1.3, 0.3);
		assertEquals(0, spring.follow(0));
		double first = spring.follow(10);
		assertTrue(first < -5, "left behind when the point moves away");
		double furthestPast = 0;
		double last = first;
		for (int tick = 0; tick < 100; tick++) {
			last = spring.follow(10);
			furthestPast = Math.max(furthestPast, last);
		}
		assertTrue(furthestPast > 0.5, "it swings past the point");
		assertTrue(Math.abs(last) < 0.05, "and comes to rest on it");
		spring.still();
		assertEquals(0, spring.follow(-40));
	}

	@Test
	void aHopSendsHerBustDownThenUpThenDownAgainAsSheLands() {
		List<String> bust = of(play(new Follow(), Motion.HOP, 50), Frames::bust);
		int down = bust.indexOf("d1");
		int up = bust.indexOf("up");
		int landing = bust.indexOf("d2");
		assertTrue(down >= 0 && down < 6, "left below as she goes up: " + bust);
		assertTrue(up > down && up < 14, "floating as she comes down: " + bust);
		assertTrue(landing > up && landing < 22, "pressed down as she lands: " + bust);
		// It is over soon after: what is left is her breathing.
		assertTrue(Set.of(Frames.AT_REST, "uph", "up").containsAll(bust.subList(bust.size() - 15, bust.size())), bust.toString());
	}

	@Test
	void herHairAndHerSkirtLiftAtTheTopOfAHopAndHerLegsTakeTheLanding() {
		List<Frames> frames = play(new Follow(), Motion.HOP, 30);
		assertTrue(of(frames, Frames::back).contains("up"));
		assertTrue(of(frames, Frames::back).contains("down"));
		assertTrue(of(frames, Frames::front).contains("up"));
		assertTrue(of(frames, Frames::skirt).contains("up"));
		assertTrue(of(frames, Frames::legs).contains("land"));
		assertEquals(Frames.AT_REST, frames.getLast().legs());
		List<String> skipping = of(play(new Follow(), Motion.SKIP, 0), Frames::legs);
		assertTrue(skipping.contains("step_l") && skipping.contains("step_r") && skipping.contains("land"));
	}

	@Test
	void standingStillSheBreathesAndTheEndsOfHerHairStir() {
		Follow follow = new Follow();
		Set<String> bust = new HashSet<>();
		Set<String> back = new HashSet<>();
		Set<String> rest = new HashSet<>();
		for (long tick = 0; tick < 300; tick++) {
			Frames frames = follow.step(0, 0, 0, tick, Frames.AT_REST);
			bust.add(frames.bust());
			back.add(frames.back());
			rest.add(frames.front());
			rest.add(frames.skirt());
		}
		assertEquals(Set.of(Frames.AT_REST, "uph", "up"), bust);
		assertEquals(Set.of(Frames.AT_REST, "l1", "r1"), back);
		assertEquals(Set.of(Frames.AT_REST), rest);
	}

	@Test
	void aShakeOfHerHeadSwingsHerHairBothWaysAndLeavesTheRestAlone() {
		List<Frames> frames = play(new Follow(), Motion.SHAKE, 20);
		List<String> back = of(frames, Frames::back);
		assertTrue(back.contains("l1") && back.contains("r1"), back.toString());
		assertEquals(Set.of(Frames.AT_REST), new HashSet<>(of(frames, Frames::skirt)));
	}

	@Test
	void sheStartsFromRestWhereverSheAppears() {
		Follow follow = new Follow();
		assertEquals(Frames.REST, follow.step(40, 0, 0, 0, Frames.AT_REST));
		for (long tick = 1; tick < 6; tick++) {
			follow.step(40 - 6 * tick, -2, 0, tick, Frames.AT_REST);
		}
		follow.still();
		assertEquals(Frames.REST, follow.step(-30, 3, 0, 0, Frames.AT_REST));
	}

	@Test
	void theFramesAreNamedTheWayHerPicturesAre() {
		assertEquals("up", Follow.bustFrame(-0.9));
		assertEquals("uph", Follow.bustFrame(-0.5));
		assertEquals(Frames.AT_REST, Follow.bustFrame(0));
		assertEquals("d0h", Follow.bustFrame(0.5));
		assertEquals("d1", Follow.bustFrame(1));
		assertEquals("d1h", Follow.bustFrame(1.3));
		assertEquals("d2", Follow.bustFrame(2));
		assertEquals("l4", Follow.backFrame(-2.2, 0));
		assertEquals("l2", Follow.backFrame(-1.1, 0));
		assertEquals("r1", Follow.backFrame(0.5, 0));
		assertEquals(Frames.AT_REST, Follow.backFrame(0.2, 0));
		assertEquals("uph", Follow.backFrame(0.4, -1.5));
		assertEquals("up", Follow.backFrame(0.4, -2));
		assertEquals("downh", Follow.backFrame(0.4, 1.5));
		assertEquals("down", Follow.backFrame(0.4, 2));
		// A strong swing wins over a weak toss.
		assertEquals("r4", Follow.backFrame(2.5, -1.2));
		assertEquals("uph", Follow.frontFrame(0, -1.5));
		assertEquals("up", Follow.frontFrame(0, -2.5));
		assertEquals(Frames.AT_REST, Follow.frontFrame(0.6, 0));
		assertEquals("r2", Follow.frontFrame(3, 0));
		assertEquals("l1", Follow.skirtFrame(-1, 0));
		assertEquals("l2", Follow.skirtFrame(-2, 0));
		assertEquals("uph", Follow.skirtFrame(0, -1));
		assertEquals("up", Follow.skirtFrame(0, -2));
	}

	@Test
	void herSkirtSwingsThreeStepsEachWayAndLiftsInFiveMore() {
		assertEquals("l3", Follow.skirtFrame(-4, 0));
		assertEquals("r1", Follow.skirtFrame(1, 0));
		assertEquals("r3", Follow.skirtFrame(3, 0));
		assertEquals("downh", Follow.skirtFrame(0, 1.5));
		assertEquals("down", Follow.skirtFrame(0, 2));
		assertEquals("lift1", Follow.skirtFrame(0, -3));
		assertEquals("lift2", Follow.skirtFrame(0, -4));
		assertEquals("lift3", Follow.skirtFrame(0, -5));
		assertEquals("lift4", Follow.skirtFrame(0, -6.5));
		assertEquals("lift5", Follow.skirtFrame(0, -8));
		// A strong swing to one side wins over a small lift.
		assertEquals("r3", Follow.skirtFrame(4, -3));
		assertTrue(Follow.lifted("lift1") && !Follow.lifted("up") && !Follow.lifted(Frames.AT_REST));
		assertTrue(Follow.bared("lift3") && Follow.bared("lift5"));
		assertTrue(!Follow.bared("lift2") && !Follow.bared("up") && !Follow.bared("l3"));
	}

	/** The number of the lift of a skirt frame, or 0 when it is not lifted. */
	private static int lift(String skirt) {
		return Follow.lifted(skirt) ? skirt.charAt(4) - '0' : 0;
	}

	@Test
	void aDraughtFromBelowLiftsHerSkirtUntilSheHoldsItDownAndSheLetsGoWhenItStops() {
		Follow follow = new Follow(new SplittableRandom(7));
		for (long tick = 0; tick < LEAD; tick++) {
			follow.step(0, 0, 0, tick, Frames.AT_REST);
		}
		List<String> rising = new ArrayList<>();
		for (long tick = LEAD; tick < LEAD + 60; tick++) {
			rising.add(follow.step(0, 0, 0, tick, Frames.AT_REST, 1).skirt());
		}
		int first = rising.indexOf("lift1");
		assertTrue(first >= 0, rising.toString());
		// On the way up it goes from one lift to the next and never back down, until she catches it.
		int caught = first;
		while (Follow.lifted(rising.get(caught))) {
			assertTrue(caught == first || lift(rising.get(caught)) >= lift(rising.get(caught - 1)), rising.toString());
			caught++;
		}
		assertTrue(caught - first <= Follow.REACT_TO, rising.toString());
		// Held, it stays pressed down however long the air goes on.
		assertTrue(follow.holding());
		assertTrue(Set.of("down", "downh", Frames.AT_REST).containsAll(rising.subList(caught, rising.size())), rising.toString());
		List<String> falling = new ArrayList<>();
		for (long tick = LEAD + 60; tick < LEAD + 200; tick++) {
			falling.add(follow.step(0, 0, 0, tick, Frames.AT_REST, 0).skirt());
		}
		assertTrue(falling.stream().noneMatch(Follow::lifted), falling.toString());
		assertFalse(follow.holding());
		assertEquals(Set.of(Frames.AT_REST), new HashSet<>(falling.subList(falling.size() - 30, falling.size())), falling.toString());
	}

	@Test
	void anOrdinaryHopATwirlOrATurnLiftsHerSkirtNoHigherThanUp() {
		for (Motion motion : List.of(Motion.HOP, Motion.JUMP, Motion.BOUNCE, Motion.SKIP, Motion.TWIRL, Motion.TURN, Motion.STRETCH)) {
			for (Frames frames : play(new Follow(), motion, 40)) {
				assertFalse(Follow.lifted(frames.skirt()), motion + " " + frames.skirt());
			}
		}
		// A turn kicks hardest of all, and still not past up.
		Follow follow = new Follow();
		follow.step(0, 0, 0, 0, Frames.AT_REST);
		follow.kick(Stage.TURN_KICK);
		follow.kick(-Stage.TURN_KICK);
		for (long tick = 1; tick < 60; tick++) {
			assertFalse(Follow.lifted(follow.step(0, -3, 0, tick, Frames.AT_REST).skirt()));
		}
	}

	@Test
	void aGustLiftsHerSkirtNoHigherThanUpAndItComesDownByItself() {
		Follow follow = new Follow();
		for (long tick = 0; tick < LEAD; tick++) {
			follow.step(0, 0, 0, tick, Frames.AT_REST);
		}
		follow.gust(0.3);
		follow.blast(1, 1);
		List<String> skirt = new ArrayList<>();
		for (long tick = LEAD; tick < LEAD + 120; tick++) {
			skirt.add(follow.step(0, 0, 0, tick, Frames.AT_REST).skirt());
		}
		assertTrue(skirt.contains("up"), skirt.toString());
		assertTrue(skirt.stream().noneMatch(Follow::lifted), skirt.toString());
		assertEquals(Frames.AT_REST, skirt.getLast(), skirt.toString());
		// Before it was ever placed, a gust does nothing.
		Follow fresh = new Follow();
		fresh.gust(5);
		assertEquals(Frames.REST, fresh.step(0, 0, 0, 0, Frames.AT_REST));
	}
}
