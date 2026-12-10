package com.civilcraft.world.tunnel;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Takes a copy of a real place and builds distorted versions of it in the copy dimensions. Reading and writing are spread
 * over ticks; the degrading itself is pure code and runs on another thread.
 */
public final class Copies {
	static final String PROP_TAG = "civilcraft_copy_prop";
	/** Plots sit on a wide grid so two copies never touch, and so one never loads chunks of another. */
	private static final int PLOT_SPACING = 1024;
	/** Far out from the point of entry, where nobody walking the copy is likely to come across one. */
	private static final int PLOT_OFFSET = 40_000;
	private static final int PLOTS_PER_ROW = 8;
	/** Nothing in these copies reacts to its neighbours: no fluid ticks, no falling blocks, no popped plants. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
	private static final int ABOVE_SURFACE = 28;
	private static final int BELOW_SURFACE = 12;
	private static final int EDGE_INSET = 3;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private static final Map<ResourceKey<Level>, BitSet> USED = new HashMap<>();
	private static final List<Handle> ACTIVE = new ArrayList<>();

	private Copies() {
	}

	public static ResourceKey<Level> dimension(int depth) {
		return ResourceKey.create(Registries.DIMENSION, Ids.of("copy_" + depth));
	}

	public static List<Handle> active() {
		return List.copyOf(ACTIVE);
	}

	static void reset() {
		USED.clear();
		ACTIVE.clear();
	}

	/** Reads the world around a point into a scan, a few chunks and blocks at a time. */
	public static CompletableFuture<Scan> capture(ServerLevel level, BlockPos centre, int radius) {
		CompletableFuture<Scan> done = new CompletableFuture<>();
		new Capture(level, centre, radius, done).start();
		return done;
	}

	/** The copy a run's step {@code depth} (1 to 4) is built in. */
	public static int copyOf(int depth) {
		return Depth.runStop(depth);
	}

	/** True while a run's copy stands in this world, so the world stays open. */
	public static boolean usedIn(ServerLevel level) {
		for (Handle handle : ACTIVE) {
			if (handle.level == level) {
				return true;
			}
		}
		return false;
	}

	/** True inside the box of a standing copy, where nothing can be changed. */
	public static boolean inPlot(ServerLevel level, BlockPos pos) {
		for (Handle handle : ACTIVE) {
			if (handle.level == level && handle.covers(pos)) {
				return true;
			}
		}
		return false;
	}

	/** Reserves a free plot in the copy world for run step {@code depth} and starts writing the degraded scan into it. */
	public static Handle build(int depth, Scan scan, long seed) {
		return start(depth, scan.minY, () -> scan.degradeTo(depth, seed));
	}

	/** The copy that comes after {@code from}: made from the scan of that copy, degraded once more. */
	public static Handle buildNext(Handle from, long seed) {
		if (from.copy == null || from.depth >= Depth.runStops()) {
			throw new IllegalStateException("There is nothing deeper to copy from depth " + from.depth);
		}
		int depth = from.depth + 1;
		Scan scan = from.copy;
		return start(depth, scan.minY, () -> scan.degrade(depth, seed));
	}

	private static Handle start(int depth, int minY, Supplier<Scan> degraded) {
		ServerLevel level = CopyWorlds.open(copyOf(depth));
		BitSet used = USED.computeIfAbsent(level.dimension(), key -> new BitSet());
		int plot = used.nextClearBit(0);
		if (plot >= PLOTS_PER_ROW * PLOTS_PER_ROW) {
			throw new IllegalStateException("Every plot at depth " + depth + " is taken");
		}
		used.set(plot);
		Handle handle = new Handle(depth, level, plot, new BlockPos(PLOT_OFFSET + plot % PLOTS_PER_ROW * PLOT_SPACING, minY, PLOT_OFFSET + plot / PLOTS_PER_ROW * PLOT_SPACING));
		ACTIVE.add(handle);
		long started = System.nanoTime();
		CompletableFuture.supplyAsync(degraded).whenComplete((copy, error) -> Tasks.server().execute(() -> {
			if (error != null) {
				handle.ready.completeExceptionally(error);
			} else if (!handle.released) {
				handle.begin(copy, (System.nanoTime() - started) / 1_000_000);
			}
		}));
		return handle;
	}

