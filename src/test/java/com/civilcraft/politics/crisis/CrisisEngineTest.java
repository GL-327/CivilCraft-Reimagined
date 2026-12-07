package com.civilcraft.politics.crisis;

import static com.civilcraft.politics.crisis.CrisisEngine.DAY;
import static com.civilcraft.politics.crisis.CrisisEngine.HOUR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.Json;
import com.civilcraft.politics.crisis.CrisisEngine.Step;
import com.civilcraft.politics.crisis.CrisisEngine.World;
import com.civilcraft.world.season.Season;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CrisisEngineTest {
	static final long T0 = 100 * DAY;
	/** A world where nothing is wrong. */
	static final World CALM = new World(0, 0, 1_000_000, 5_000);

	CrisisState state;
	CrisisEngine engine;
	double roll = 0.5;

	@BeforeEach
	void setUp() {
		state = new CrisisState();
		engine = new CrisisEngine(state, rollSource());
	}

	private RandomGenerator rollSource() {
		return new java.util.Random() {
			@Override
			public double nextDouble() {
				return roll;
			}
		};
	}

	@Test
	void blightStartsOnItsDailyRollInBloomtideAndEmberfallOnly() {
		roll = 0.04;
		assertEquals(CrisisType.BLIGHT, engine.rollDaily(T0, Season.BLOOMTIDE));
		engine = new CrisisEngine(new CrisisState(), rollSource());
		assertNull(engine.rollDaily(T0, Season.DEEPFROST));
		assertEquals(CrisisType.BLIGHT, new CrisisEngine(new CrisisState(), rollSource()).rollDaily(T0, Season.EMBERFALL));
		roll = 0.06;
		assertNull(new CrisisEngine(new CrisisState(), rollSource()).rollDaily(T0, Season.BLOOMTIDE));
	}

	@Test
	void heatwaveRollsFourPercentInHighsunOnly() {
		roll = 0.039;
		assertEquals(CrisisType.HEATWAVE, engine.rollDaily(T0, Season.HIGHSUN));
		roll = 0.041;
		assertNull(new CrisisEngine(new CrisisState(), rollSource()).rollDaily(T0, Season.HIGHSUN));
		roll = 0.039;
		assertNull(new CrisisEngine(new CrisisState(), rollSource()).rollDaily(T0, Season.DEEPFROST));
	}

	@Test
	void nightOfTheRestlessRollsThreePercentInDeepfrostOnly() {
		roll = 0.029;
		assertEquals(CrisisType.NIGHT_OF_THE_RESTLESS, engine.rollDaily(T0, Season.DEEPFROST));
		roll = 0.031;
		assertNull(new CrisisEngine(new CrisisState(), rollSource()).rollDaily(T0, Season.DEEPFROST));
	}

	@Test
	void dailyRollHappensOncePerDay() {
		roll = 0.9;
		assertNull(engine.rollDaily(T0, Season.BLOOMTIDE));
		roll = 0;
		assertNull(engine.rollDaily(T0 + HOUR, Season.BLOOMTIDE));
		assertNotNull(engine.rollDaily(T0 + DAY, Season.BLOOMTIDE));
	}

	@Test
	void riftSurgeStartsWhenThreeRiftsFesteredInADay() {
		assertNull(engine.checkEvents(T0, new World(2, 0, 1_000_000, 5_000)));
		assertEquals(CrisisType.RIFT_SURGE, engine.checkEvents(T0, new World(3, 0, 1_000_000, 5_000)));
	}

	@Test
	void marketPanicStartsWhenCbtFallsThirtyPercentInThreeDays() {
		engine.sampleCbt(T0, 5_000);
		engine.sampleCbt(T0 + 2 * DAY, 4_000);
		assertNull(engine.checkEvents(T0 + 2 * DAY + HOUR, new World(0, 0, 1_000_000, 3_600)));
		assertEquals(CrisisType.MARKET_PANIC, engine.checkEvents(T0 + 2 * DAY + HOUR, new World(0, 0, 1_000_000, 3_500)));
	}

	@Test
	void cbtHighOlderThanThreeDaysDoesNotCount() {
		engine.sampleCbt(T0, 5_000);
		engine.sampleCbt(T0 + 2 * DAY, 3_000);
		assertTrue(Triggers.cbtFell(state.cbt, T0 + 2 * DAY + HOUR, 3_400));
		assertFalse(Triggers.cbtFell(state.cbt, T0 + 3 * DAY + 2 * HOUR, 3_400));
	}

	@Test
	void marketPanicStartsWhenTheTreasuryDropsBelowFiftyThousand() {
		assertNull(engine.checkEvents(T0, new World(0, 0, 60_000, 5_000)));
		assertEquals(CrisisType.MARKET_PANIC, engine.checkEvents(T0 + 1000, new World(0, 0, 49_999, 5_000)));
	}

	@Test
	void anEmptyTreasuryFromTheStartIsNotADrop() {
		assertNull(engine.checkEvents(T0, new World(0, 0, 0, 5_000)));
		assertNull(engine.checkEvents(T0 + 1000, new World(0, 0, 10_000, 5_000)));
	}

	@Test
	void banditKingsStartWhenFiveCaravansWereAmbushedInADay() {
		assertNull(engine.checkEvents(T0, new World(0, 4, 1_000_000, 5_000)));
		assertEquals(CrisisType.BANDIT_KINGS, engine.checkEvents(T0, new World(0, 5, 1_000_000, 5_000)));
	}

	@Test
	void aSurgeEndingStartsTheNightOfTheRestlessOnAnEvenRoll() {
		engine.start(CrisisType.RIFT_SURGE, T0);
		roll = 0.49;
		engine.end(T0 + 2 * DAY);
		assertEquals(CrisisType.RIFT_SURGE, engine.ended());
		assertEquals(CrisisType.NIGHT_OF_THE_RESTLESS, engine.followUp());
		assertEquals(CrisisType.NIGHT_OF_THE_RESTLESS, engine.active());

		CrisisEngine other = new CrisisEngine(new CrisisState(), rollSource());
		other.start(CrisisType.RIFT_SURGE, T0);
		roll = 0.51;
		other.end(T0 + 2 * DAY);
		assertNull(other.active());
	}

	@Test
	void onlyOneCrisisAtATime() {
		assertTrue(engine.start(CrisisType.HEATWAVE, T0));
		assertFalse(engine.start(CrisisType.BLIGHT, T0 + 10 * DAY));
		assertFalse(engine.force(CrisisType.BLIGHT, T0 + 10 * DAY));
		assertNull(engine.checkEvents(T0 + HOUR, new World(9, 9, 0, 0)));
		assertEquals(CrisisType.HEATWAVE, engine.active());
	}

	@Test
	void atMostOneCrisisPerFourDays() {
		engine.start(CrisisType.HEATWAVE, T0);
		engine.end(T0 + 2 * DAY);
		assertNotNull(engine.blocker(T0 + 3 * DAY));
		assertFalse(engine.start(CrisisType.BLIGHT, T0 + 4 * DAY - 1));
		roll = 0;
		assertNull(engine.checkEvents(T0 + 3 * DAY, new World(5, 5, 1_000_000, 5_000)));
		assertTrue(engine.start(CrisisType.BLIGHT, T0 + 4 * DAY));
	}

	@Test
	void theChairHasTwentyFourHoursAndThenDoNothingIsApplied() {
		engine.start(CrisisType.BLIGHT, T0);
		assertTrue(engine.undecided());
		assertEquals(DAY, engine.decisionLeft(T0));
		assertEquals(Step.NONE, engine.tick(T0 + DAY - 1));
		assertFalse(engine.petitionBonus(T0 + DAY - 1));
		assertEquals(Step.DEFAULTED, engine.tick(T0 + DAY));
		assertEquals(CrisisType.BLIGHT.doNothing(), state.response);
		assertTrue(state.defaulted);
		assertTrue(engine.petitionBonus(T0 + DAY));
		assertNotNull(engine.responseProblem(0, T0 + DAY + 1));
	}

	@Test
	void anUnansweredCrisisKeepsThePetitionBonusForAWeekAfterItEnds() {
		engine.start(CrisisType.HEATWAVE, T0);
		engine.tick(T0 + DAY);
		assertEquals(Step.ENDED, engine.tick(T0 + 2 * DAY));
		assertTrue(engine.petitionBonus(T0 + 2 * DAY + 6 * DAY));
		assertFalse(engine.petitionBonus(T0 + 2 * DAY + 7 * DAY));
	}

	@Test
	void anAnsweredCrisisLeavesNoPetitionBonus() {
		engine.start(CrisisType.HEATWAVE, T0);
		assertNull(engine.responseProblem(1, T0 + HOUR));
		engine.choose(1, T0 + HOUR);
		assertEquals(Step.NONE, engine.tick(T0 + DAY));
		assertEquals(Step.ENDED, engine.tick(T0 + 2 * DAY));
		assertFalse(engine.petitionBonus(T0 + 2 * DAY));
	}

	@Test
	void doNothingChosenByTheChairIsNotAnUnansweredCrisis() {
		engine.start(CrisisType.HEATWAVE, T0);
		engine.choose(2, T0 + HOUR);
		engine.tick(T0 + 2 * DAY);
		assertFalse(engine.petitionBonus(T0 + 2 * DAY));
	}

	@Test
	void responsesAreRefusedWithoutACrisisTwiceOrOutOfRange() {
		assertNotNull(engine.responseProblem(0, T0));
		engine.start(CrisisType.BLIGHT, T0);
		assertNotNull(engine.responseProblem(3, T0));
		assertNotNull(engine.responseProblem(-1, T0));
		engine.choose(0, T0);
		assertNotNull(engine.responseProblem(1, T0));
	}

	@Test
	void everyCrisisRunsForItsListedTime() {
		long[] hours = {72, 48, 72, 72, 48, 72};
		for (CrisisType type : CrisisType.values()) {
			CrisisEngine fresh = new CrisisEngine(new CrisisState(), rollSource());
			fresh.start(type, T0);
			assertEquals(hours[type.ordinal()] * HOUR, fresh.remaining(T0), type.title);
		}
	}

	@Test
	void aRestartResumesTheRunningCrisisAndItsRemainingTime() {
		engine.start(CrisisType.RIFT_SURGE, T0);
		engine.choose(1, T0 + 5 * HOUR);
		state.captains.add(new CrisisState.Captain());
		String saved = Json.GSON.toJson(state);

		CrisisState loaded = Json.GSON.fromJson(saved, CrisisState.class);
		CrisisEngine resumed = new CrisisEngine(loaded, rollSource());
		assertEquals(CrisisType.RIFT_SURGE, resumed.active());
		assertEquals(48 * HOUR - 30 * HOUR, resumed.remaining(T0 + 30 * HOUR));
		assertFalse(resumed.undecided());
		assertEquals(2, resumed.effects().riftMinRing);
		assertEquals(1, loaded.captains.size());
		assertEquals(Step.ENDED, resumed.tick(T0 + 48 * HOUR));
	}

	@Test
	void aCrisisThatTimedOutWhileTheServerWasOffStillCountsAsUnanswered() {
		engine.start(CrisisType.BLIGHT, T0);
		CrisisEngine resumed = new CrisisEngine(Json.GSON.fromJson(Json.GSON.toJson(state), CrisisState.class), rollSource());
		assertEquals(Step.DEFAULTED, resumed.tick(T0 + 10 * DAY));
		assertEquals(Step.ENDED, resumed.tick(T0 + 10 * DAY));
		assertTrue(resumed.petitionBonus(T0 + 10 * DAY));
	}

	@Test
	void theBountyIsTwentyThousandPerCaptainWithinTheCap() {
		assertEquals(20_000, CrisisEngine.bounty(0));
		assertEquals(20_000, CrisisEngine.bounty(40_000));
		assertEquals(20_000, CrisisEngine.bounty(80_000));
		assertEquals(10_000, CrisisEngine.bounty(90_000));
		assertEquals(0, CrisisEngine.bounty(100_000));
	}

	@Test
	void everyCrisisHasThreeResponsesEndingInDoNothingAtNoCost() {
		for (CrisisType type : CrisisType.values()) {
			assertEquals(3, type.responses.size(), type.title);
			assertEquals("Do nothing", type.responses.get(type.doNothing()).name());
			assertEquals(0, type.responses.get(type.doNothing()).cost());
		}
	}
}
