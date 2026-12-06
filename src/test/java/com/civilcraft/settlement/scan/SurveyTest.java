package com.civilcraft.settlement.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SurveyTest {
	private static final Claim CLAIM = new Claim(30, 30, 40);
	private static final Cell PATH = Cell.solid("minecraft:dirt_path");
	private static final Cell FENCE = Cell.of(Kind.FENCE, "minecraft:oak_fence");

	private static TestGrid world() {
		return new TestGrid(60, 60, 30);
	}

	@Test
	void pathsAndStoneBricksOnTheGroundAreRoads() {
		TestGrid grid = world();
		grid.fill(10, TestGrid.GROUND, 10, 29, TestGrid.GROUND, 10, PATH);
		grid.fill(10, TestGrid.GROUND, 12, 19, TestGrid.GROUND, 12, TestGrid.BRICKS);
		assertEquals(30, grid.survey(CLAIM).roads);
	}

	@Test
	void aStoneBrickRoofIsNoRoad() {
		TestGrid grid = world();
		grid.house(20, 20, 9, 8, 3, TestGrid.BRICKS, TestGrid.BRICKS);
		assertEquals(0, grid.survey(CLAIM).roads);
	}

	@Test
	void aRoadLaidOnTopOfTheGroundStillCounts() {
		TestGrid grid = world();
		grid.fill(10, TestGrid.FLOOR, 10, 29, TestGrid.FLOOR, 12, TestGrid.BRICKS);
		assertEquals(60, grid.survey(CLAIM).roads);
	}

	@Test
	void gravelCountsOnlyBesideAPath() {
		TestGrid grid = world();
		Cell gravel = Cell.solid("minecraft:gravel");
		grid.fill(10, TestGrid.GROUND, 10, 14, TestGrid.GROUND, 10, PATH);
		grid.fill(10, TestGrid.GROUND, 11, 14, TestGrid.GROUND, 11, gravel);
		grid.fill(40, TestGrid.GROUND, 40, 44, TestGrid.GROUND, 40, gravel);
		assertEquals(10, grid.survey(CLAIM).roads);
	}

	@Test
	void farmlandCountsOnlyWithACropOnIt() {
		TestGrid grid = world();
		grid.fill(10, TestGrid.GROUND, 10, 14, TestGrid.GROUND, 15, Cell.solid("minecraft:farmland"));
		assertEquals(0, grid.survey(CLAIM).crops);
		grid.fill(10, TestGrid.FLOOR, 10, 14, TestGrid.FLOOR, 12, new Cell(Kind.OPEN, "minecraft:wheat", Feature.CROP, false));
		assertEquals(15, grid.survey(CLAIM).crops);
	}

	@Test
	void aBellIsFoundOnTheGroundOrUnderARoof() {
		TestGrid grid = world();
		assertFalse(grid.survey(CLAIM).bell);
		grid.set(25, TestGrid.FLOOR, 25, Cell.solid("minecraft:bell"));
		assertTrue(grid.survey(CLAIM).bell);
	}

	@Test
	void lightIsCountedAcrossTheClaimsColumns() {
		TestGrid grid = world();
		ChunkResult lit = grid.survey(CLAIM);
		assertEquals(lit.columns, lit.lit);
		grid.lightLevel = 7;
		assertEquals(0, grid.survey(CLAIM).lit);
		assertTrue(grid.survey(CLAIM).columns > 2_500);
	}

	@Test
	void columnsOutsideTheClaimAreIgnored() {
		TestGrid grid = world();
		grid.fill(55, TestGrid.GROUND, 55, 59, TestGrid.GROUND, 59, PATH);
		assertEquals(0, grid.survey(new Claim(10, 10, 10)).roads);
	}

	private static void animals(TestGrid grid, int... cells) {
		grid.animals = new long[cells.length / 2];
		for (int i = 0; i < cells.length; i += 2) {
			long cell = Cells.pack(cells[i], TestGrid.FLOOR, cells[i + 1]);
			grid.animals[i / 2] = cell;
			grid.animalAt.merge(cell, 1, Integer::sum);
		}
	}

	private static void pen(TestGrid grid, int x0, int z0, int x1, int z1) {
		for (int x = x0; x <= x1; x++) {
			grid.set(x, TestGrid.FLOOR, z0, FENCE);
			grid.set(x, TestGrid.FLOOR, z1, FENCE);
		}
		for (int z = z0; z <= z1; z++) {
			grid.set(x0, TestGrid.FLOOR, z, FENCE);
			grid.set(x1, TestGrid.FLOOR, z, FENCE);
		}
	}

	@Test
	void aFencedPenWithFourAnimalsCounts() {
		TestGrid grid = world();
		pen(grid, 10, 10, 16, 15);
		animals(grid, 11, 11, 12, 12, 13, 13, 14, 14);
		assertEquals(1, grid.survey(CLAIM).pens.size());
	}

	@Test
	void threeAnimalsAreNotAPen() {
		TestGrid grid = world();
		pen(grid, 10, 10, 16, 15);
		animals(grid, 11, 11, 12, 12, 13, 13);
		assertEquals(0, grid.survey(CLAIM).pens.size());
	}

	@Test
	void animalsInAnOpenFieldAreNotAPen() {
		TestGrid grid = world();
		animals(grid, 11, 11, 12, 12, 13, 13, 14, 14);
		assertEquals(0, grid.survey(CLAIM).pens.size());
	}

	@Test
	void aCageTooSmallToBeAPenDoesNotCount() {
		TestGrid grid = world();
		pen(grid, 10, 10, 13, 13);
		animals(grid, 11, 11, 11, 12, 12, 11, 12, 12);
		assertEquals(0, grid.survey(CLAIM).pens.size());
	}

	@Test
	void oneBigPenIsCountedOnceHoweverManyAnimalsStandIn() {
		TestGrid grid = world();
		pen(grid, 10, 10, 20, 20);
		animals(grid, 11, 11, 12, 12, 13, 13, 14, 14, 15, 15, 16, 16, 17, 17);
		assertEquals(1, grid.survey(CLAIM).pens.size());
	}

	@Test
	void unloadedTerrainMakesAScanIncompleteInsteadOfWrong() {
		TestGrid grid = new TestGrid(60, 60, 30) {
			@Override
			public Cell cell(int x, int y, int z) {
				return x > 40 ? Cell.UNKNOWN : super.cell(x, y, z);
			}
		};
		grid.house(36, 20, 7, 6, 3, TestGrid.PLANKS, TestGrid.SPRUCE);
		Survey survey = new Survey(grid, CLAIM);
		for (int x = 30; x < 50; x++) {
			for (int z = 15; z < 30; z++) {
				survey.column(x, z);
			}
		}
		assertTrue(survey.incomplete());
	}
}