	/** Clears the plot over the next ticks and gives it back. Safe to call while it is still being built. */
	public static void release(Handle handle) {
		handle.release();
	}

	public static final class Handle {
		private final int depth;
		private final ServerLevel level;
		private final int plot;
		private final BlockPos origin;
		private final List<UUID> props = new ArrayList<>();
		private final List<ChunkPos> chunks = new ArrayList<>();
		final CompletableFuture<Handle> ready = new CompletableFuture<>();
		private BlockPos spot;
		private BlockPos edge;
		private Scan copy;
		private Tasks.Handle task;
		private int column;
		private int layer;
		private long degradeMillis;
		private long blocks;
		private long ticks;
		boolean released;

		private Handle(int depth, ServerLevel level, int plot, BlockPos origin) {
			this.depth = depth;
			this.level = level;
			this.plot = plot;
			this.origin = origin;
			this.spot = origin;
		}

		public int depth() {
			return depth;
		}

		boolean covers(BlockPos pos) {
			int size = copy == null ? 128 : Math.max(copy.sx, copy.sz);
			int height = copy == null ? 128 : copy.sy;
			return pos.getX() >= origin.getX() - 8 && pos.getX() < origin.getX() + size + 8 && pos.getZ() >= origin.getZ() - 8
				&& pos.getZ() < origin.getZ() + size + 8 && pos.getY() >= origin.getY() - 8 && pos.getY() < origin.getY() + height + 8;
		}

		public ServerLevel level() {
			return level;
		}

		/** The corner of the plot: the block that matches the lowest corner of the scanned box. */
		public BlockPos origin() {
			return origin;
		}

		/** Where to stand to be at the centre of the original place. Final once {@link #ready()} has completed. */
		public BlockPos spot() {
			return spot;
		}

		/** Where a team arrives: on the ground at the edge of the copy, a few blocks in from the north side. Final once ready. */
		public BlockPos edge() {
			return edge == null ? spot : edge;
		}

		/** The scan this copy was written from, for building the next copy. Null until the degraded scan is ready. */
		public @Nullable Scan scan() {
			return copy;
		}

		/** Where the first station prop made of {@code blockId} stands, or the spot if the place had none. Final once ready. */
		public BlockPos propSpot(String blockId) {
			if (copy != null) {
				for (Scan.Prop prop : copy.props) {
					if (blockId.equals(prop.block())) {
						return origin.offset(prop.x(), propHeight(prop), prop.z());
					}
				}
			}
			return spot;
		}

		public CompletableFuture<Handle> ready() {
			return ready;
		}

		public boolean isReady() {
			return ready.isDone() && !ready.isCompletedExceptionally();
		}

		public long blocksWritten() {
			return blocks;
		}

		public String stats() {
			return blocks + " blocks in " + ticks + " ticks, degraded in " + degradeMillis + " ms";
		}

