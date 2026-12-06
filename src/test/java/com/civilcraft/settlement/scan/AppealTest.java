package com.civilcraft.settlement.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AppealTest {
	private static final Claim CLAIM = new Claim(0, 0, 96);

	private static Spot spot(int n) {
		return new Spot(Cells.pack(n, 70, n), "minecraft:red_bed");
	}

	private static Spot table(long pos, String block) {
		return new Spot(pos, block);
	}

	/** A room worked out by hand: {@code types} wall types, and the given furniture. */
	private static Room room(int index, int width, int depth, int types, String palette, int beds, List<Spot> workstations, int chests, int decor) {
		int x = index * 10;
		List<Spot> bedSpots = new ArrayList<>();
		for (int i = 0; i < beds; i++) {
			bedSpots.add(new Spot(Cells.pack(x, 70, i), "minecraft:red_bed"));
		}
		List<Spot> chestSpots = new ArrayList<>();
		for (int i = 0; i < chests; i++) {
			chestSpots.add(new Spot(Cells.pack(x + 1, 70, i), "minecraft:chest"));
		}
		List<Spot> decorSpots = new ArrayList<>();
		for (int i = 0; i < decor; i++) {
			decorSpots.add(new Spot(Cells.pack(x + 2, 70, i), "minecraft:lantern"));
		}
		return new Room(Cells.pack(x, 70, 0), x, 70, 0, x + width - 1, 72, depth - 1, width * depth * 3, 70, types, palette, bedSpots, workstations, chestSpots, decorSpots);
	}

	private static ChunkResult chunk(Room... rooms) {
		ChunkResult result = new ChunkResult();
		result.rooms.addAll(List.of(rooms));
		return result;
	}

	private static List<Spot> stations(int index, String... blocks) {
		List<Spot> spots = new ArrayList<>();
		for (int i = 0; i < blocks.length; i++) {
			spots.add(table(Cells.pack(index * 10 + 3, 70, i), blocks[i]));
		}
		return spots;
	}

	@Test
	void aDecentRoomIsWorthFifty() {
		// 8 block types (16), one bed (8), two kinds of workstation (12), a chest (2), two decorations (2) on top of the base 10.
		Room decent = room(1, 5, 4, 8, "a|b|c|d|e|f|g|h", 1, stations(1, "minecraft:smithing_table", "minecraft:loom"), 1, 2);
		Appeal appeal = Appeal.compute(List.of(chunk(decent)), CLAIM, 0);
		assertEquals(50, appeal.roomScore());
		assertEquals(50, appeal.total());
	}

	@Test
	void fiveDecentRoomsReachAHamletAtTwoFifty() {
		Room[] rooms = new Room[5];
		for (int i = 0; i < 5; i++) {
			// Different shapes, so they are five rooms and not five copies.
			rooms[i] = room(i + 1, 4 + i, 4 + i % 2, 8, "a|b|c|d|e|f|g|h", 1, stations(i + 1, "minecraft:smithing_table", "minecraft:loom"), 1, 2);
		}
		Appeal appeal = Appeal.compute(List.of(chunk(rooms)), CLAIM, 0);
		assertEquals(250, appeal.total());
		assertEquals(2, com.civilcraft.settlement.Tiers.forAppeal(appeal.total()));
	}

	@Test
	void theBestPossibleRoomIsWorthSeventyEight() {
		Room best = room(1, 6, 6, 12, "a|b|c|d|e|f|g|h|i|j|k|l", 2,
			stations(1, "minecraft:smithing_table", "minecraft:loom", "minecraft:composter"), 2, 6);
		assertEquals(78, Appeal.compute(List.of(chunk(best)), CLAIM, 0).roomScore());
	}

	@Test
	void extrasBeyondTheCapsEarnNothing() {
		Room lavish = room(1, 6, 6, 20, "a|b|c|d|e|f|g|h|i|j|k|l|m|n|o|p|q|r|s|t", 5,
			stations(1, "minecraft:smithing_table", "minecraft:loom", "minecraft:composter", "minecraft:grindstone", "minecraft:smoker"), 9, 30);
		assertEquals(78, Appeal.compute(List.of(chunk(lavish)), CLAIM, 0).roomScore());
	}

	@Test
	void aWallOfOneKindOfTableCountsOnce() {
		List<Spot> tables = new ArrayList<>();
		for (int i = 0; i < 12; i++) {
			tables.add(table(Cells.pack(3, 70, i), "minecraft:crafting_table"));
		}
		Room room = room(1, 5, 5, 4, "a|b|c|d", 0, tables, 0, 0);
		// Base 10, 4 types, one workstation kind.
		assertEquals(10 + 8 + 6, Appeal.compute(List.of(chunk(room)), CLAIM, 0).roomScore());
	}

	@Test
	void copiesBeyondTheThirdCountHalf() {
		Room[] rooms = new Room[5];
		for (int i = 0; i < 5; i++) {
			rooms[i] = room(i + 1, 5, 4, 6, "a|b|c|d|e|f", 1, List.of(), 0, 0);
		}
		// Each is 10 + 12 + 8 = 30; three at full price, two at half.
		Appeal appeal = Appeal.compute(List.of(chunk(rooms)), CLAIM, 0);
		assertEquals(3 * 30 + 2 * 15, appeal.roomScore());
	}

	@Test
	void aTurnedCopyIsStillACopy() {
		Room[] rooms = new Room[4];
		for (int i = 0; i < 4; i++) {
			rooms[i] = i % 2 == 0 ? room(i + 1, 5, 4, 6, "a|b|c|d|e|f", 0, List.of(), 0, 0) : room(i + 1, 4, 5, 6, "a|b|c|d|e|f", 0, List.of(), 0, 0);
		}
		assertEquals(3 * 22 + 11, Appeal.compute(List.of(chunk(rooms)), CLAIM, 0).roomScore());
	}

	@Test
	void aCopyWithOneBlockChangedIsStillACopy() {
		Room[] rooms = new Room[5];
		String[] palettes = {"a|b|c|d|e|f", "a|b|c|d|e|g", "a|b|c|d|e|h", "a|b|c|d|e|i", "a|b|c|d|e|j"};
		for (int i = 0; i < 5; i++) {
			rooms[i] = room(i + 1, 5, 4, 6, palettes[i], 0, List.of(), 0, 0);
		}
		assertEquals(3 * 22 + 2 * 11, Appeal.compute(List.of(chunk(rooms)), CLAIM, 0).roomScore());
	}

	@Test
	void trulyDifferentRoomsOfOneSizeAreNotCopies() {
		Room[] rooms = {
			room(1, 5, 4, 6, "a|b|c|d|e|f", 0, List.of(), 0, 0), room(2, 5, 4, 6, "g|h|i|j|k|l", 0, List.of(), 0, 0),
			room(3, 5, 4, 6, "a|b|m|n|o|p", 0, List.of(), 0, 0), room(4, 5, 4, 6, "q|r|s|t|u|v", 0, List.of(), 0, 0)};
		assertEquals(4 * 22, Appeal.compute(List.of(chunk(rooms)), CLAIM, 0).roomScore());
	}

	@Test
	void aBedOrTableSharedByTwoRoomsIsPaidOnce() {
		Spot sharedBed = spot(5);
		Spot sharedTable = table(Cells.pack(6, 70, 6), "minecraft:loom");
		Room a = new Room(Cells.pack(0, 70, 0), 0, 70, 0, 4, 72, 4, 60, 70, 4, "a|b|c|d", List.of(sharedBed), List.of(sharedTable), List.of(), List.of());
		Room b = new Room(Cells.pack(6, 70, 0), 6, 70, 0, 11, 72, 5, 60, 70, 5, "a|b|c|d|e", List.of(sharedBed), List.of(sharedTable), List.of(), List.of());
		Appeal appeal = Appeal.compute(List.of(chunk(a, b)), CLAIM, 0);
		assertEquals(10 + 8 + 8 + 6 + 10 + 10, appeal.roomScore());
		assertEquals(1, appeal.homes().size());
	}

	@Test
	void theSameRoomFoundByTwoChunksCountsOnce() {
		Room room = room(1, 5, 4, 6, "a|b|c|d|e|f", 0, List.of(), 0, 0);
		assertEquals(22, Appeal.compute(List.of(chunk(room), chunk(room)), CLAIM, 0).roomScore());
	}

	@Test
	void roomsUnderTheGroundCountHalf() {
		Room cellar = new Room(Cells.pack(5, -10, 5), 5, -10, 5, 9, -8, 8, 60, -10, 6, "a|b|c|d|e|f", List.of(), List.of(), List.of(), List.of());
		assertEquals(11, Appeal.compute(List.of(chunk(cellar)), CLAIM, 0).roomScore());
	}

	@Test
	void roomsOverTheEdgeOfTheClaimAreLeftOut() {
		Room edge = new Room(Cells.pack(94, 70, 0), 94, 70, 0, 98, 72, 4, 60, 70, 6, "a|b|c|d|e|f", List.of(), List.of(), List.of(), List.of());
		assertEquals(0, Appeal.compute(List.of(chunk(edge)), CLAIM, 0).roomScore());
	}

	@Test
	void onlySixtyRoomsCount() {
		Room[] rooms = new Room[70];
		for (int i = 0; i < rooms.length; i++) {
			// A different width each, so none is a copy of another.
			rooms[i] = new Room(Cells.pack(i, 70, i), 0, 70, 0, 4 + i, 72, 4, 60, 70, 6, "p" + i, List.of(), List.of(), List.of(), List.of());
		}
		Appeal appeal = Appeal.compute(List.of(chunk(rooms)), new Claim(50, 0, 96), 0);
		assertEquals(Appeal.MAX_ROOMS, appeal.rooms().size());
		assertEquals(70, appeal.roomsFound());
	}

	@Test
	void thePublicBonusFollowsTheCatalog() {
		ChunkResult result = new ChunkResult();
		result.roads = 400;
		result.crops = 95;
		result.pens = new ArrayList<>(List.of(1L, 2L));
		result.bell = true;
		result.lit = 50;
		result.columns = 100;
		Appeal appeal = Appeal.compute(List.of(result), CLAIM, 0);
		assertEquals(20, appeal.roads());
		assertEquals(15, appeal.farms());
		assertEquals(20, appeal.pens());
		assertEquals(10, appeal.bell());
		assertEquals(30, appeal.light());
		assertEquals(95, appeal.total());
	}

	@Test
	void thePublicBonusStopsAtTwoHundred() {
		ChunkResult result = new ChunkResult();
		result.roads = 100_000;
		result.crops = 100_000;
		result.pens = new ArrayList<>(List.of(1L, 2L, 3L, 4L, 5L, 6L));
		result.bell = true;
		result.lit = 100;
		result.columns = 100;
		assertEquals(200, Appeal.compute(List.of(result), CLAIM, 0).total());
	}

	@Test
	void masonsAddAPercentageToTheTotal() {
		Room decent = room(1, 5, 4, 8, "a|b|c|d|e|f|g|h", 1, stations(1, "minecraft:smithing_table", "minecraft:loom"), 1, 2);
		assertEquals(53, Appeal.compute(List.of(chunk(decent)), CLAIM, 5).total());
	}

	@Test
	void rejectedSpacesAreTotalledSoPlayersCanSeeWhy() {
		ChunkResult a = new ChunkResult();
		a.rejects.put("DARK", 2);
		ChunkResult b = new ChunkResult();
		b.rejects.put("DARK", 1);
		b.rejects.put("NO_DOOR", 4);
		Appeal appeal = Appeal.compute(List.of(a, b), CLAIM, 0);
		assertEquals(3, appeal.rejects().get("DARK"));
		assertEquals(4, appeal.rejects().get("NO_DOOR"));
	}

	@Test
	void homesAndSitesComeFromCountedRoomsOnly() {
		Room decent = room(1, 5, 4, 8, "a|b|c|d|e|f|g|h", 2, stations(1, "minecraft:smithing_table"), 1, 0);
		Appeal appeal = Appeal.compute(List.of(chunk(decent)), CLAIM, 0);
		assertEquals(2, appeal.homes().size());
		assertTrue(appeal.sites().stream().anyMatch(site -> site.block().equals("minecraft:smithing_table")));
	}
}
