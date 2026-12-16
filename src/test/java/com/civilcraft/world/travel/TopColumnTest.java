package com.civilcraft.world.travel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.civilcraft.world.travel.TopColumn.Kind;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

class TopColumnTest {
	/** A column of stone to {@code ground}, then the given kinds one after the other, then air. */
	private static IntFunction<Kind> column(int ground, Kind... above) {
		return y -> y <= ground ? Kind.SOLID : y - ground - 1 < above.length ? above[y - ground - 1] : Kind.AIR;
	}

	private static OptionalInt up(IntFunction<Kind> column) {
		return TopColumn.highest(column, 320, 5);
	}

	@Test
	void plainGroundPutsTheFeetOnTheBlockAbove() {
		assertEquals(OptionalInt.of(71), up(column(70)));
	}

	@Test
	void leavesAreNotGroundSoTheSpotUnderTheTreeIsTaken() {
		// Ground at 70, a trunk of air at 71 and 72, then a canopy of leaves at 73 and 74.
		IntFunction<Kind> tree = column(70, Kind.AIR, Kind.AIR, Kind.LEAVES, Kind.LEAVES);
		assertEquals(OptionalInt.of(71), up(tree));
	}

	@Test
	void aTrunkTopIsGroundAndLeavesBesideItAreNot() {
		IntFunction<Kind> trunk = column(70, Kind.SOLID, Kind.SOLID, Kind.SOLID);
		assertEquals(OptionalInt.of(74), up(trunk));
	}

	@Test
	void theTopOfWaterIsFineButNotTheDepthsOfIt() {
		// Sea 71 to 75 over a floor at 70: the top of the water, with air over the head.
		IntFunction<Kind> sea = column(70, Kind.WATER, Kind.WATER, Kind.WATER, Kind.WATER, Kind.WATER);
		assertEquals(OptionalInt.of(75), up(sea));
	}

	@Test
	void waterRightUpToTheTopOfTheWorldHasNoSurface() {
		IntFunction<Kind> flooded = y -> y <= 70 ? Kind.SOLID : Kind.WATER;
		assertEquals(OptionalInt.empty(), TopColumn.highest(flooded, 320, 5));
	}

	@Test
	void lavaIsNeverAPlaceToStand() {
		IntFunction<Kind> lava = column(70, Kind.LAVA, Kind.LAVA);
		assertEquals(OptionalInt.empty(), up(lava));
		// A shore past it is not in the column, but a stone block on the lava is.
		assertEquals(OptionalInt.of(74), up(column(70, Kind.LAVA, Kind.LAVA, Kind.SOLID)));
	}

	@Test
	void hazardsAreNotGroundEither() {
		IntFunction<Kind> cactus = column(70, Kind.HAZARD);
		// Nothing stands on a cactus and nothing stands in one.
		assertFalse(TopColumn.stands(cactus, 71));
		assertFalse(TopColumn.stands(cactus, 72));
		assertEquals(OptionalInt.empty(), TopColumn.highest(cactus, 320, 71));
	}

	@Test
	void aLowCeilingIsNoPlaceToStand() {
		// A slab roof one block over the ground: the feet fit, the head does not, and the roof's own top does.
		IntFunction<Kind> roof = column(70, Kind.AIR, Kind.SOLID);
		assertEquals(OptionalInt.of(73), up(roof));
		assertFalse(TopColumn.stands(roof, 71));
	}

	@Test
	void nothingAtOrBelowTheFloorIsTaken() {
		assertEquals(OptionalInt.empty(), TopColumn.highest(column(10), 320, 40));
	}

	@Test
	void theCooldownCountsDownInWholeSeconds() {
		assertEquals(180, TopColumn.cooldownSeconds(0, Top.COOLDOWN_TICKS));
		assertEquals(1, TopColumn.cooldownSeconds(Top.COOLDOWN_TICKS - 1, Top.COOLDOWN_TICKS));
		assertEquals(0, TopColumn.cooldownSeconds(Top.COOLDOWN_TICKS, Top.COOLDOWN_TICKS));
	}
}
