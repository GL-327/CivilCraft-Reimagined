package com.civilcraft.world.capitol;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.world.capitol.CapitolBuilder.SeasonDecor;
import com.civilcraft.world.season.Seasons;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import com.civilcraft.world.structure.Joins;
import com.civilcraft.world.structure.StructureSpec;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Puts the designed Capitol into the world, a few thousand writes a tick. First the ground inside the boundary is levelled
 * to one height (what stands higher is cut and what lies lower is filled, with a skirt that blends it into the land outside).
 * Then each spec is laid over it. Roads follow the ground they cross instead. Last come the stations on their anchors and the
 * seasonal pieces. Nothing here runs unless an admin asks for it.
 */
final class CapitolBuild {
	private static final String RESOURCE = "/data/civilcraft/structure_specs/";
	/** Writes in one tick. */
	private static final int BUDGET = 3500;
	/** The most blocks of fill under one column. */
	private static final int FILL_LIMIT = 64;
	/** Blocks above a road that are cleared of trees and the like. */
	private static final int ROAD_CLEARANCE = 7;

	private static CapitolSite.@Nullable Layout loaded;
	private static @Nullable CapitolBuild running;

	/** One piece of the job. It spends from the budget and answers true when it has nothing left to do. */
	private interface Step {
		boolean run(Budget budget);
	}

	private static final class Budget {
		int left;
	}

	private final ServerLevel level;
	private final CapitolSite.Layout layout;
	private final int spawnX;
	private final int spawnZ;
	private final int datum;
	private final Deque<Step> steps = new ArrayDeque<>();
	/** Every fence, wall, pane and stair laid, for their joins at the end. */
	private final List<BlockPos> joins = new ArrayList<>();
	private final Runnable whenDone;
	private final Tasks.Handle handle;

	private CapitolBuild(ServerLevel level, CapitolSite.Layout layout, BlockPos spawn, int datum, Runnable whenDone) {
		this.level = level;
		this.layout = layout;
		this.spawnX = spawn.getX();
		this.spawnZ = spawn.getZ();
		this.datum = datum;
		this.whenDone = whenDone;
		steps.add(new Terrain());
		for (CapitolSite.Piece piece : layout.pieces()) {
			StructureSpec spec = StructureSpec.load(piece.id());
			if (spec == null) {
				throw new IllegalStateException("The spec " + piece.id() + " is missing or cannot be read");
			}
			for (CapitolSite.Placement placement : piece.places()) {
				steps.add(new Lay(piece, spec, placement));
			}
		}
		steps.add(budget -> {
			finish();
			return true;
		});
		this.handle = Tasks.every(1, this::tick);
	}

	// ------------------------------------------------------------------ layout

	/** The layout the specs describe, read once. */
	static CapitolSite.Layout layout() {
		if (loaded == null) {
			loaded = CapitolSite.parse(CapitolBuild::read);
		}
		return loaded;
	}

	private static JsonObject read(String id) {
		try (InputStream in = CapitolBuild.class.getResourceAsStream(RESOURCE + id + ".json")) {
			if (in == null) {
				throw new IllegalStateException("The spec " + id + " is not in the mod");
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(reader).getAsJsonObject();
			}
		} catch (IOException e) {
			throw new IllegalStateException("The spec " + id + " cannot be read: " + e.getMessage());
		}
	}

	static boolean busy() {
		return running != null;
	}

	/** Starts the build around {@code spawn}. {@code whenDone} runs on the server thread when the last block is written. */
	static void start(ServerLevel level, BlockPos spawn, Runnable whenDone) {
		int datum = groundTop(level, spawn.getX(), spawn.getZ());
		running = new CapitolBuild(level, layout(), spawn, datum, whenDone);
	}

	/** The block position of a site-frame position, given where the spawn is and the height of the ground course. */
	static BlockPos world(int spawnX, int spawnZ, int datum, int x, int y, int z) {
		return new BlockPos(spawnX + x, datum + y, spawnZ + z);
	}

	private BlockPos at(CapitolSite.Pos pos) {
		return world(spawnX, spawnZ, datum, pos.x(), pos.y(), pos.z());
	}

	// ------------------------------------------------------------------ the ground