		private void begin(Scan degraded, long millis) {
			copy = degraded;
			degradeMillis = millis;
			spot = origin.offset(findSpot());
			edge = origin.offset(findEdge());
			for (int cx = origin.getX() >> 4; cx <= (origin.getX() + copy.sx - 1) >> 4; cx++) {
				for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + copy.sz - 1) >> 4; cz++) {
					chunks.add(new ChunkPos(cx, cz));
					level.setChunkForced(cx, cz, true);
				}
			}
			chunks.sort(Comparator.comparingInt(pos -> pos.x() * 100_000 + pos.z()));
			task = Tasks.every(1, this::write);
		}

		/** Local position nearest the original standing spot with ground under it and two blocks of room. */
		private Vec3i findSpot() {
			int x = copy.centreX;
			int z = copy.centreZ;
			Vec3i found = standingAt(x, z);
			if (found != null) {
				return found;
			}
			int y = Math.max(1, Math.min(copy.sy - 3, copy.centreY));
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (copy.inside(x + dx, y - 1, z + dz)) {
						copy.set(x + dx, y - 1, z + dz, Palette.PLANKS);
						copy.set(x + dx, y, z + dz, Palette.AIR);
						copy.set(x + dx, y + 1, z + dz, Palette.AIR);
					}
				}
			}
			return new Vec3i(x, y, z);
		}

		/** The first ground found walking in from the north side along the centre line; the centre spot when there is none. */
		private Vec3i findEdge() {
			for (int z = EDGE_INSET; z < copy.sz / 2; z++) {
				Vec3i found = standingAt(copy.centreX, z);
				if (found != null) {
					return found;
				}
			}
			return new Vec3i(copy.centreX, spot.getY() - origin.getY(), copy.centreZ);
		}

		/** The standable block in this column nearest the height of the original ground, or null. */
		private @Nullable Vec3i standingAt(int x, int z) {
			for (int d = 0; d <= copy.sy; d++) {
				for (int sign = 1; sign >= -1; sign -= 2) {
					int y = copy.centreY + d * sign;
					if (y >= 1 && y < copy.sy - 1 && standable(x, y, z)) {
						return new Vec3i(x, y, z);
					}
					if (d == 0) {
						break;
					}
				}
			}
			return null;
		}

		private boolean standable(int x, int y, int z) {
			String below = copy.get(x, y - 1, z);
			return !copy.isAir(x, y - 1, z) && !below.equals(Palette.WATER) && !below.equals(Palette.LAVA) && copy.isAir(x, y, z) && copy.isAir(x, y + 1, z);
		}

		private void write() {
			if (released) {
				return;
			}
			ticks++;
			try {
				BlockState[] states = new BlockState[copy.palette.size()];
				int budget = Config.get().tunnelWritePerTick;
				int columns = copy.sx * copy.sz;
				while (budget > 0 && column < columns) {
					int x = column % copy.sx;
					int z = column / copy.sx;
					while (layer < copy.sy && budget > 0) {
						int cell = copy.cells[copy.at(x, layer, z)];
						BlockPos at = origin.offset(x, layer, z);
						if (cell != 0) {
							if (states[cell] == null) {
								states[cell] = stateOf(copy.palette.get(cell));
							}
							level.setBlock(at, states[cell], QUIET);
							blocks++;
							budget--;
						} else if (!level.getBlockState(at).isAir()) {
							// The copy stands in a world of its own ground: whatever grew there gives way to it.
							level.setBlock(at, AIR, QUIET);
							budget--;
						}
						layer++;
					}
					if (layer >= copy.sy) {
						layer = 0;
						column++;
					}
				}
				if (column >= columns) {
					task.cancel();
					placeProps();
					ready.complete(this);
				}
			} catch (RuntimeException error) {
				task.cancel();
				ready.completeExceptionally(error);
			}
		}

		private void placeProps() {
			for (Scan.Prop prop : copy.props) {
				BlockPos at = origin.offset(prop.x(), propHeight(prop), prop.z());
				if (prop.block() != null) {
					BlockState state = stateOf(prop.block());
					level.setBlock(at, state, QUIET);
					blocks++;
					continue;
				}
				Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
				if (villager == null) {
					continue;
				}
				if (prop.profession() != null) {
					ResourceKey<VillagerProfession> key = ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.parse(prop.profession()));
					BuiltInRegistries.VILLAGER_PROFESSION.get(key).ifPresent(holder -> villager.setVillagerData(villager.getVillagerData().withProfession(holder)));
				}
				villager.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, prop.yaw(), 0);
				villager.setYHeadRot(prop.yaw());
				villager.setNoAi(true);
				villager.setPermanentlyInvulnerable(true);
				villager.setSilent(true);
				villager.setPersistenceRequired();
				villager.setCustomName(Component.literal(prop.label()));
				villager.setCustomNameVisible(true);
				villager.addTag(PROP_TAG);
				if (level.addFreshEntity(villager)) {
					props.add(villager.getUUID());
				}
			}
		}

		/** The prop keeps its height unless the degraded ground moved: then it slides to the nearest spot that holds it. */
		private int propHeight(Scan.Prop prop) {
			boolean solidBlock = prop.block() != null;
			for (int d = 0; d < 16; d++) {
				for (int sign = 1; sign >= -1; sign -= 2) {
					int y = prop.y() + d * sign;
					if (y >= 1 && y < copy.sy - 1 && copy.isAir(prop.x(), y, prop.z()) && !copy.isAir(prop.x(), y - 1, prop.z()) && (solidBlock || copy.isAir(prop.x(), y + 1, prop.z()))) {
						return y;
					}
					if (d == 0) {
						break;
					}
				}
			}
			return prop.y();
		}

		private void release() {
			if (released) {
				return;
			}
			released = true;
			if (task != null) {
				task.cancel();
			}
			ready.cancel(false);
			for (UUID id : props) {
				Entity entity = level.getEntity(id);
				if (entity != null) {
					entity.discard();
				}
			}
			props.clear();
			if (copy == null) {
				finishRelease();
				return;
			}
			column = 0;
			layer = 0;
			task = Tasks.every(1, this::clear);
		}

		private void clear() {
			BlockState air = Blocks.AIR.defaultBlockState();
			int budget = Config.get().tunnelWritePerTick;
			int columns = copy.sx * copy.sz;
			while (budget > 0 && column < columns) {
				int x = column % copy.sx;
				int z = column / copy.sx;
				while (layer < copy.sy && budget > 0) {
					if (copy.cells[copy.at(x, layer, z)] != 0) {
						level.setBlock(origin.offset(x, layer, z), air, QUIET);
						budget--;
					}
					layer++;
				}
				if (layer >= copy.sy) {
					layer = 0;
					column++;
				}
			}
			if (column >= columns) {
				task.cancel();
				// A prop block sits where the scan may have air.
				for (Scan.Prop prop : copy.props) {
					if (prop.block() != null) {
						level.setBlock(origin.offset(prop.x(), propHeight(prop), prop.z()), air, QUIET);
					}
				}
				finishRelease();
			}
		}

		private void finishRelease() {
			for (ChunkPos pos : chunks) {
				level.setChunkForced(pos.x(), pos.z(), false);
			}
			BitSet used = USED.get(level.dimension());
			if (used != null) {
				used.clear(plot);
			}
			ACTIVE.remove(this);
		}
	}

	private static BlockState stateOf(String id) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)).defaultBlockState();
	}

	private static final class Capture {
		private final ServerLevel level;
		private final BlockPos centre;
		private final int radius;
		private final int side;
		private final CompletableFuture<Scan> done;
		private final List<ChunkPos> pending = new ArrayList<>();
		private final Map<Long, LevelChunk> chunks = new HashMap<>();
		private final IdentityHashMap<BlockState, Integer> known = new IdentityHashMap<>();
		private Scan scan;
		private Tasks.Handle task;
		private int low = Integer.MAX_VALUE;
		private int high = Integer.MIN_VALUE;
		private int centreGround;
		private int column;

		Capture(ServerLevel level, BlockPos centre, int radius, CompletableFuture<Scan> done) {
			this.level = level;
			this.centre = centre;
			this.radius = radius;
			this.side = radius * 2 + 1;
			this.done = done;
		}

		void start() {
			for (int cx = (centre.getX() - radius) >> 4; cx <= (centre.getX() + radius) >> 4; cx++) {
				for (int cz = (centre.getZ() - radius) >> 4; cz <= (centre.getZ() + radius) >> 4; cz++) {
					pending.add(new ChunkPos(cx, cz));
				}
			}
			pending.sort(Comparator.comparingDouble(pos -> Math.pow(pos.getMiddleBlockX() - centre.getX(), 2) + Math.pow(pos.getMiddleBlockZ() - centre.getZ(), 2)));
			task = Tasks.every(1, this::step);
		}

		private void step() {
			try {
				if (!pending.isEmpty()) {
					load();
				} else if (scan == null) {
					prepare();
				} else {
					read();
				}
			} catch (RuntimeException error) {
				task.cancel();
				done.completeExceptionally(error);
			}
		}

		private void load() {
			for (int n = Config.get().tunnelChunksPerTick; n > 0 && !pending.isEmpty(); n--) {
				ChunkPos pos = pending.remove(0);
				LevelChunk chunk = level.getChunk(pos.x(), pos.z());
				chunks.put(ChunkPos.pack(pos.x(), pos.z()), chunk);
				for (int lx = 0; lx < 16; lx++) {
					for (int lz = 0; lz < 16; lz++) {
						int x = pos.getMinBlockX() + lx;
						int z = pos.getMinBlockZ() + lz;
						if (Math.abs(x - centre.getX()) <= radius && Math.abs(z - centre.getZ()) <= radius) {
							int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, lx, lz);
							low = Math.min(low, surface);
							high = Math.max(high, surface);
							if (x == centre.getX() && z == centre.getZ()) {
								centreGround = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lx, lz);
							}
						}
					}
				}
			}
		}

		private void prepare() {
			int bottom = Math.max(level.getMinY(), low - BELOW_SURFACE);
			int top = Math.min(level.getMaxY(), high + ABOVE_SURFACE);
			List<Scan.Prop> props = new ArrayList<>();
			for (Station station : Stations.all()) {
				BlockPos at = station.pos;
				if (station.dimension.equals(level.dimension()) && Math.abs(at.getX() - centre.getX()) <= radius
					&& Math.abs(at.getZ() - centre.getZ()) <= radius && at.getY() >= bottom && at.getY() <= top) {
					props.add(propOf(station, at.getX() - (centre.getX() - radius), at.getY() - bottom, at.getZ() - (centre.getZ() - radius)));
				}
			}
			scan = new Scan(side, top - bottom + 1, side, bottom, radius, Math.max(0, Math.min(top - bottom, centreGround - bottom)), radius, props);
		}

		private Scan.Prop propOf(Station station, int x, int y, int z) {
			StationType type = station.type();
			String name = type == null ? station.type : type.name();
			String label = name.replaceAll("&#[0-9a-fA-F]{6}|&[0-9a-fk-orA-FK-OR]", "");
			String block = type != null && type.block() != null ? BuiltInRegistries.BLOCK.getKey(type.block()).toString() : null;
			String profession = type != null && type.profession() != null ? type.profession().identifier().toString() : null;
			Direction facing = station.facing;
			return new Scan.Prop(x, y, z, label, block, profession, facing.toYRot());
		}

		private void read() {
			int budget = Config.get().tunnelReadPerTick;
			int columns = side * side;
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			while (budget > 0 && column < columns) {
				int x = centre.getX() - radius + column % side;
				int z = centre.getZ() - radius + column / side;
				LevelChunk chunk = chunks.get(ChunkPos.pack(x >> 4, z >> 4));
				for (int y = 0; y < scan.sy; y++) {
					BlockState state = chunk.getBlockState(pos.set(x, scan.minY + y, z));
					if (!state.isAir()) {
						Integer index = known.get(state);
						if (index == null) {
							String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
							index = scan.paletteIndex(state.hasBlockEntity() ? Palette.plain(id) : id);
							known.put(state, index);
						}
						scan.cells[scan.at(column % side, y, column / side)] = index;
					}
				}
				budget -= scan.sy;
				column++;
			}
			if (column >= columns) {
				task.cancel();
				CivilCraft.LOGGER.info("Took a copy of {} blocks around {}", scan.solid(), centre.toShortString());
				done.complete(scan);
			}
		}
	}
}
