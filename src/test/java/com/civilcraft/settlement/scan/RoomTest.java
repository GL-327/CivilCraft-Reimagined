package com.civilcraft.settlement.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoomTest {
	private static final Claim CLAIM = new Claim(30, 30, 40);

	private static TestGrid world() {
		return new TestGrid(60, 60, 30);
	}

	private static RoomFinder.Outcome inside(TestGrid grid, int x, int z) {
		return new RoomFinder(grid, CLAIM).find(x, TestGrid.FLOOR, z);
	}

	/** 7 wide, 6 deep, 3 high: 5 by 4 by 3 inside, 60 blocks. */
	private static TestGrid cottage() {
		TestGrid grid = world();
		grid.house(20, 20, 7, 6, 3, TestGrid.PLANKS, TestGrid.SPRUCE);
		return grid;
	}

	@Test
	void aClosedHouseWithADoorIsARoom() {
		RoomFinder.Outcome outcome = inside(cottage(), 23, 22);
		assertEquals(null, outcome.reject());
		Room room = outcome.room();
		assertEquals(60, room.volume());
		assertEquals("4x5x3", room.shape());
		// Planks, spruce and the stone floor; the two door blocks are under the share a type needs.
		assertEquals(3, room.types());
	}

	@Test
	void everyCellOfARoomFindsTheSameKey() {
		TestGrid grid = cottage();
		assertEquals(inside(grid, 22, 22).room().key(), inside(grid, 25, 24).room().key());
	}

	@Test
	void aDirtBoxIsNotARoom() {
		TestGrid grid = world();
		grid.house(20, 20, 7, 6, 3, TestGrid.DIRT, TestGrid.DIRT);
		assertEquals(Reject.MONOTONE, inside(grid, 23, 22).reject());
	}

	@Test
	void aBoxOfTwoFreeBlocksIsNotARoomEither() {
		TestGrid grid = world();
		Cell sand = Cell.solid("minecraft:sand");
		grid.house(20, 20, 7, 6, 3, TestGrid.DIRT, sand);
		// Roof of sand, walls of dirt, floor of stone: no single block is over half, but free blocks are.
		grid.fill(20, TestGrid.FLOOR, 20, 26, TestGrid.FLOOR + 2, 25, TestGrid.DIRT);
		grid.fill(21, TestGrid.FLOOR, 21, 25, TestGrid.FLOOR + 2, 24, Cell.AIR);
		grid.set(23, TestGrid.FLOOR, 20, TestGrid.DOOR);
		grid.set(23, TestGrid.FLOOR + 1, 20, TestGrid.DOOR);
		assertTrue(inside(grid, 23, 22).reject() == Reject.CHEAP_SHELL || inside(grid, 23, 22).reject() == Reject.MONOTONE);
	}

	@Test
	void aWallOfCraftingTablesIsNotARoom() {
		TestGrid grid = world();
		Cell table = new Cell(Kind.SOLID, "minecraft:crafting_table", Feature.WORKSTATION, false);
		grid.house(20, 20, 7, 6, 3, table, table);
		assertEquals(Reject.MONOTONE, inside(grid, 23, 22).reject());
	}

	@Test
	void aRoomWithAnOpenRoofIsNotARoom() {
		TestGrid grid = cottage();
		grid.set(23, TestGrid.FLOOR + 3, 22, Cell.AIR);
		RoomFinder.Outcome outcome = inside(grid, 23, 22);
		assertEquals(null, outcome.room());
		assertEquals(null, outcome.reject());
	}

	@Test
	void windowsAndADoorStillMakeARoom() {
		TestGrid grid = cottage();
		grid.set(20, TestGrid.FLOOR + 1, 22, TestGrid.GLASS);
		grid.set(26, TestGrid.FLOOR + 1, 22, TestGrid.GLASS);
		assertTrue(inside(grid, 23, 22).room() != null);
	}

	@Test
	void aRoomWithoutADoorDoesNotCount() {
		TestGrid grid = cottage();
		grid.set(23, TestGrid.FLOOR, 20, TestGrid.PLANKS);
		grid.set(23, TestGrid.FLOOR + 1, 20, TestGrid.PLANKS);
		assertEquals(Reject.NO_DOOR, inside(grid, 23, 22).reject());
	}

	@Test
	void aDarkRoomDoesNotCount() {
		TestGrid grid = cottage();
		grid.lightLevel = 7;
		assertEquals(Reject.DARK, inside(grid, 23, 22).reject());
	}

	@Test
	void aClosetIsTooSmall() {
		TestGrid grid = world();
		grid.house(20, 20, 4, 4, 2, TestGrid.PLANKS, TestGrid.SPRUCE);
		assertEquals(Reject.TOO_SMALL, inside(grid, 21, 21).reject());
	}

	@Test
	void aNarrowClosetIsTooSmall() {
		TestGrid grid = world();
		// 1 wide, 4 long, 2 high inside: eight blocks of space.
		grid.house(20, 20, 3, 6, 2, TestGrid.PLANKS, TestGrid.SPRUCE);
		assertEquals(Reject.TOO_SMALL, inside(grid, 21, 22).reject());
	}

	@Test
	void aTallRoomWithATinyFloorIsCramped() {
		TestGrid grid = world();
		// 2 by 2 floor, 4 high inside: sixteen blocks of space but only four cells to stand on.
		grid.house(20, 20, 4, 4, 4, TestGrid.PLANKS, TestGrid.SPRUCE);
		assertEquals(Reject.CRAMPED, inside(grid, 21, 21).reject());
	}

	@Test
	void aHallOverFourHundredBlocksIsNotARoom() {
		TestGrid grid = world();
		grid.house(5, 10, 24, 22, 3, TestGrid.PLANKS, TestGrid.SPRUCE);
		RoomFinder.Outcome outcome = inside(grid, 15, 20);
		assertEquals(null, outcome.room());
		assertEquals(null, outcome.reject());
	}

	@Test
	void twoRoomsSharingAWallAreTwoRooms() {
		TestGrid grid = world();
		grid.house(10, 20, 7, 6, 3, TestGrid.PLANKS, TestGrid.SPRUCE);
		grid.house(16, 20, 7, 6, 3, TestGrid.PLANKS, TestGrid.SPRUCE);
		Room left = inside(grid, 13, 22).room();
		Room right = inside(grid, 19, 22).room();
		assertTrue(left != null && right != null);
		assertTrue(left.key() != right.key());
	}

	@Test
	void aRoomSealedInRockCannotBeReached() {
		TestGrid grid = world();
		int top = TestGrid.FLOOR + 6;
		// A mass of two materials, so the walls are not one block, with a room and a door carved into the middle of it.
		grid.fill(15, TestGrid.FLOOR, 15, 24, top, 35, TestGrid.PLANKS);
		grid.fill(25, TestGrid.FLOOR, 15, 35, top, 35, TestGrid.SPRUCE);
		grid.fill(20, TestGrid.FLOOR, 20, 28, TestGrid.FLOOR + 2, 24, Cell.AIR);
		grid.set(24, TestGrid.FLOOR, 19, TestGrid.DOOR);
		grid.set(24, TestGrid.FLOOR + 1, 19, TestGrid.DOOR);
		assertEquals(Reject.UNREACHABLE, inside(grid, 24, 22).reject());
	}

	@Test
	void aRoomOnAPillarHasNoWayDownToTheGround() {
		TestGrid grid = world();
		grid.fill(25, TestGrid.FLOOR, 25, 25, TestGrid.FLOOR + 14, 25, TestGrid.STONE);
		// A platform with a house on it, 15 blocks up, standing on one column.
		int base = TestGrid.FLOOR + 15;
		grid.fill(20, base - 1, 20, 30, base - 1, 30, TestGrid.BRICKS);
		grid.fill(20, base, 20, 30, base + 4, 30, Cell.AIR);
		grid.fill(21, base, 21, 27, base + 1, 26, TestGrid.PLANKS);
		grid.fill(21, base + 2, 21, 27, base + 3, 26, TestGrid.SPRUCE);
		grid.fill(22, base, 22, 26, base + 2, 25, Cell.AIR);
		grid.set(24, base, 21, TestGrid.DOOR);
		grid.set(24, base + 1, 21, TestGrid.DOOR);
		assertEquals(Reject.FLOATING, new RoomFinder(grid, CLAIM).find(24, base, 23).reject());
	}

	@Test
	void aRoomOnAMoundWithAWayDownIsFine() {
		TestGrid grid = world();
		grid.fill(18, TestGrid.FLOOR, 18, 32, TestGrid.FLOOR + 1, 32, TestGrid.STONE);
		int base = TestGrid.FLOOR + 2;
		grid.fill(21, base, 21, 27, base + 1, 26, TestGrid.PLANKS);
		grid.fill(21, base + 2, 21, 27, base + 3, 26, TestGrid.SPRUCE);
		grid.fill(22, base, 22, 26, base + 2, 25, Cell.AIR);
		grid.set(24, base, 21, TestGrid.DOOR);
		grid.set(24, base + 1, 21, TestGrid.DOOR);
		RoomFinder.Outcome outcome = new RoomFinder(grid, CLAIM).find(24, base, 23);
		assertEquals(null, outcome.reject());
		assertTrue(outcome.room() != null);
	}

	@Test
	void roomsOutsideTheClaimDoNotCount() {
		TestGrid grid = world();
		grid.house(4, 20, 7, 6, 3, TestGrid.PLANKS, TestGrid.SPRUCE);
		Claim small = new Claim(40, 40, 10);
		assertEquals(Reject.EDGE, new RoomFinder(grid, small).find(7, TestGrid.FLOOR, 22).reject());
	}

	@Test
	void sprinklingOneBlockOfEveryTypeBuysNoVariety() {
		TestGrid grid = cottage();
		String[] fancy = {"a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l"};
		for (int i = 0; i < fancy.length; i++) {
			grid.set(21 + i % 5, TestGrid.FLOOR + 2, 20, Cell.solid("minecraft:fancy_" + fancy[i]));
		}
		Room room = inside(grid, 23, 22).room();
		assertTrue(room.types() <= 4, "types " + room.types());
	}

	@Test
	void furnitureIsCollectedFromTheInsideAndTheWalls() {
		TestGrid grid = cottage();
		grid.set(22, TestGrid.FLOOR, 22, Cell.featured(Kind.OPEN, "minecraft:red_bed", Feature.BED));
		grid.set(24, TestGrid.FLOOR, 24, new Cell(Kind.SOLID, "minecraft:crafting_table", Feature.WORKSTATION, false));
		grid.set(26, TestGrid.FLOOR, 23, new Cell(Kind.SOLID, "minecraft:chest", Feature.CONTAINER, false));
		Room room = inside(grid, 23, 23).room();
		assertEquals(1, room.beds().size());
		assertEquals(1, room.workstations().size());
		assertEquals(1, room.containers().size());
	}

	@Test
	void theChunkSurveyFindsRoomsOnceAndCountsWhyOthersFailed() {
		TestGrid grid = cottage();
		grid.house(40, 20, 7, 6, 3, TestGrid.DIRT, TestGrid.DIRT);
		ChunkResult result = grid.survey(CLAIM);
		assertEquals(1, result.rooms.size());
		assertEquals(1, result.rejects.get(Reject.MONOTONE.name()));
		assertFalse(result.rejects.containsKey(Reject.NO_DOOR.name()));
	}

	@Test
	void openGroundCostsNothingToScan() {
		TestGrid grid = world();
		Survey survey = new Survey(grid, CLAIM);
		for (int x = 0; x < 60; x++) {
			for (int z = 0; z < 60; z++) {
				survey.column(x, z);
			}
		}
		// Every column reads its surface and nothing else: no cell of open sky is ever used as a seed.
		assertTrue(survey.reads() < 60 * 60 * 12, "reads " + survey.reads());
	}
}
