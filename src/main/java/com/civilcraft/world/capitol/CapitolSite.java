package com.civilcraft.world.capitol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * The designed Capitol as data: which specs make it up, where each one goes and where the stations and the seasonal pieces
 * stand. It is all read from the {@code site} object of the specs {@code capitol_*.json}, so the layout and the drawing never
 * disagree. Every position here is in the site frame: x east and z south of the spawn, y up from the ground course.
 * Nothing in this class needs a running game.
 */
final class CapitolSite {
	/** The pieces in the order they are laid. A later piece sits over an earlier one where they overlap. */
	static final List<String> PIECES = List.of("capitol_road", "capitol_garden", "capitol_quarter", "capitol_signal_quarter",
		"capitol_drill_yard", "capitol_depot", "capitol_allotments", "capitol_green", "capitol_south_row", "capitol_rampart",
		"capitol_boundary_run", "capitol_corner_post", "capitol_forecourt", "capitol_contract_office", "capitol_shop_row",
		"capitol_hall", "capitol_gatehouse");
	/** The piece that holds the spawn and the extent of the levelled ground. */
	static final String FORECOURT = "capitol_forecourt";

	/** A copy of a piece: the corner of its footprint after the turns and the quarter turns clockwise. */
	record Placement(int dx, int dz, int turns) {
	}

	record Piece(String id, boolean skin, int sizeX, int sizeY, int sizeZ, List<Placement> places) {
		int width(int turns) {
			return (turns & 1) == 0 ? sizeX : sizeZ;
		}

		int depth(int turns) {
			return (turns & 1) == 0 ? sizeZ : sizeX;
		}
	}

	/** A station and where it stands. The y is the cell the station occupies. */
	record Spot(String station, int x, int y, int z, String facing) {
	}

	/** A position in the site frame. */
	record Pos(int x, int y, int z) {
	}

	/** A rectangle of carpet laid along y: both corners included. */
	record Runner(int x1, int y, int z1, int x2, int z2) {
	}

	/**
	 * The whole site. The ground is levelled inside the {@code level} box and, when {@code round} is over 0, inside that radius
	 * of the spawn too; the skirt blends it into the land beyond.
	 */
	record Layout(List<Piece> pieces, List<Spot> stations, Pos spawn, int[] level, int round, int skirt, List<Pos> planters,
		List<Pos> accents, List<Pos> lights, List<Runner> runners) {
		@Nullable Spot spotFor(String station) {
			for (Spot spot : stations) {
				if (spot.station().equals(station)) {
					return spot;
				}
			}
			return null;
		}
	}

	private CapitolSite() {
	}

	/** Where a column of a spec lands inside its footprint after {@code turns} quarter turns clockwise, as {@code Placer.turn} does. */
	static int[] turn(int sizeX, int sizeZ, int turns, int x, int z) {
		return switch (turns & 3) {
			case 1 -> new int[] {sizeZ - 1 - z, x};
			case 2 -> new int[] {sizeX - 1 - x, sizeZ - 1 - z};
			case 3 -> new int[] {z, sizeX - 1 - x};
			default -> new int[] {x, z};
		};
	}

	/** The compass name of {@code facing} after {@code turns} quarter turns clockwise. */
	static String turnFacing(String facing, int turns) {
		String[] order = {"north", "east", "south", "west"};
		for (int i = 0; i < 4; i++) {
			if (order[i].equals(facing)) {
				return order[(i + turns) & 3];
			}
		}
		return facing;
	}

