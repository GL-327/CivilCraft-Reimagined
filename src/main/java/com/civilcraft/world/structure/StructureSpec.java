package com.civilcraft.world.structure;

import com.civilcraft.CivilCraft;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * One structure spec turned into a block grid, built the way {@code tools/structure-mcp/structure_tool/spec.py} builds it: a
 * palette of roles, then {@code set}, {@code fill} and {@code hollow} ops in order, later ops over earlier ones. Y 0 is the
 * ground course. A spec that cannot be read is logged once and left out.
 */
public final class StructureSpec {
	/** One block of the grid. */
	public record Cell(int x, int y, int z, BlockState state) {
	}

	/** A chest or barrel, with the loot table that fills it. */
	public record LootMarker(int x, int y, int z, String kind, String facing, String table) {
	}

	/** Something somebody wrote, left on a lectern. A blank line of {@code pages} starts a new page. */
	public record NoteMarker(int x, int y, int z, String facing, String title, List<String> pages) {
	}

	/** An armour stand. {@code look} is {@code plate}, {@code ash} or the id of an armour set. */
	public record StandMarker(int x, int y, int z, float yaw, String look) {
	}

	/** Mobs that belong at a spot. Read now; they are placed in a later step. */
	public record SpawnMarker(int x, int y, int z, String mob, int count) {
	}

	/**
	 * Where a world boss's arena keeps its things, in spec cells: the corner of the first plot of its grid, the plot size and
	 * the gutter between plots, and the top block of the plinth. A spec with none gets the plot grid of the Levelling Ground.
	 */
	public record Anchors(int originX, int originY, int originZ, int plot, int gutter, int plinthX, int plinthY, int plinthZ) {
	}

	/** One bollard of the Dry Harbour: the cell it stands in and the terrace it is on, {@code floor}, {@code shelf} or {@code quay}. */
	public record Bollard(int x, int y, int z, String terrace) {
	}

	/**
	 * Where the Dry Harbour keeps its tide, in spec cells: the basin the water fills, the y of the top block of each terrace,
	 * the bollards and the sump the water drains to.
	 */
	public record Harbour(int minX, int minZ, int maxX, int maxZ, int floorY, int shelfY, int quayY, List<Bollard> bollards, int sumpX, int sumpY, int sumpZ) {
	}

	/**
	 * Where the Sundial Court keeps its dial, in spec cells: the middle of the dial, the radius of each ring, the twelve hour
	 * stones clockwise from north and the tip of the gnomon.
	 */
	public record Dial(int centreX, int centreY, int centreZ, int floorY, List<Integer> rings, List<int[]> hours, int tipX, int tipY, int tipZ) {
	}

	/** A named box of spec cells, both corners included. */
	public record Zone(String name, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	}

	private static final String RESOURCE = "/data/civilcraft/structure_specs/";
	private static final Map<String, StructureSpec> LOADED = new HashMap<>();
	private static final Set<String> FAILED = new HashSet<>();

	private final String id;
	private final int sizeX;
	private final int sizeY;
	private final int sizeZ;
	private final List<BlockState> states;
	/** By palette index: the block works out its own joins because the spec did not spell them out. */
	private final boolean[] joins;
	private final int[] grid;
	private final int[] lowest;
	private final List<LootMarker> loot;
	private final List<StandMarker> stands;
	private final List<SpawnMarker> spawns;
	private final List<NoteMarker> notes;
	private final Anchors anchors;
	private final @Nullable Harbour harbour;
	private final @Nullable Dial dial;
	private final Map<String, Zone> zones;

