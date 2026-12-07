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
	void everyBossIsTunedForItsMatchedGroup() {
		assertEquals(StoneColossus.RAW_PER_PERCENT, GaleTyrant.RAW_PER_PERCENT);
		assertTrue(AshenWyrm.RAW_PER_PERCENT > GaleTyrant.RAW_PER_PERCENT);
		// A basic hit is 10-14% of a matched player's HP; heavy attacks are 35-60%.
		for (double basic : List.of(StoneColossus.BASIC_PERCENT, GaleTyrant.BASIC_PERCENT, AshenWyrm.BASIC_PERCENT)) {
			assertTrue(basic >= 10 && basic <= 14);
		}
		for (MoveSpec spec : List.of(StoneColossus.HAMMERFALL, StoneColossus.BOULDER, StoneColossus.TREMOR, GaleTyrant.DIVE, GaleTyrant.FIELD,
			AshenWyrm.BURROW, AshenWyrm.TAIL, AshenWyrm.METEORS)) {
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