	/** Reads every piece through {@code source}, which answers with the parsed spec of an id. */
	static Layout parse(Function<String, JsonObject> source) {
		List<Piece> pieces = new ArrayList<>();
		Map<String, Spot> stations = new LinkedHashMap<>();
		List<Pos> planters = new ArrayList<>();
		List<Pos> accents = new ArrayList<>();
		List<Pos> lights = new ArrayList<>();
		List<Runner> runners = new ArrayList<>();
		@Nullable Pos spawn = null;
		int[] level = {-60, -50, 60, 68};
		int skirt = 8;
		int round = 0;
		for (String id : PIECES) {
			JsonObject spec = source.apply(id);
			JsonObject site = spec.getAsJsonObject("site");
			if (site == null) {
				throw new IllegalArgumentException(id + " has no site block");
			}
			JsonArray size = spec.getAsJsonArray("size");
			List<Placement> places = new ArrayList<>();
			for (JsonElement each : site.getAsJsonArray("place")) {
				JsonArray p = each.getAsJsonArray();
				places.add(new Placement(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
			}
			Piece piece = new Piece(id, site.get("mode").getAsString().equals("skin"), size.get(0).getAsInt(), size.get(1).getAsInt(),
				size.get(2).getAsInt(), List.copyOf(places));
			pieces.add(piece);
			// Anchors are written for the first copy of a piece, so only a piece placed once may carry any.
			Placement first = places.getFirst();
			if (site.has("stations")) {
				for (Map.Entry<String, JsonElement> entry : site.getAsJsonObject("stations").entrySet()) {
					JsonArray a = entry.getValue().getAsJsonArray();
					int[] at = turn(piece.sizeX(), piece.sizeZ(), first.turns(), a.get(0).getAsInt(), a.get(2).getAsInt());
					Spot spot = new Spot(entry.getKey(), first.dx() + at[0], a.get(1).getAsInt(), first.dz() + at[1],
						turnFacing(a.get(3).getAsString(), first.turns()));
					if (stations.put(entry.getKey(), spot) != null) {
						throw new IllegalArgumentException("station " + entry.getKey() + " has two anchors");
					}
				}
			}
			if (site.has("spawn")) {
				JsonArray a = site.getAsJsonArray("spawn");
				int[] at = turn(piece.sizeX(), piece.sizeZ(), first.turns(), a.get(0).getAsInt(), a.get(2).getAsInt());
				spawn = new Pos(first.dx() + at[0], a.get(1).getAsInt(), first.dz() + at[1]);
			}
			if (site.has("level")) {
				JsonArray a = site.getAsJsonArray("level");
				level = new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()};
			}
			if (site.has("round")) {
				round = site.get("round").getAsInt();
			}
			if (site.has("skirt")) {
				skirt = site.get("skirt").getAsInt();
			}
			if (site.has("season")) {
				JsonObject season = site.getAsJsonObject("season");
				read(season, "planters", piece, first, planters);
				read(season, "accents", piece, first, accents);
				read(season, "lights", piece, first, lights);
				if (season.has("runners")) {
					for (JsonElement each : season.getAsJsonArray("runners")) {
						JsonArray a = each.getAsJsonArray();
						int[] low = turn(piece.sizeX(), piece.sizeZ(), first.turns(), a.get(0).getAsInt(), a.get(2).getAsInt());
						int[] high = turn(piece.sizeX(), piece.sizeZ(), first.turns(), a.get(3).getAsInt(), a.get(4).getAsInt());
						runners.add(new Runner(first.dx() + Math.min(low[0], high[0]), a.get(1).getAsInt(), first.dz() + Math.min(low[1], high[1]),
							first.dx() + Math.max(low[0], high[0]), first.dz() + Math.max(low[1], high[1])));
					}
				}
			}
		}
		if (spawn == null) {
			throw new IllegalArgumentException("no piece names the spawn");
		}
		return new Layout(List.copyOf(pieces), List.copyOf(stations.values()), spawn, level, round, skirt, List.copyOf(planters),
			List.copyOf(accents), List.copyOf(lights), List.copyOf(runners));
	}

	private static void read(JsonObject season, String key, Piece piece, Placement first, List<Pos> into) {
		if (!season.has(key)) {
			return;
		}
		for (JsonElement each : season.getAsJsonArray(key)) {
			JsonArray a = each.getAsJsonArray();
			int[] at = turn(piece.sizeX(), piece.sizeZ(), first.turns(), a.get(0).getAsInt(), a.get(2).getAsInt());
			into.add(new Pos(first.dx() + at[0], a.get(1).getAsInt(), first.dz() + at[1]));
		}
	}
}