	private StructureSpec(String id, int[] size, List<BlockState> states, boolean[] joins, int[] grid, List<LootMarker> loot, List<StandMarker> stands,
		List<SpawnMarker> spawns, List<NoteMarker> notes, Anchors anchors, @Nullable Harbour harbour, @Nullable Dial dial, Map<String, Zone> zones) {
		this.id = id;
		this.sizeX = size[0];
		this.sizeY = size[1];
		this.sizeZ = size[2];
		this.states = states;
		this.joins = joins;
		this.grid = grid;
		this.lowest = new int[sizeX * sizeZ];
		for (int x = 0; x < sizeX; x++) {
			for (int z = 0; z < sizeZ; z++) {
				int y = 0;
				while (y < sizeY && states.get(grid[(x * sizeY + y) * sizeZ + z]).isAir()) {
					y++;
				}
				lowest[x * sizeZ + z] = y < sizeY ? y : -1;
			}
		}
		this.loot = loot;
		this.stands = stands;
		this.spawns = spawns;
		this.notes = notes;
		this.anchors = anchors;
		this.harbour = harbour;
		this.dial = dial;
		this.zones = zones;
	}

	/** The spec with this id from the jar, or null when it is missing or bad. Each answer is kept, and a failure is logged once. */
	public static synchronized @Nullable StructureSpec load(String id) {
		StructureSpec known = LOADED.get(id);
		if (known != null || FAILED.contains(id)) {
			return known;
		}
		try (InputStream in = StructureSpec.class.getResourceAsStream(RESOURCE + id + ".json")) {
			if (in == null) {
				throw new IllegalArgumentException("no such spec file");
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				StructureSpec spec = parse(id, JsonParser.parseReader(reader).getAsJsonObject());
				LOADED.put(id, spec);
				return spec;
			}
		} catch (IOException | RuntimeException e) {
			FAILED.add(id);
			CivilCraft.LOGGER.warn("Structure spec {} is skipped: {}", id, e.getMessage());
			return null;
		}
	}

