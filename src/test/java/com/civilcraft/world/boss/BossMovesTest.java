package com.civilcraft.world.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.mobs.boss.Move;
import com.civilcraft.slayer.MoveSpec;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Every move of every world boss, number for number against the catalog tables. */
class BossMovesTest {
	/** A row of the catalog move table: wind-up in ticks, percent of a matched player's HP, cooldown in seconds. */
	private record Row(String name, int windup, double percent, double cooldown) {
	}

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static void checkMoves(List<Move> built, List<Row> expected) {
		assertEquals(expected.size(), built.size());
		for (int i = 0; i < expected.size(); i++) {
			Row row = expected.get(i);
			Move move = built.get(i);
			assertEquals(row.name(), move.name());
			assertEquals(row.windup(), move.windupTicks(), row.name() + " wind-up");
			assertEquals(Math.round(row.cooldown() * 20), move.cooldownTicks(), row.name() + " cooldown");
			assertTrue(move.windupTicks() >= Move.MIN_WINDUP_TICKS, row.name() + " must be dodgeable");
		}
	}

	private static void checkSpecs(List<MoveSpec> specs, List<Row> expected) {
		assertEquals(expected.size(), specs.size());
		for (int i = 0; i < expected.size(); i++) {
			assertEquals(expected.get(i).name(), specs.get(i).name());
			assertEquals(expected.get(i).windup(), specs.get(i).windupTicks(), expected.get(i).name());
			assertEquals(expected.get(i).percent(), specs.get(i).percent(), 1e-9, expected.get(i).name());
			assertEquals(expected.get(i).cooldown(), specs.get(i).cooldownSeconds(), 1e-9, expected.get(i).name());
		}
	}

	@Test
	void stoneColossusMovesMatchTheCatalog() {
		List<Row> rows = List.of(
			new Row("Hammerfall", 30, 50, 12), new Row("Boulder Toss", 30, 40, 10),
			new Row("Tremor Cross", 24, 35, 15), new Row("Pebble Swarm", 30, 0, 25));
		checkSpecs(List.of(StoneColossus.HAMMERFALL, StoneColossus.BOULDER, StoneColossus.TREMOR, StoneColossus.PEBBLES), rows);
		checkMoves(new StoneColossus(null, Vec3.ZERO, 8).moves(), rows);
	}

	@Test
	void stoneColossusBodyAndGroupMechanicMatchTheCatalog() {
		assertEquals(40, StoneColossus.TYPE.profile().defense());
		assertEquals(4, StoneColossus.TYPE.scale());
		assertEquals(EntityTypes.IRON_GOLEM, StoneColossus.TYPE.entityType());
		assertEquals(40, StoneColossus.RAW_PER_PERCENT);
		assertEquals(1_500, StoneColossus.THRALL.profile().maxHp());
		assertEquals(2, StoneColossus.THRALL.scale());
		assertEquals(StoneColossus.RAW_PER_PERCENT * 8, StoneColossus.THRALL.profile().damage(), 1e-9);
		assertEquals(List.of(0.75, 0.5, 0.25), List.of(StoneColossus.SKIN_PHASES[0], StoneColossus.SKIN_PHASES[1], StoneColossus.SKIN_PHASES[2]));
		assertEquals(45, StoneColossus.AVALANCHE_PERCENT);
		assertEquals(12, StoneColossus.BASIC_PERCENT);
	}

	@Test
	void galeTyrantMovesMatchTheCatalog() {
		// Talon Dive: the shadow follows for 30 ticks and locks for 16 more.
		List<Row> rows = List.of(
			new Row("Talon Dive", 30 + 16, 50, 14), new Row("Gale Wall", 30, 20, 18),
			new Row("Lightning Field", 24, 40, 12), new Row("Updraft", 24, 0, 16));
		checkSpecs(List.of(GaleTyrant.DIVE, GaleTyrant.WALL, GaleTyrant.FIELD, GaleTyrant.UPDRAFT), rows);
		checkMoves(new GaleTyrant(null, Vec3.ZERO, 8).moves(), rows);
	}

	@Test
	void galeTyrantBodyAndGroupMechanicMatchTheCatalog() {
		assertEquals(20, GaleTyrant.TYPE.profile().defense());
		assertEquals(6, GaleTyrant.TYPE.scale());
		assertEquals(EntityTypes.PHANTOM, GaleTyrant.TYPE.entityType());
		assertEquals(40, GaleTyrant.RAW_PER_PERCENT);
		assertEquals(List.of(0.66, 0.33), List.of(GaleTyrant.STORM_PHASES[0], GaleTyrant.STORM_PHASES[1]));
		assertEquals(40, GaleTyrant.CYCLONE_PERCENT);
		assertEquals(30, GaleTyrant.DIVE_FOLLOW_TICKS);
		assertEquals(16, GaleTyrant.DIVE_LOCK_TICKS);
	}