	/** The top of the ground in a column: below any tree and the plants, or the surface of water. */
	static int groundTop(ServerLevel level, int x, int z) {
		level.getChunk(x >> 4, z >> 4);
		int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int steps = 0; steps < 64 && y > level.getMinY(); steps++, y--) {
			BlockState state = level.getBlockState(pos.set(x, y, z));
			if (!state.getFluidState().isEmpty()) {
				return y;
			}
			if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || !state.isSolid()) {
				continue;
			}
			return y;
		}
		return y;
	}

	private static boolean holdsWeight(BlockState state) {
		return state.isSolid() && state.getFluidState().isEmpty() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES);
	}

	private int put(BlockPos pos, BlockState state) {
		return put(pos, state, Block.UPDATE_CLIENTS);
	}

	private int put(BlockPos pos, BlockState state, int flags) {
		if (level.getBlockState(pos) == state) {
			return 0;
		}
		level.setBlock(pos, state, flags);
		return 1;
	}

	/** Levels the ground inside the boundary and blends a skirt of land into the world outside it. */
	private final class Terrain implements Step {
		private final int minX = spawnX + layout.level()[0] - layout.skirt();
		private final int minZ = spawnZ + layout.level()[1] - layout.skirt();
		private final int maxX = spawnX + layout.level()[2] + layout.skirt();
		private final int maxZ = spawnZ + layout.level()[3] + layout.skirt();
		private int x = minX;
		private int z = minZ;

		@Override
		public boolean run(Budget budget) {
			while (x <= maxX) {
				while (z <= maxZ) {
					if (budget.left <= 0) {
						return false;
					}
					budget.left -= column(x, z);
					z++;
				}
				z = minZ;
				x++;
			}
			return true;
		}

		/** Writes made in this column, at least one so a flat plain still counts toward the budget. */
		private int column(int cx, int cz) {
			int outside = Math.max(Math.max(spawnX + layout.level()[0] - cx, cx - (spawnX + layout.level()[2])),
				Math.max(spawnZ + layout.level()[1] - cz, cz - (spawnZ + layout.level()[3])));
			if (layout.round() > 0) {
				outside = Math.max(outside, (int) Math.ceil(Math.hypot(cx - spawnX, cz - spawnZ)) - layout.round());
			}
			if (outside > layout.skirt()) {
				return 1;
			}
			int target = datum;
			if (outside > 0) {
				int natural = groundTop(level, cx, cz);
				double blend = (double) outside / (layout.skirt() + 1);
				target = datum + (int) Math.round((natural - datum) * blend);
			}
			level.getChunk(cx >> 4, cz >> 4);
			int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz);
			int writes = 0;
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int y = target + 1; y < top; y++) {
				if (!level.getBlockState(pos.set(cx, y, cz)).isAir()) {
					writes += put(pos, Blocks.AIR.defaultBlockState());
				}
			}
			writes += put(pos.set(cx, target, cz), Blocks.GRASS_BLOCK.defaultBlockState());
			for (int below = 1; below <= 2; below++) {
				writes += put(pos.set(cx, target - below, cz), Blocks.DIRT.defaultBlockState());
			}
			int fill = target - 3;
			for (int n = 0; n < FILL_LIMIT && fill > level.getMinY() && !holdsWeight(level.getBlockState(pos.set(cx, fill, cz))); n++, fill--) {
				writes += put(pos, Blocks.STONE.defaultBlockState());
			}
			return Math.max(1, writes);
		}
	}

	// ------------------------------------------------------------------ the pieces

	/** One copy of one spec: its blocks written level with the course, or onto the ground column by column for a road. */
	private final class Lay implements Step {
		private final CapitolSite.Piece piece;
		private final StructureSpec spec;
		private final CapitolSite.Placement placement;
		private final List<StructureSpec.Cell> cells;
		private final Rotation rotation;
		private final Map<Long, Integer> ground = new HashMap<>();
		private final Set<Long> cleared = new HashSet<>();
		private int next;

		Lay(CapitolSite.Piece piece, StructureSpec spec, CapitolSite.Placement placement) {
			this.piece = piece;
			this.spec = spec;
			this.placement = placement;
			this.cells = spec.cells();
			this.rotation = Rotation.values()[placement.turns() & 3];
		}

		@Override
		public boolean run(Budget budget) {
			while (next < cells.size()) {
				if (budget.left <= 0) {
					return false;
				}
				StructureSpec.Cell cell = cells.get(next++);
				int[] turned = CapitolSite.turn(spec.sizeX(), spec.sizeZ(), placement.turns(), cell.x(), cell.z());
				int wx = spawnX + placement.dx() + turned[0];
				int wz = spawnZ + placement.dz() + turned[1];
				int base = datum;
				if (piece.skin()) {
					long key = BlockPos.asLong(wx, 0, wz);
					base = ground.computeIfAbsent(key, k -> groundTop(level, wx, wz));
					if (cleared.add(key)) {
						budget.left -= clearAbove(wx, base, wz);
					}
				}
				BlockPos pos = new BlockPos(wx, base + cell.y(), wz);
				// As the spec has it: the joins are worked out at the end, when every piece stands.
				budget.left -= put(pos, cell.state().rotate(rotation), Joins.FLAGS);
				if (spec.joins(cell.x(), cell.y(), cell.z())) {
					joins.add(pos);
				}
				budget.left--;
			}
			return true;
		}

		private int clearAbove(int x, int base, int z) {
			int writes = 0;
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int y = base + 1; y <= base + ROAD_CLEARANCE; y++) {
				if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
					writes += put(pos, Blocks.AIR.defaultBlockState());
				}
			}
			return writes;
		}
	}

	// ------------------------------------------------------------------ the end

	private void finish() {
		Joins.settle(level, joins);
		CapitolBuild.stations(level, layout, spawnX, spawnZ, datum);
		applySeason(level, layout, spawnX, spawnZ, datum, CapitolBuilder.decorFor(Seasons.current()));
		BlockPos at = world(spawnX, spawnZ, datum, layout.spawn().x(), layout.spawn().y(), layout.spawn().z());
		Capitol.setCenter(level, at, 0);
		Capitol.markBuilt(Capitol.DESIGNED, spawnX, spawnZ, datum);
	}

	private void tick() {
		Budget budget = new Budget();
		budget.left = BUDGET;
		try {
			while (!steps.isEmpty() && budget.left > 0) {
				if (steps.peek().run(budget)) {
					steps.poll();
				}
			}
			if (steps.isEmpty()) {
				handle.cancel();
				running = null;
				whenDone.run();
			}
		} catch (RuntimeException e) {
			handle.cancel();
			running = null;
			CivilCraft.LOGGER.error("The Capitol build stopped: {}", e.toString());
			throw e;
		}
	}

	// ------------------------------------------------------------------ stations and seasons

	/**
	 * Puts every station that has an anchor onto it. A public station of that type already standing somewhere else near the
	 * Capitol (left there by an older layout) is moved onto its anchor and keeps what it holds. Returns how many it placed.
	 */
	static int stations(ServerLevel level, CapitolSite.Layout layout, int spawnX, int spawnZ, int datum) {
		int placed = 0;
		BlockPos centre = new BlockPos(spawnX, datum + 1, spawnZ);
		for (CapitolSite.Spot spot : layout.stations()) {
			StationType type = StationTypes.get(spot.station());
			if (type == null) {
				continue;
			}
			BlockPos pos = world(spawnX, spawnZ, datum, spot.x(), spot.y(), spot.z());
			Direction facing = Direction.byName(spot.facing());
			facing = facing == null ? Direction.NORTH : facing;
			Station standing = Stations.nearest(level, centre, type, Capitol.radius());
			if (standing != null) {
				if (standing.owner == null && !standing.pos.equals(pos) && Stations.move(standing, level, pos, facing)) {
					placed++;
				}
				continue;
			}
			if (Stations.at(level, pos) == null && Stations.place(type, level, pos, facing, null) != null) {
				placed++;
			}
		}
		return placed;
	}

	/** Lays the planters and carpets and the accents and lights of the season. It only ever replaces air or the pieces of a season. */
	static void applySeason(ServerLevel level, CapitolSite.Layout layout, int spawnX, int spawnZ, int datum, SeasonDecor decor) {
		Set<Block> mine = CapitolBuilder.decorBlocks();
		Set<Long> stationCells = new HashSet<>();
		for (CapitolSite.Spot spot : layout.stations()) {
			stationCells.add(world(spawnX, spawnZ, datum, spot.x(), spot.y(), spot.z()).asLong());
		}
		for (CapitolSite.Pos p : layout.planters()) {
			BlockPos soil = world(spawnX, spawnZ, datum, p.x(), p.y(), p.z());
			if (level.hasChunkAt(soil)) {
				swap(level, soil, Blocks.MOSS_BLOCK.defaultBlockState(), mine);
				swap(level, soil.above(), decor.foliage().defaultBlockState(), mine);
			}
		}
		for (CapitolSite.Pos p : layout.accents()) {
			BlockPos at = world(spawnX, spawnZ, datum, p.x(), p.y(), p.z());
			if (level.hasChunkAt(at)) {
				swap(level, at, decor.accent().defaultBlockState(), mine);
			}
		}
		for (CapitolSite.Pos p : layout.lights()) {
			BlockPos at = world(spawnX, spawnZ, datum, p.x(), p.y(), p.z());
			if (level.hasChunkAt(at)) {
				swap(level, at, decor.light().defaultBlockState(), mine);
			}
		}
		for (CapitolSite.Runner runner : layout.runners()) {
			for (int x = runner.x1(); x <= runner.x2(); x++) {
				for (int z = runner.z1(); z <= runner.z2(); z++) {
					BlockPos at = world(spawnX, spawnZ, datum, x, runner.y(), z);
					if (!level.hasChunkAt(at) || stationCells.contains(at.asLong())) {
						continue;
					}
					BlockPos below = at.below();
					if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
						swap(level, at, decor.carpet().defaultBlockState(), mine);
					}
				}
			}
		}
	}

	private static void swap(ServerLevel level, BlockPos pos, BlockState want, Set<Block> mine) {
		BlockState have = level.getBlockState(pos);
		if (have != want && (have.isAir() || mine.contains(have.getBlock()))) {
			level.setBlock(pos, want, Block.UPDATE_CLIENTS);
		}
	}

	/** Brings the seasonal pieces of a built, designed Capitol up to the current season. */
	static void refreshSeason(ServerLevel level, int spawnX, int spawnZ, int datum) {
		if (level.hasChunkAt(new BlockPos(spawnX, datum, spawnZ))) {
			applySeason(level, layout(), spawnX, spawnZ, datum, CapitolBuilder.decorFor(Seasons.current()));
		}
	}
}
