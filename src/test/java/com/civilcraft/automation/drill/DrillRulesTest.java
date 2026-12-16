package com.civilcraft.automation.drill;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DrillRulesTest {
	private static final DrillMark MK1 = DrillMark.of("hpebm_mk1");
	private static final DrillMark MK5 = DrillMark.of("hpebm_mk5");

	// ------------------------------------------------------------------ marks and fuel

	@Test
	void everyHpebmIsAMarkAndOtherItemsAreNot() {
		for (String id : List.of("hpebm_mk1", "hpebm_mk2", "hpebm_mk3", "hpebm_mk4", "hpebm_mk5", "ultra_overclocked_hpebm")) {
			assertNotNull(DrillMark.of(id), id);
		}
		assertNull(DrillMark.of("minecraft:stick"));
		assertNull(DrillMark.of(null));
	}

	@Test
	void aHigherMarkIsNeverWorseAtAnything() {
		DrillMark last = null;
		for (DrillMark mark : DrillMark.all()) {
			if (last != null) {
				assertTrue(mark.rate() > last.rate(), mark.beamId() + " rate");
				assertTrue(mark.reach() >= last.reach() && mark.width() >= last.width() && mark.height() >= last.height());
				assertTrue(mark.tier() >= last.tier() && mark.burstSeconds() > last.burstSeconds());
			}
			assertEquals(1, mark.width() % 2, "the tunnel is centred");
			last = mark;
		}
	}

	@Test
	void theMarkSetsTheHardestRockItCuts() {
		assertTrue(MK1.canCut(0) && MK1.canCut(1) && !MK1.canCut(2));
		assertTrue(DrillMark.of("hpebm_mk2").canCut(2) && !DrillMark.of("hpebm_mk2").canCut(3));
		assertTrue(MK5.canCut(3));
	}

	@Test
	void workGrowsWithHardnessWithinLimits() {
		assertEquals(1, DrillMark.work(0.5f));
		assertEquals(1, DrillMark.work(1.5f));
		assertEquals(2, DrillMark.work(3f), 1e-6);
		assertEquals(10, DrillMark.work(50f));
	}

	@Test
	void fuelBurnTimesAndTheRefinedOreBurnsLongest() {
		assertEquals(120 * 20, DrillFuel.burnTicks("minecraft:coal"));
		assertEquals(400 * 20, DrillFuel.burnTicks("minecraft:blaze_rod"));
		assertEquals(2400 * 20, DrillFuel.burnTicks("pure_sulphine"));
		assertEquals(0, DrillFuel.burnTicks("minecraft:stick"));
		assertEquals(0, DrillFuel.burnTicks(null));
		int most = 0;
		String longest = "";
		for (String id : DrillFuel.ids()) {
			if (DrillFuel.burnTicks(id) > most) {
				most = DrillFuel.burnTicks(id);
				longest = id;
			}
		}
		assertEquals("pure_sulphine", longest);
	}

	// ------------------------------------------------------------------ power

	@Test
	void theEmitterAloneRunsOneBurstThenStopsAndComesBack() {
		Power.State state = new Power.State();
		int ran = 0;
		while (Power.step(state, MK1, () -> 0) == Power.Source.CHARGE) {
			ran++;
			assertTrue(ran < 100_000);
		}
		assertEquals(MK1.burstSeconds() * 20, ran, "the burst lasts what the mark says");
		assertTrue(state.spent);
		int waited = 0;
		while (Power.step(state, MK1, () -> 0) == Power.Source.NONE) {
			waited++;
			assertTrue(waited < 100_000);
		}
		assertTrue(waited > ran / 2, "a spent emitter waits a good while");
		assertTrue(waited < ran * 3);
	}

	@Test
	void fuelRunsTheDrillWithoutTouchingTheEmitter() {
		Power.State state = new Power.State();
		int[] items = {2};
		int burned = 0;
		Power.Source source;
		while ((source = Power.step(state, MK1, () -> items[0]-- > 0 ? 40 : 0)) == Power.Source.FUEL) {
			burned++;
			assertEquals(Power.capacity(MK1), state.charge, "the emitter stays full while fuel burns");
		}
		assertEquals(80, burned, "two items of 40 ticks");
		assertEquals(Power.Source.CHARGE, source, "with the fuel gone the emitter takes over");
	}

	@Test
	void anIdleDrillChargesAndKeepsItsLitFuel() {
		Power.State state = new Power.State();
		state.charge = 0;
		state.spent = true;
		state.burn = 100;
		for (int i = 0; i < 50; i++) {
			Power.idle(state, MK5);
		}
		assertEquals(50, state.charge);
		assertEquals(100, state.burn, "fuel does not burn while the drill is stopped");
		for (int i = 0; i < Power.capacity(MK5); i++) {
			Power.idle(state, MK5);
		}
		assertEquals(Power.capacity(MK5), state.charge);
		assertFalse(state.spent);
	}

	// ------------------------------------------------------------------ every stop reason

	private static Cut.Cell clear() {
		return new Cut.Cell(true, true, false, false, false, false, false, true, 0);
	}

	private static Cut.Cell with(Cut.Cell c, String what) {
		return switch (what) {
			case "void" -> new Cut.Cell(false, c.loaded(), c.air(), c.liquidHere(), c.liquidBeside(), c.blocked(), c.unbreakable(), c.allowed(), c.tierNeeded());
			case "unloaded" -> new Cut.Cell(c.inWorld(), false, c.air(), c.liquidHere(), c.liquidBeside(), c.blocked(), c.unbreakable(), c.allowed(), c.tierNeeded());
			case "air" -> new Cut.Cell(c.inWorld(), c.loaded(), true, c.liquidHere(), c.liquidBeside(), c.blocked(), c.unbreakable(), c.allowed(), c.tierNeeded());
			case "here" -> new Cut.Cell(c.inWorld(), c.loaded(), c.air(), true, c.liquidBeside(), c.blocked(), c.unbreakable(), c.allowed(), c.tierNeeded());
			case "beside" -> new Cut.Cell(c.inWorld(), c.loaded(), c.air(), c.liquidHere(), true, c.blocked(), c.unbreakable(), c.allowed(), c.tierNeeded());
			case "blocked" -> new Cut.Cell(c.inWorld(), c.loaded(), c.air(), c.liquidHere(), c.liquidBeside(), true, c.unbreakable(), c.allowed(), c.tierNeeded());
			case "bedrock" -> new Cut.Cell(c.inWorld(), c.loaded(), c.air(), c.liquidHere(), c.liquidBeside(), c.blocked(), true, c.allowed(), c.tierNeeded());
			case "protected" -> new Cut.Cell(c.inWorld(), c.loaded(), c.air(), c.liquidHere(), c.liquidBeside(), c.blocked(), c.unbreakable(), false, c.tierNeeded());
			case "hard" -> new Cut.Cell(c.inWorld(), c.loaded(), c.air(), c.liquidHere(), c.liquidBeside(), c.blocked(), c.unbreakable(), c.allowed(), 3);
			default -> throw new IllegalArgumentException(what);
		};
	}

	@Test
	void everyReasonToStopIsReachedByItsOwnFact() {
		assertNull(Cut.judge(clear(), MK1).stop());
		assertTrue(Cut.judge(clear(), MK1).cut());
		assertEquals(Stop.VOID, Cut.judge(with(clear(), "void"), MK1).stop());
		assertEquals(Stop.UNLOADED, Cut.judge(with(clear(), "unloaded"), MK1).stop());
		assertEquals(Stop.LIQUID, Cut.judge(with(clear(), "here"), MK1).stop());
		assertEquals(Stop.LIQUID, Cut.judge(with(clear(), "beside"), MK1).stop(), "it would flood");
		assertEquals(Stop.BLOCKED, Cut.judge(with(clear(), "blocked"), MK1).stop());
		assertEquals(Stop.UNBREAKABLE, Cut.judge(with(clear(), "bedrock"), MK1).stop());
		assertEquals(Stop.PROTECTED, Cut.judge(with(clear(), "protected"), MK1).stop());
		assertEquals(Stop.TOO_HARD, Cut.judge(with(clear(), "hard"), MK1).stop());
		assertNull(Cut.judge(with(clear(), "hard"), MK5).stop());
	}

	@Test
	void airIsPassedButWaterInAirIsNot() {
		Cut.Verdict air = Cut.judge(with(clear(), "air"), MK1);
		assertNull(air.stop());
		assertFalse(air.cut());
		assertEquals(Stop.LIQUID, Cut.judge(with(with(clear(), "air"), "here"), MK1).stop());
		assertNull(Cut.judge(with(with(clear(), "air"), "beside"), MK1).stop(), "empty air next to water floods nothing new");
	}

	@Test
	void theWorldAndTheLoadComeBeforeEverythingElse() {
		Cut.Cell worst = new Cut.Cell(false, false, false, true, true, true, true, false, 3);
		assertEquals(Stop.VOID, Cut.judge(worst, MK1).stop());
		assertEquals(Stop.UNLOADED, Cut.judge(new Cut.Cell(true, false, false, true, true, true, true, false, 3), MK1).stop());
	}

	@Test
	void everyStopSaysWhy() {
		for (Stop stop : Stop.values()) {
			assertFalse(stop.text.isBlank());
		}
		assertTrue(Stop.RUNNING.running());
		assertFalse(Stop.REACH.running());
		Set<Stop> reasons = new HashSet<>(List.of(Stop.PROTECTED, Stop.UNBREAKABLE, Stop.LIQUID, Stop.STORE_FULL, Stop.NO_POWER, Stop.REACH, Stop.UNLOADED, Stop.VOID));
		assertEquals(8, reasons.size());
	}

	// ------------------------------------------------------------------ the bore

	@Test
	void theBoreIsCentredAndCoversEveryCellOnce() {
		Bore bore = new Bore(5, 4, 40);
		assertEquals(5 * 4 * 40, bore.total());
		Set<Bore.Offset> seen = new HashSet<>();
		for (int i = 0; i < bore.total(); i++) {
			Bore.Offset cell = bore.cell(i);
			assertTrue(seen.add(cell), "cell " + i + " repeats");
			assertTrue(cell.depth() >= 1 && cell.depth() <= 40);
			assertTrue(Math.abs(cell.across()) <= 2 && cell.up() >= 0 && cell.up() < 4);
		}
		assertEquals(new Bore.Offset(1, -2, 0), bore.cell(0));
		assertEquals(new Bore.Offset(2, -2, 0), bore.cell(20));
		assertThrows(IndexOutOfBoundsException.class, () -> bore.cell(bore.total()));
		assertThrows(IllegalArgumentException.class, () -> new Bore(4, 3, 10));
	}

	@Test
	void theWallsAreTheRingAroundASliceWithoutItsCorners() {
		Bore bore = new Bore(3, 3, 5);
		List<Bore.Offset> walls = bore.walls(2);
		assertEquals(2 * (3 + 3), walls.size());
		for (Bore.Offset wall : walls) {
			assertEquals(2, wall.depth());
			boolean inside = Math.abs(wall.across()) <= 1 && wall.up() >= 0 && wall.up() < 3;
			assertFalse(inside, "a wall cell is outside the tunnel");
			boolean corner = Math.abs(wall.across()) == 2 && (wall.up() == -1 || wall.up() == 3);
			assertFalse(corner, "no corners");
		}
		assertEquals(walls.size(), new HashSet<>(walls).size());
	}

	@Test
	void cellsLieInTheDirectionTheDrillFaces() {
		Bore.Offset ahead = new Bore.Offset(3, 0, 1);
		assertArrayEquals(new int[] {10, 71, 7}, Bore.place(0, -1, 10, 70, 10, ahead));
		assertArrayEquals(new int[] {13, 71, 10}, Bore.place(1, 0, 10, 70, 10, ahead));
		assertArrayEquals(new int[] {10, 71, 13}, Bore.place(0, 1, 10, 70, 10, ahead));
		assertArrayEquals(new int[] {7, 71, 10}, Bore.place(-1, 0, 10, 70, 10, ahead));
		Bore.Offset right = new Bore.Offset(1, 1, 0);
		assertArrayEquals(new int[] {11, 70, 9}, Bore.place(0, -1, 10, 70, 10, right), "north: right is east");
		assertArrayEquals(new int[] {9, 70, 11}, Bore.place(0, 1, 10, 70, 10, right), "south: right is west");
	}

	// ------------------------------------------------------------------ taking items in and out

	@Test
	void whatGoesInComesOutAndNothingIsMadeOrLost() {
		Hold hold = new Hold(4);
		int lost = 0;
		int put = 0;
		for (int i = 0; i < 30; i++) {
			String key = i % 3 == 0 ? "raw_kerrite" : i % 3 == 1 ? "minecraft:coal" : "pure_nullium";
			int max = key.equals("pure_nullium") ? 16 : 64;
			int count = 7 + i;
			put += count;
			lost += hold.add(key, count, max);
		}
		assertEquals(put - lost, hold.total(null), "the hold counts what it kept");
		int out = 0;
		for (int slot = 0; slot < hold.size(); slot++) {
			out += hold.take(slot, 1_000);
		}
		assertEquals(put - lost, out, "everything kept comes back out once");
		assertTrue(hold.isEmpty());
		assertEquals(0, hold.take(0, 5));
	}

	@Test
	void stacksFillBeforeTheyOpenANewSlotAndRespectTheMax() {
		Hold hold = new Hold(3);
		assertEquals(0, hold.add("a", 50, 64));
		assertEquals(0, hold.add("a", 30, 64));
		assertEquals(64, hold.count(0));
		assertEquals(16, hold.count(1));
		assertEquals(0, hold.add("b", 64, 64));
		assertEquals(10, hold.add("b", 10, 64), "every slot is taken");
		assertEquals(144, hold.total(null));
	}

	@Test
	void aFullHoldRefusesWithoutChangingAndCheckingCostsNothing() {
		Hold hold = new Hold(2);
		hold.add("a", 64, 64);
		hold.add("b", 64, 64);
		Hold before = hold.copy();
		List<Hold.Entry> more = List.of(new Hold.Entry("a", 1, 64));
		assertFalse(hold.fitsAll(more));
		assertEquals(before.total(null), hold.total(null));
		assertTrue(hold.fitsAll(List.of()));
		hold.take(0, 10);
		assertTrue(hold.fitsAll(more));
		assertEquals(0, hold.addAll(more));
		assertEquals(55, hold.count(0));
	}

	@Test
	void severalDropsThatNeedTheSameRoomAreCountedTogether() {
		Hold hold = new Hold(2);
		hold.add("a", 64, 64);
		List<Hold.Entry> two = List.of(new Hold.Entry("b", 64, 64), new Hold.Entry("c", 1, 64));
		assertFalse(hold.fitsAll(two), "b takes the last slot, c has nowhere to go");
		assertEquals(64, hold.total(null));
	}

	@Test
	void aClickThatReplacesASlotKeepsTheCountsHonest() {
		Hold hold = new Hold(2);
		hold.set(0, "fuel", 5);
		assertEquals("fuel", hold.key(0));
		hold.set(0, "fuel", 0);
		assertNull(hold.key(0));
		assertEquals(0, hold.count(0));
		hold.set(1, null, 9);
		assertTrue(hold.isEmpty());
	}
}