	@Test
	void ashenWyrmMovesMatchTheCatalog() {
		// Burrow and Erupt: the crack follows for 40 ticks and the eruption comes 24 after it stops.
		List<Row> rows = List.of(
			new Row("Cinder Breath", 30, 15, 14), new Row("Burrow and Erupt", 40 + 24, 55, 18),
			new Row("Tail Sweep", 20, 40, 9), new Row("Meteor Shower", 20, 35, 22));
		checkSpecs(List.of(AshenWyrm.BREATH, AshenWyrm.BURROW, AshenWyrm.TAIL, AshenWyrm.METEORS), rows);
		checkMoves(new AshenWyrm(null, Vec3.ZERO, 8).moves(), rows);
	}

	@Test
	void ashenWyrmBodyAndGroupMechanicMatchTheCatalog() {
		assertEquals(200, AshenWyrm.TYPE.profile().defense());
		assertEquals(100, AshenWyrm.RAW_PER_PERCENT);
		assertEquals(List.of(0.70, 0.40, 0.15), List.of(AshenWyrm.HEART_PHASES[0], AshenWyrm.HEART_PHASES[1], AshenWyrm.HEART_PHASES[2]));
		assertEquals(60, AshenWyrm.NOVA_PERCENT);
		assertEquals(5, AshenWyrm.VENT_PERCENT_PER_SECOND);
		// The segments share the head's defense so what they lose is exactly what the head should.
		assertEquals(AshenWyrm.TYPE.profile().defense(), AshenWyrm.SEGMENT.profile().defense());
	}

	@Test
	void benchmarkMovesMatchTheCatalog() {
		// Level: three seconds from the glow to the jolt.
		List<Row> rows = List.of(
			new Row("Level", 60, 45, 16), new Row("Re-survey", 40, 0, 20),
			new Row("Chain", 30, 40, 11), new Row("Levellers", 30, 0, 24));
		checkSpecs(List.of(Benchmark.LEVEL, Benchmark.RESURVEY, Benchmark.CHAIN, Benchmark.LEVELLERS), rows);
		checkMoves(new Benchmark(null, Vec3.ZERO, 8).moves(), rows);
	}

	@Test
	void benchmarkBodyAndPhasesMatchTheCatalog() {
		assertEquals(40, Benchmark.TYPE.profile().defense());
		assertEquals(EntityTypes.IRON_GOLEM, Benchmark.TYPE.entityType());
		assertEquals(40, Benchmark.RAW_PER_PERCENT);
		assertEquals(List.of(0.75, 0.5, 0.25), List.of(Benchmark.QUARTER_PHASES[0], Benchmark.QUARTER_PHASES[1], Benchmark.QUARTER_PHASES[2]));
		assertEquals(List.of("north_east_quarter", "south_west_quarter", "north_west_quarter"), List.of(Benchmark.CONDEMNED));
		assertEquals(0.25, Benchmark.OFF_DATUM, 1e-9);
		assertEquals(60, Benchmark.LEVEL.windupTicks(), "Level takes three seconds");
	}

	@Test
	void highwaterMovesMatchTheCatalog() {
		List<Row> rows = List.of(new Row("Breaker", 40, 45, 14), new Row("Undertow", 30, 25, 18), new Row("Tidewalkers", 40, 0, 28));
		checkSpecs(List.of(Highwater.BREAKER, Highwater.UNDERTOW, Highwater.TIDEWALKERS), rows);
		checkMoves(new Highwater(null, Vec3.ZERO, 8).moves(), rows);
	}

	@Test
	void highwaterBodyAndTideMatchTheCatalog() {
		assertEquals(30, Highwater.TYPE.profile().defense());
		assertEquals(40, Highwater.RAW_PER_PERCENT);
		assertEquals(0.1, Highwater.IN_WATER, 1e-9);
		assertEquals(List.of(0.66, 0.33), List.of(Highwater.TIDE_PHASES[0], Highwater.TIDE_PHASES[1]));
		assertEquals(List.of("quay", "shelf", "floor"), List.of(Highwater.TERRACES));
		assertEquals(List.of("Highwater", "Highwater: the shelf", "Highwater: the floor"), List.of(Highwater.PHASE_NAMES));
		assertEquals(List.of(Highwater.Mark.DRY, Highwater.Mark.FLOOR, Highwater.Mark.SHELF, Highwater.Mark.SPRING), List.of(Highwater.Mark.values()));
	}

