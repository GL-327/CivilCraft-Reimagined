package com.civilcraft.world.capitol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import com.civilcraft.world.structure.StructureSpec;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The designed Capitol as the specs describe it: they load, every station has a home and the homes are on the site. */
class CapitolSiteTest {
	private static final Path FOLDER = Path.of("structures");
	/** The protected radius, kept a little under so nothing stands on the edge of it. */
	private static final int RADIUS = 96 - 4;
	/** Station ids that settlements place themselves. The Capitol kit leaves these alone. */
	private static final Set<String> SETTLEMENT_ONLY = Set.of("underground_auctioneer");
	/** Types whose id is a constant or comes from a table, so the scan of the sources cannot see them. */
	private static final List<String> HIDDEN = List.of("banker", "capitol_reforge_anvil", "enchanting_lectern", "slayer_altar",
		"shop_mining", "shop_farming", "shop_foraging", "shop_fishing", "shop_mob_drops", "shop_brewing", "shop_building",
		"shop_food", "shop_tools", "shop_stations");

	private static JsonObject read(String id) {
		try {
			return JsonParser.parseString(Files.readString(FOLDER.resolve(id + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException(id + " cannot be read: " + e.getMessage());
		}
	}

	private static CapitolSite.Layout layout() {
		return CapitolSite.parse(CapitolSiteTest::read);
	}

	/** The blocks of a spec as a grid of role names, built from the same ops the placer reads. */
	private static final class Grid {
		final int sx;
		final int sy;
		final int sz;
		final String[][][] roles;

		Grid(JsonObject spec) {
			JsonArray size = spec.getAsJsonArray("size");
			sx = size.get(0).getAsInt();
			sy = size.get(1).getAsInt();
			sz = size.get(2).getAsInt();
			roles = new String[sx][sy][sz];
			for (JsonElement each : spec.getAsJsonArray("ops")) {
				JsonObject op = each.getAsJsonObject();
				String role = op.get("block").getAsString();
				int[] lo = new int[3];
				int[] hi = new int[3];
				if (op.get("op").getAsString().equals("set")) {
					for (int a = 0; a < 3; a++) {
						lo[a] = op.getAsJsonArray("pos").get(a).getAsInt();
						hi[a] = lo[a];
					}
				} else {
					JsonArray box = op.getAsJsonArray("box");
					for (int a = 0; a < 3; a++) {
						lo[a] = Math.min(box.get(a).getAsInt(), box.get(a + 3).getAsInt());
						hi[a] = Math.max(box.get(a).getAsInt(), box.get(a + 3).getAsInt());
					}
				}
				assertTrue(lo[0] >= 0 && lo[1] >= 0 && lo[2] >= 0 && hi[0] < sx && hi[1] < sy && hi[2] < sz, "an op is outside the spec");
				for (int x = lo[0]; x <= hi[0]; x++) {
					for (int y = lo[1]; y <= hi[1]; y++) {
						for (int z = lo[2]; z <= hi[2]; z++) {
							roles[x][y][z] = role.equals("air") ? null : role;
						}
					}
				}
			}
		}

		boolean solid(int x, int y, int z) {
			return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz && roles[x][y][z] != null;
		}

		/** Empty, and anything above the top of the spec is empty. */
		boolean air(int x, int y, int z) {
			return x >= 0 && y >= 0 && z >= 0 && x < sx && z < sz && (y >= sy || roles[x][y][z] == null);
		}
	}

	/** Ids named in the sources with {@code StationType.of("id"}, less the settlement ones, and the ones the scan cannot see. */
	private static Set<String> expectedStations() throws IOException {
		Set<String> ids = new TreeSet<>(HIDDEN);
		Pattern pattern = Pattern.compile("StationType\\.of\\(\\s*\"([a-z_]+)\"");
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			for (Path file : files.filter(p -> p.toString().endsWith(".java") && !p.endsWith("StationType.java")).toList()) {
				Matcher matcher = pattern.matcher(Files.readString(file, StandardCharsets.UTF_8));
				while (matcher.find()) {
					ids.add(matcher.group(1));
				}
			}
		}
		ids.removeAll(SETTLEMENT_ONLY);
		return ids;
	}

	@Test
	void everySpecOfTheSiteLoadsWithinTheLimits() {
		for (String id : CapitolSite.PIECES) {
			JsonObject spec = read(id);
			JsonArray size = spec.getAsJsonArray("size");
			for (JsonElement axis : size) {
				assertTrue(axis.getAsInt() >= 1 && axis.getAsInt() <= 128, id + " is over the placer's 128 limit");
			}
			assertTrue(spec.getAsJsonObject("palette").size() <= 16, id + " names more than 16 blocks");
			assertTrue(spec.getAsJsonArray("entrances").size() >= 2, id + " has fewer than two entrances");
			new Grid(spec);
		}
		assertEquals(CapitolSite.PIECES.size(), layout().pieces().size());
	}

	/** The placer's own reader accepts every spec of the site: each block state parses and the grid has blocks in it. */
	@Test
	void thePlacerReadsEverySpec() {
		TestItems.bootstrap();
		for (String id : CapitolSite.PIECES) {
			StructureSpec spec = StructureSpec.load(id);
			assertNotNull(spec, id + " does not load");
			JsonArray size = read(id).getAsJsonArray("size");
			assertEquals(size.get(0).getAsInt(), spec.sizeX());
			assertEquals(size.get(1).getAsInt(), spec.sizeY());
			assertEquals(size.get(2).getAsInt(), spec.sizeZ());
			assertFalse(spec.cells().isEmpty(), id + " has no blocks");
		}
	}

	@Test
	void noTwoPiecesShareTheirBlocksOrTheirFootprint() {
		Map<String, String> blocks = new HashMap<>();
		Map<String, String> footprints = new HashMap<>();
		for (String id : CapitolSite.PIECES) {
			JsonObject spec = read(id);
			TreeSet<String> set = new TreeSet<>();
			for (JsonElement value : spec.getAsJsonObject("palette").asMap().values()) {
				set.add(value.getAsString());
			}
			assertEquals(null, blocks.put(String.join(",", set), id), id + " uses the same blocks as another piece");
			JsonArray size = spec.getAsJsonArray("size");
			assertEquals(null, footprints.put(size.get(0) + "x" + size.get(2), id), id + " has the footprint of another piece");
		}
	}

	@Test
	void everyStationHasAnAnchor() throws IOException {
		CapitolSite.Layout layout = layout();
		Set<String> anchored = new TreeSet<>();
		for (CapitolSite.Spot spot : layout.stations()) {
			anchored.add(spot.station());
		}
		Set<String> expected = expectedStations();
		Set<String> missing = new TreeSet<>(expected);
		missing.removeAll(anchored);
		assertTrue(missing.isEmpty(), "stations without an anchor: " + missing);
		Set<String> unknown = new TreeSet<>(anchored);
		unknown.removeAll(expected);
		assertTrue(unknown.isEmpty(), "anchors for stations that do not exist: " + unknown);
	}

	@Test
	void anchorsFallInsideTheSite() {
		CapitolSite.Layout layout = layout();
		int[] box = layout.level();
		for (CapitolSite.Spot spot : layout.stations()) {
			assertTrue(spot.x() >= box[0] && spot.x() <= box[2] && spot.z() >= box[1] && spot.z() <= box[3], spot + " is outside the levelled ground");
			assertTrue(Math.hypot(spot.x(), spot.z()) <= RADIUS, spot + " is too far from the spawn");
		}
		// Every block, not the box round each piece: a diagonal piece of the boundary has empty corners far past the radius.
		for (CapitolSite.Piece piece : layout.pieces()) {
			Grid grid = new Grid(read(piece.id()));
			for (int x = 0; x < grid.sx; x++) {
				for (int z = 0; z < grid.sz; z++) {
					boolean built = false;
					for (int y = 0; y < grid.sy && !built; y++) {
						built = grid.solid(x, y, z);
					}
					if (!built) {
						continue;
					}
					for (CapitolSite.Placement place : piece.places()) {
						int[] at = CapitolSite.turn(piece.sizeX(), piece.sizeZ(), place.turns(), x, z);
						double far = Math.hypot(place.dx() + at[0], place.dz() + at[1]);
						assertTrue(far <= 96, piece.id() + " has a block " + (int) Math.ceil(far) + " blocks from the spawn, past the protected radius");
					}
				}
			}
		}
		assertEquals(0, layout.spawn().x());
		assertEquals(0, layout.spawn().z());
	}

	@Test
	void everyAnchorStandsOnFloorWithRoomOverIt() {
		CapitolSite.Layout layout = layout();
		for (String id : CapitolSite.PIECES) {
			JsonObject spec = read(id);
			JsonObject site = spec.getAsJsonObject("site");
			Grid grid = new Grid(spec);
			if (site.has("stations")) {
				for (Map.Entry<String, JsonElement> entry : site.getAsJsonObject("stations").entrySet()) {
					JsonArray a = entry.getValue().getAsJsonArray();
					standable(id, entry.getKey(), grid, a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
				}
			}
			if (site.has("spawn")) {
				JsonArray a = site.getAsJsonArray("spawn");
				standable(id, "spawn", grid, a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
			}
			if (site.has("season")) {
				JsonObject season = site.getAsJsonObject("season");
				for (JsonElement each : season.getAsJsonArray("planters")) {
					JsonArray a = each.getAsJsonArray();
					assertTrue(grid.air(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()), id + " planter slot " + a + " is not empty");
					assertTrue(grid.air(a.get(0).getAsInt(), a.get(1).getAsInt() + 1, a.get(2).getAsInt()), id + " planter " + a + " has no room above");
				}
				for (String key : List.of("accents", "lights")) {
					for (JsonElement each : season.getAsJsonArray(key)) {
						JsonArray a = each.getAsJsonArray();
						assertTrue(grid.air(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()), id + " " + key + " slot " + a + " is not empty");
					}
				}
			}
		}
		assertNotNull(layout.spotFor("tunnel_gate"), "the tunnel gate needs an anchor for the tunnel code");
	}

	private static void standable(String id, String what, Grid grid, int x, int y, int z) {
		assertTrue(grid.air(x, y, z), id + ": " + what + " is not on an empty cell");
		assertTrue(grid.air(x, y + 1, z), id + ": " + what + " has no room above it");
		assertTrue(grid.air(x, y + 2, z), id + ": " + what + " has no head room");
		assertTrue(y == 0 || grid.solid(x, y - 1, z), id + ": " + what + " has no floor under it");
	}

	@Test
	void theBuildingsDoNotOverlapEachOther() {
		CapitolSite.Layout layout = layout();
		Set<String> solid = Set.of("capitol_forecourt", "capitol_hall", "capitol_contract_office", "capitol_shop_row", "capitol_garden",
			"capitol_gatehouse", "capitol_corner_post", "capitol_quarter", "capitol_signal_quarter", "capitol_drill_yard",
			"capitol_depot", "capitol_allotments", "capitol_green", "capitol_south_row");
		List<int[]> boxes = new ArrayList<>();
		List<String> names = new ArrayList<>();
		for (CapitolSite.Piece piece : layout.pieces()) {
			if (!solid.contains(piece.id())) {
				continue;
			}
			for (CapitolSite.Placement place : piece.places()) {
				boxes.add(new int[] {place.dx(), place.dz(), place.dx() + piece.width(place.turns()) - 1, place.dz() + piece.depth(place.turns()) - 1});
				names.add(piece.id());
			}
		}
		for (int i = 0; i < boxes.size(); i++) {
			for (int j = i + 1; j < boxes.size(); j++) {
				int[] a = boxes.get(i);
				int[] b = boxes.get(j);
				boolean apart = a[2] < b[0] || b[2] < a[0] || a[3] < b[1] || b[3] < a[1];
				assertTrue(apart, names.get(i) + " overlaps " + names.get(j));
			}
		}
	}

	@Test
	void levelledPiecesLieInsideTheLevelledBox() {
		CapitolSite.Layout layout = layout();
		int[] box = layout.level();
		Set<String> seen = new HashSet<>();
		for (CapitolSite.Piece piece : layout.pieces()) {
			seen.add(piece.id());
			if (piece.skin()) {
				continue;
			}
			for (CapitolSite.Placement place : piece.places()) {
				assertTrue(place.dx() >= box[0] && place.dz() >= box[1], piece.id() + " starts outside the levelled ground");
				assertTrue(place.dx() + piece.width(place.turns()) - 1 <= box[2] && place.dz() + piece.depth(place.turns()) - 1 <= box[3],
					piece.id() + " ends outside the levelled ground");
			}
		}
		assertFalse(seen.isEmpty());
	}

	@Test
	void turnsMatchThePlacer() {
		// A column of a 3 by 5 spec after each quarter turn: the same table Placer.turn uses.
		assertEquals(List.of(4, 0), ints(CapitolSite.turn(3, 5, 1, 0, 0)));
		assertEquals(List.of(2, 4), ints(CapitolSite.turn(3, 5, 2, 0, 0)));
		assertEquals(List.of(0, 2), ints(CapitolSite.turn(3, 5, 3, 0, 0)));
		assertEquals("east", CapitolSite.turnFacing("north", 1));
		assertEquals("north", CapitolSite.turnFacing("west", 1));
		assertEquals("south", CapitolSite.turnFacing("north", 2));
	}

	private static List<Integer> ints(int[] values) {
		List<Integer> list = new ArrayList<>();
		for (int v : values) {
			list.add(v);
		}
		return list;
	}
}