	static StructureSpec parse(String id, JsonObject json) {
		int[] size = triple(json.get("size"), "size");
		for (int axis : size) {
			if (axis < 1 || axis > 128) {
				throw new IllegalArgumentException("every size value must be 1 to 128");
			}
		}
		List<BlockState> states = new ArrayList<>();
		states.add(Blocks.AIR.defaultBlockState());
		// A block whose joins the spec spells out keeps them, so the same state written bare is a separate entry.
		List<Boolean> spelled = new ArrayList<>();
		spelled.add(false);
		Map<String, Integer> roles = new HashMap<>();
		roles.put("air", 0);
		for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("palette").entrySet()) {
			if (entry.getKey().equals("air")) {
				continue;
			}
			BlockStateParser.BlockResult parsed = parsed(entry.getValue().getAsString());
			BlockState state = parsed.blockState();
			boolean spells = Joins.shaped(parsed.properties().keySet());
			int at = -1;
			for (int i = 0; i < states.size() && at < 0; i++) {
				at = states.get(i) == state && spelled.get(i) == spells ? i : -1;
			}
			if (at < 0) {
				at = states.size();
				states.add(state);
				spelled.add(spells);
			}
			roles.put(entry.getKey(), at);
		}
		boolean[] joins = new boolean[states.size()];
		for (int i = 0; i < joins.length; i++) {
			joins[i] = !spelled.get(i) && Joins.joins(states.get(i));
		}
		int[] grid = new int[size[0] * size[1] * size[2]];
		JsonArray ops = json.has("ops") ? json.getAsJsonArray("ops") : new JsonArray();
		for (int i = 0; i < ops.size(); i++) {
			apply(grid, size, roles, ops.get(i).getAsJsonObject(), i);
		}
		List<LootMarker> loot = new ArrayList<>();
		for (JsonElement each : array(json, "loot")) {
			JsonObject o = each.getAsJsonObject();
			int[] p = triple(o.get("pos"), "loot pos");
			inside(p, size, "loot");
			loot.add(new LootMarker(p[0], p[1], p[2], text(o, "kind", "chest"), text(o, "facing", "north"), text(o, "table", id)));
			if (!loot.getLast().kind().equals("chest") && !loot.getLast().kind().equals("barrel")) {
				throw new IllegalArgumentException("loot kind " + loot.getLast().kind() + " is not chest or barrel");
			}
		}
		List<StandMarker> stands = new ArrayList<>();
		for (JsonElement each : array(json, "stands")) {
			JsonObject o = each.getAsJsonObject();
			int[] p = triple(o.get("pos"), "stand pos");
			inside(p, size, "stand");
			String look = text(o, "look", "plate");
			stands.add(new StandMarker(p[0], p[1], p[2], o.has("yaw") ? o.get("yaw").getAsFloat() : 0, look));
		}
		List<SpawnMarker> spawns = new ArrayList<>();
		for (JsonElement each : array(json, "spawns")) {
			JsonObject o = each.getAsJsonObject();
			int[] p = triple(o.get("pos"), "spawn pos");
			spawns.add(new SpawnMarker(p[0], p[1], p[2], text(o, "mob", ""), o.has("count") ? o.get("count").getAsInt() : 1));
		}
		return new StructureSpec(id, size, List.copyOf(states), joins, grid, List.copyOf(loot), List.copyOf(stands), List.copyOf(spawns),
			notes(json, size), anchors(json, size), harbour(json), dial(json), zones(json));
	}

	private static List<NoteMarker> notes(JsonObject json, int[] size) {
		List<NoteMarker> notes = new ArrayList<>();
		for (JsonElement each : array(json, "notes")) {
			JsonObject o = each.getAsJsonObject();
			int[] p = triple(o.get("pos"), "note pos");
			inside(p, size, "note");
			List<String> pages = new ArrayList<>();
			for (JsonElement page : array(o, "pages")) {
				pages.add(page.getAsString());
			}
			notes.add(new NoteMarker(p[0], p[1], p[2], text(o, "facing", "north"), text(o, "title", "Log"), List.copyOf(pages)));
		}
		return List.copyOf(notes);
	}

	/** The Dry Harbour's anchors, or null when the spec has no {@code basin}. */
	private static @Nullable Harbour harbour(JsonObject json) {
		if (!json.has("anchors") || !json.get("anchors").isJsonObject() || !json.getAsJsonObject("anchors").has("basin")) {
			return null;
		}
		JsonObject o = json.getAsJsonObject("anchors");
		JsonArray basin = o.getAsJsonArray("basin");
		if (basin.size() != 4) {
			throw new IllegalArgumentException("basin needs four numbers");
		}
		List<Bollard> bollards = new ArrayList<>();
		for (JsonElement each : array(o, "bollards")) {
			JsonArray b = each.getAsJsonArray();
			String terrace = b.get(3).getAsString();
			if (!terrace.equals("floor") && !terrace.equals("shelf") && !terrace.equals("quay")) {
				throw new IllegalArgumentException("bollard terrace " + terrace + " is not floor, shelf or quay");
			}
			bollards.add(new Bollard(b.get(0).getAsInt(), b.get(1).getAsInt(), b.get(2).getAsInt(), terrace));
		}
		int[] sump = triple(o.get("sump"), "sump");
		return new Harbour(Math.min(basin.get(0).getAsInt(), basin.get(2).getAsInt()), Math.min(basin.get(1).getAsInt(), basin.get(3).getAsInt()),
			Math.max(basin.get(0).getAsInt(), basin.get(2).getAsInt()), Math.max(basin.get(1).getAsInt(), basin.get(3).getAsInt()),
			o.get("floor_y").getAsInt(), o.get("shelf_y").getAsInt(), o.get("quay_y").getAsInt(), List.copyOf(bollards), sump[0], sump[1], sump[2]);
	}

	/** The Sundial Court's anchors, or null when the spec has no {@code hours}. */
	private static @Nullable Dial dial(JsonObject json) {
		if (!json.has("anchors") || !json.get("anchors").isJsonObject() || !json.getAsJsonObject("anchors").has("hours")) {
			return null;
		}
		JsonObject o = json.getAsJsonObject("anchors");
		int[] centre = triple(o.get("centre"), "centre");
		int[] tip = triple(o.get("gnomon_tip"), "gnomon_tip");
		List<Integer> rings = new ArrayList<>();
		for (JsonElement each : array(o, "rings")) {
			rings.add(each.getAsInt());
		}
		List<int[]> hours = new ArrayList<>();
		for (JsonElement each : array(o, "hours")) {
			hours.add(triple(each, "hour"));
		}
		return new Dial(centre[0], centre[1], centre[2], o.get("floor_y").getAsInt(), List.copyOf(rings), List.copyOf(hours), tip[0], tip[1], tip[2]);
	}

	/** The {@code anchors} object, or the Levelling Ground's grid with the plinth in the middle when the key is missing. */
	private static Anchors anchors(JsonObject json, int[] size) {
		int[] origin = {1, 0, 1};
		int[] plinth = {size[0] / 2, 1, size[2] / 2};
		int plot = 7;
		int gutter = 1;
		if (json.has("anchors") && json.get("anchors").isJsonObject()) {
			JsonObject o = json.getAsJsonObject("anchors");
			origin = o.has("grid_origin") ? triple(o.get("grid_origin"), "grid_origin") : origin;
			plinth = o.has("plinth") ? triple(o.get("plinth"), "plinth") : plinth;
			plot = o.has("plot") ? o.get("plot").getAsInt() : plot;
			gutter = o.has("gutter") ? o.get("gutter").getAsInt() : gutter;
		}
		return new Anchors(origin[0], origin[1], origin[2], plot, gutter, plinth[0], plinth[1], plinth[2]);
	}

	private static Map<String, Zone> zones(JsonObject json) {
		Map<String, Zone> zones = new LinkedHashMap<>();
		if (json.has("zones") && json.get("zones").isJsonObject()) {
			for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("zones").entrySet()) {
				JsonArray box = entry.getValue().getAsJsonObject().getAsJsonArray("box");
				if (box == null || box.size() != 6) {
					throw new IllegalArgumentException("zone " + entry.getKey() + ": box needs six numbers");
				}
				int[] b = new int[6];
				for (int i = 0; i < 6; i++) {
					b[i] = box.get(i).getAsInt();
				}
				zones.put(entry.getKey(), new Zone(entry.getKey(), Math.min(b[0], b[3]), Math.min(b[1], b[4]), Math.min(b[2], b[5]),
					Math.max(b[0], b[3]), Math.max(b[1], b[4]), Math.max(b[2], b[5])));
			}
		}
		return Map.copyOf(zones);
	}

	static BlockState block(String text) {
		return parsed(text).blockState();
	}

	private static BlockStateParser.BlockResult parsed(String text) {
		String id = text.trim();
		String base = id.split("\\[", 2)[0];
		if (!base.contains(":")) {
			id = "minecraft:" + id;
		}
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, id, false);
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalArgumentException("unknown block " + text);
		}
	}

	private static void apply(int[] grid, int[] size, Map<String, Integer> roles, JsonObject op, int index) {
		String kind = text(op, "op", "");
		if (!kind.equals("set") && !kind.equals("fill") && !kind.equals("hollow")) {
			throw new IllegalArgumentException("op " + index + ": unknown op " + kind);
		}
		Integer value = roles.get(text(op, "block", ""));
		if (value == null) {
			throw new IllegalArgumentException("op " + index + ": block role is not in the palette");
		}
		int[] lo;
		int[] hi;
		if (kind.equals("set")) {
			lo = triple(op.get("pos"), "op " + index + " pos");
			hi = lo;
		} else {
			JsonArray box = op.getAsJsonArray("box");
			if (box == null || box.size() != 6) {
				throw new IllegalArgumentException("op " + index + ": box needs six numbers");
			}
			int[] b = new int[6];
			for (int i = 0; i < 6; i++) {
				b[i] = box.get(i).getAsInt();
			}
			lo = new int[] {Math.min(b[0], b[3]), Math.min(b[1], b[4]), Math.min(b[2], b[5])};
			hi = new int[] {Math.max(b[0], b[3]), Math.max(b[1], b[4]), Math.max(b[2], b[5])};
		}
		for (int a = 0; a < 3; a++) {
			if (lo[a] < 0 || hi[a] >= size[a]) {
				throw new IllegalArgumentException("op " + index + ": box is outside the structure");
			}
		}
		fill(grid, size, lo, hi, value);
		if (kind.equals("hollow")) {
			int wall = op.has("wall") ? op.get("wall").getAsInt() : 1;
			if (wall < 1) {
				throw new IllegalArgumentException("op " + index + ": wall must be at least 1");
			}
			int[] innerLo = {lo[0] + wall, lo[1] + wall, lo[2] + wall};
			int[] innerHi = {hi[0] - wall, hi[1] - wall, hi[2] - wall};
			if (innerLo[0] <= innerHi[0] && innerLo[1] <= innerHi[1] && innerLo[2] <= innerHi[2]) {
				fill(grid, size, innerLo, innerHi, 0);
			}
		}
	}

	private static void fill(int[] grid, int[] size, int[] lo, int[] hi, int value) {
		for (int x = lo[0]; x <= hi[0]; x++) {
			for (int y = lo[1]; y <= hi[1]; y++) {
				for (int z = lo[2]; z <= hi[2]; z++) {
					grid[(x * size[1] + y) * size[2] + z] = value;
				}
			}
		}
	}

	private static JsonArray array(JsonObject json, String key) {
		return json.has(key) && json.get(key).isJsonArray() ? json.getAsJsonArray(key) : new JsonArray();
	}

	private static String text(JsonObject o, String key, String fallback) {
		return o.has(key) ? o.get(key).getAsString() : fallback;
	}

	private static int[] triple(@Nullable JsonElement element, String label) {
		if (element == null || !element.isJsonArray() || element.getAsJsonArray().size() != 3) {
			throw new IllegalArgumentException(label + " needs three numbers");
		}
		JsonArray a = element.getAsJsonArray();
		return new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
	}

	private static void inside(int[] p, int[] size, String label) {
		for (int a = 0; a < 3; a++) {
			if (p[a] < 0 || p[a] >= size[a]) {
				throw new IllegalArgumentException(label + " marker is outside the structure");
			}
		}
	}

	public String id() {
		return id;
	}

	public int sizeX() {
		return sizeX;
	}

	public int sizeY() {
		return sizeY;
	}

	public int sizeZ() {
		return sizeZ;
	}

	/** The block at a cell. Air for anything no op touched. */
	public BlockState state(int x, int y, int z) {
		return states.get(grid[(x * sizeY + y) * sizeZ + z]);
	}

	/** The y of the lowest block in a column, or -1 when there is nothing in it. */
	public int lowest(int x, int z) {
		return lowest[x * sizeZ + z];
	}

	/** Whether the block at a cell takes its joins from what is next to it once it stands: a fence, pane, wall or stair named bare. */
	public boolean joins(int x, int y, int z) {
		return joins[grid[(x * sizeY + y) * sizeZ + z]];
	}

	/** Every cell that is not air, bottom layer first. */
	public List<Cell> cells() {
		List<Cell> cells = new ArrayList<>();
		for (int y = 0; y < sizeY; y++) {
			for (int x = 0; x < sizeX; x++) {
				for (int z = 0; z < sizeZ; z++) {
					BlockState state = state(x, y, z);
					if (!state.isAir()) {
						cells.add(new Cell(x, y, z, state));
					}
				}
			}
		}
		return cells;
	}

	public List<LootMarker> loot() {
		return loot;
	}

	public List<StandMarker> stands() {
		return stands;
	}

	public List<SpawnMarker> spawns() {
		return spawns;
	}

	public List<NoteMarker> notes() {
		return notes;
	}

	public Anchors anchors() {
		return anchors;
	}

	/** The Dry Harbour's tide anchors, or null for any other spec. */
	public @Nullable Harbour harbour() {
		return harbour;
	}

	/** The Sundial Court's dial anchors, or null for any other spec. */
	public @Nullable Dial dial() {
		return dial;
	}

	/** The named zone in spec cells, or null. */
	public @Nullable Zone zone(String name) {
		return zones.get(name);
	}
}