	@Test
	void oneBollardHoldsUpToFourFightersTwoUpToEightAndThreeBeyond() {
		assertEquals(List.of(1, 1, 2, 2, 3, 3), List.of(Highwater.bollardsNeeded(1), Highwater.bollardsNeeded(4), Highwater.bollardsNeeded(5),
			Highwater.bollardsNeeded(8), Highwater.bollardsNeeded(9), Highwater.bollardsNeeded(15)));
	}

	@Test
	void secondSunMovesMatchTheCatalog() {
		List<Row> rows = List.of(new Row("Flare", 40, 40, 16), new Row("Noon", 100, 50, 40), new Row("Rays", 40, 40, 12), new Row("Two-Shadows", 40, 0, 26));
		checkSpecs(List.of(SecondSun.FLARE, SecondSun.NOON, SecondSun.RAYS, SecondSun.TWO_SHADOWS), rows);
		checkMoves(new SecondSun(null, Vec3.ZERO, 8).moves(), rows);
	}

	@Test
	void secondSunBodyAndPhasesMatchTheCatalog() {
		assertEquals(30, SecondSun.TYPE.profile().defense());
		assertEquals(40, SecondSun.RAW_PER_PERCENT);
		assertEquals(0.25, SecondSun.ALOFT, 1e-9);
		assertEquals(List.of(0.66, 0.33), List.of(SecondSun.SUN_PHASES[0], SecondSun.SUN_PHASES[1]));
		// The shadow narrows from 60 to 40 to 30 degrees across.
		assertEquals(List.of(60.0, 40.0, 30.0), List.of(SecondSun.WEDGE_HALF_DEGREES[0] * 2, SecondSun.WEDGE_HALF_DEGREES[1] * 2, SecondSun.WEDGE_HALF_DEGREES[2] * 2));
		assertEquals(3, SecondSun.NOON_RADIUS);
		assertEquals(List.of("The Second Sun", "The Second Sun: afternoon", "The Second Sun: last light"), List.of(SecondSun.PHASE_NAMES));
		assertEquals(10, SecondSun.GLARE_MAX);
	}

	@Test
	void everyBossIsTunedForItsMatchedGroup() {
		assertEquals(StoneColossus.RAW_PER_PERCENT, GaleTyrant.RAW_PER_PERCENT);
		assertEquals(StoneColossus.RAW_PER_PERCENT, Benchmark.RAW_PER_PERCENT);
		assertEquals(StoneColossus.RAW_PER_PERCENT, Highwater.RAW_PER_PERCENT);
		assertEquals(StoneColossus.RAW_PER_PERCENT, SecondSun.RAW_PER_PERCENT);
		assertTrue(AshenWyrm.RAW_PER_PERCENT > GaleTyrant.RAW_PER_PERCENT);
		// A basic hit is 10-14% of a matched player's HP; heavy attacks are 35-60%.
		for (double basic : List.of(StoneColossus.BASIC_PERCENT, GaleTyrant.BASIC_PERCENT, AshenWyrm.BASIC_PERCENT, Benchmark.BASIC_PERCENT,
			Highwater.BASIC_PERCENT, SecondSun.BASIC_PERCENT)) {
			assertTrue(basic >= 10 && basic <= 14);
		}
		for (MoveSpec spec : List.of(StoneColossus.HAMMERFALL, StoneColossus.BOULDER, StoneColossus.TREMOR, GaleTyrant.DIVE, GaleTyrant.FIELD,
			AshenWyrm.BURROW, AshenWyrm.TAIL, AshenWyrm.METEORS, Benchmark.LEVEL, Benchmark.CHAIN, Highwater.BREAKER, SecondSun.FLARE, SecondSun.NOON, SecondSun.RAYS)) {
			assertTrue(spec.percent() >= 35 && spec.percent() <= 60, spec.name());
		}
	}

	@Test
	void theCrowdMakesTheBossFasterButNeverBelowSixtyPercent() {
		GaleTyrant fight = new GaleTyrant(null, Vec3.ZERO, 8);
		assertEquals(1.0, cadence(fight, 1), 1e-9);
		assertEquals(0.72, cadence(fight, 8), 1e-9);
		assertEquals(0.6, cadence(fight, 15), 1e-9);
		assertEquals(0.6, cadence(fight, 40), 1e-9);
	}

	private static double cadence(WorldBossFight fight, int participants) {
		return fight.cadenceScale(participants);
	}

	@Test
	void healthScaleFollowsTheHpFormulaAndNeverShrinks() {
		WorldBossFight fight = new StoneColossus(null, Vec3.ZERO, 6);
		assertEquals(Rewards.hp(6) / Rewards.hp(1), fight.healthScale(1), 1e-9);
		assertEquals(Rewards.hp(9) / Rewards.hp(1), fight.healthScale(9), 1e-9);
		assertEquals(Rewards.hp(15) / Rewards.hp(1), fight.healthScale(30), 1e-9);
		assertEquals(6, fight.counted());
	}
}
