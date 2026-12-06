package com.civilcraft.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.settlement.scan.Cells;
import com.civilcraft.settlement.scan.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CitizensTest {
	private static Spot bed(int x, int z) {
		return new Spot(Cells.pack(x, 70, z), "minecraft:red_bed");
	}

	private static Spot site(int x, int z, String block) {
		return new Spot(Cells.pack(x, 70, z), block);
	}

	private static List<Citizen> pair(List<Citizen> existing, List<Spot> homes, List<Spot> sites, int cap) {
		return Citizens.pair(existing, homes, sites, cap, new Random(7));
	}

	@Test
	void aBedAndAWorkstationNearbyMakeACitizenWithThatJob() {
		List<Citizen> citizens = pair(List.of(), List.of(bed(0, 0)), List.of(site(5, 0, "minecraft:smithing_table")), 4);
		assertEquals(1, citizens.size());
		assertEquals(Job.SMITH, citizens.get(0).job);
		assertEquals(Cells.pack(0, 70, 0), citizens.get(0).home);
		assertEquals(Cells.pack(5, 70, 0), citizens.get(0).work);
	}

	@Test
	void aBedWithNoWorkstationMakesNobody() {
		assertTrue(pair(List.of(), List.of(bed(0, 0)), List.of(), 4).isEmpty());
	}

	@Test
	void aWorkstationTooFarAwayDoesNotCount() {
		assertTrue(pair(List.of(), List.of(bed(0, 0)), List.of(site(25, 0, "minecraft:loom")), 4).isEmpty());
		assertEquals(1, pair(List.of(), List.of(bed(0, 0)), List.of(site(24, 0, "minecraft:loom")), 4).size());
	}

	@Test
	void aWorkstationWithoutAJobIsNotAJobSite() {
		assertTrue(pair(List.of(), List.of(bed(0, 0)), List.of(site(2, 0, "minecraft:crafting_table")), 4).isEmpty());
	}

	@Test
	void oneWorkstationEmploysOneCitizen() {
		List<Citizen> citizens = pair(List.of(), List.of(bed(0, 0), bed(1, 0)), List.of(site(5, 0, "minecraft:loom")), 4);
		assertEquals(1, citizens.size());
	}

	@Test
	void eachCitizenTakesTheNearestFreeWorkstation() {
		List<Citizen> citizens = pair(List.of(), List.of(bed(0, 0), bed(20, 0)),
			List.of(site(2, 0, "minecraft:loom"), site(18, 0, "minecraft:smoker")), 4);
		assertEquals(2, citizens.size());
		assertEquals(Job.WEAVER, citizens.get(0).job);
		assertEquals(Job.COOK, citizens.get(1).job);
	}

	@Test
	void theTierCapsTheNumberOfCitizens() {
		List<Spot> homes = new ArrayList<>();
		List<Spot> sites = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			homes.add(bed(i * 3, 0));
			sites.add(site(i * 3, 2, "minecraft:barrel"));
		}
		assertEquals(2, pair(List.of(), homes, sites, 2).size());
		assertEquals(5, pair(List.of(), homes, sites, 8).size());
	}

	@Test
	void citizensKeepTheirNamesWhenNothingChanges() {
		List<Spot> homes = List.of(bed(0, 0));
		List<Spot> sites = List.of(site(3, 0, "minecraft:stonecutter"));
		List<Citizen> first = pair(List.of(), homes, sites, 4);
		List<Citizen> second = pair(first, homes, sites, 4);
		assertSame(first.get(0), second.get(0));
	}

	@Test
	void aCitizenWhoseWorkstationIsGoneTakesAnotherNearby() {
		List<Citizen> first = pair(List.of(), List.of(bed(0, 0)), List.of(site(3, 0, "minecraft:stonecutter")), 4);
		String name = first.get(0).name;
		List<Citizen> second = pair(first, List.of(bed(0, 0)), List.of(site(6, 0, "minecraft:grindstone")), 4);
		assertEquals(1, second.size());
		assertEquals(name, second.get(0).name);
		assertEquals(Job.ARMORER, second.get(0).job);
	}

	@Test
	void aCitizenWhoseBedIsGoneMovesOut() {
		List<Citizen> first = pair(List.of(), List.of(bed(0, 0)), List.of(site(3, 0, "minecraft:stonecutter")), 4);
		assertTrue(pair(first, List.of(), List.of(site(3, 0, "minecraft:stonecutter")), 4).isEmpty());
	}

	@Test
	void everyWorkstationBlockHasAJob() {
		for (Job job : Job.values()) {
			assertEquals(job, Job.at(job.block));
		}
		assertEquals(12, Job.values().length);
	}

	@Test
	void perksAddUpToTheirCaps() {
		assertEquals(3, Job.MASON.total(3));
		assertEquals(5, Job.MASON.total(9));
		assertEquals(10, Job.WEAVER.total(2));
		assertEquals(15, Job.WEAVER.total(3));
		assertEquals(15, Job.WEAVER.total(30));
		assertEquals(6, Job.SCRIBE.total(3));
		assertEquals(10, Job.SCRIBE.total(5));
		assertEquals(5, Job.ARMORER.total(1));
	}

	@Test
	void productionIsThreeAGoodsPerCitizenPerDayAtTierOne() {
		assertEquals(6, Citizens.dailyOutput(1, 2, 0), 1e-9);
		assertEquals(4 * 8, Citizens.dailyOutput(3, 8, 0), 1e-9);
		assertEquals(5 * 10 * 1.15, Citizens.dailyOutput(5, 10, 15), 1e-9);
	}

	@Test
	void stockpilesFillToAWeeksOutputAndNoFurther() {
		double stock = 0;
		for (int day = 1; day <= 12; day++) {
			stock = Citizens.produce(stock, 1, 2, 0);
			assertEquals(Math.min(day, 7) * 6, stock, 1e-9);
		}
	}

	@Test
	void aStockpileOverTheCapIsNotCutDown() {
		assertEquals(100, Citizens.produce(100, 1, 2, 0), 1e-9);
	}

	@Test
	void citizenCountsByJob() {
		List<Citizen> citizens = pair(List.of(), List.of(bed(0, 0), bed(0, 3), bed(0, 6)),
			List.of(site(2, 0, "minecraft:loom"), site(2, 3, "minecraft:loom"), site(2, 6, "minecraft:barrel")), 8);
		assertEquals(2, Citizens.count(citizens, Job.WEAVER));
		assertEquals(1, Citizens.count(citizens, Job.FISHER));
	}
}
