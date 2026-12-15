package com.civilcraft.minimap;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The survey chart behind the big map. The chip files the ground under a contractor's eyes as they go: which chunks each player
 * has seen, and for every chunk anyone has seen the colour of its ground, one sample for each four by four blocks. The colours are
 * kept once for everybody and the chunks seen once for each player, in {@code <world>/civilcraft/survey}.
 */
public final class Survey {
	/** Blocks a sample covers along each side. A chunk holds four by four of them. */
	static final int CELL = 4;
	private static final int PER_SIDE = 16 / CELL;
	/** Chunks out from the player's own that count as seen. */
	private static final int RADIUS = 4;
	/** Chunks out from the player's own that are sampled again on every pass, for what was built or dug since. */
	private static final int FRESH = 1;
	private static final int PERIOD = 20;
	private static final int SAVE_PERIOD = 20 * 60 * 5;
	private static final int VERSION = 1;

	/** Dimension, chunk, the sixteen packed map colours of its samples. Zero is a sample nobody has taken. */
	private static final Map<String, Long2ObjectMap<byte[]>> GROUND = new HashMap<>();
	private static final Map<UUID, Map<String, LongSet>> SEEN = new HashMap<>();
	private static final Set<String> DIRTY_GROUND = new HashSet<>();
	private static final Set<UUID> DIRTY_SEEN = new HashSet<>();
	private static Path directory;

	private Survey() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> load(server.getWorldPath(LevelResource.ROOT).resolve("civilcraft").resolve("survey")));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			Tasks.every(PERIOD, Survey::tick);
			Tasks.every(SAVE_PERIOD, Survey::save);
		});
		ServerPlayerEvents.LEAVE.register(player -> save());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> save());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			GROUND.clear();
			SEEN.clear();
			DIRTY_GROUND.clear();
			DIRTY_SEEN.clear();
		});
	}

	/** Dimensions with a roof have no ground to chart from above, so only open ones are filed. */
	static boolean charted(ServerLevel level) {
		return !level.dimensionType().hasCeiling();
	}

	static String key(ServerLevel level) {
		return level.dimension().identifier().toString();
	}

	private static void tick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			file(player);
		}
	}

	/** Marks the chunks round the player as seen and samples those that have no colours yet or lie close by. */
	static void file(ServerPlayer player) {
		ServerLevel level = player.level();
		if (!charted(level) || player.isSpectator()) {
			return;
		}
		String dimension = key(level);
		Long2ObjectMap<byte[]> ground = GROUND.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
		LongSet seen = SEEN.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).computeIfAbsent(dimension, d -> new LongOpenHashSet());
		int cx = player.getBlockX() >> 4;
		int cz = player.getBlockZ() >> 4;
		for (int dz = -RADIUS; dz <= RADIUS; dz++) {
			for (int dx = -RADIUS; dx <= RADIUS; dx++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
				if (chunk == null) {
					continue;
				}
				long at = ChunkPos.pack(cx + dx, cz + dz);
				if (seen.add(at)) {
					DIRTY_SEEN.add(player.getUUID());
				}
				byte[] had = ground.get(at);
				if (had == null || Math.abs(dx) <= FRESH && Math.abs(dz) <= FRESH) {
					byte[] now = sample(level, chunk);
					if (had == null || !java.util.Arrays.equals(had, now)) {
						ground.put(at, now);
						DIRTY_GROUND.add(dimension);
					}
				}
			}
		}
	}

	/**
	 * The ground of a chunk the way a map would colour it, from the middle block of each sample. Land is lit where it rises
	 * towards the north and shaded where it falls, and water is darker the deeper it is.
	 */
	static byte[] sample(ServerLevel level, LevelChunk chunk) {
		byte[] out = new byte[PER_SIDE * PER_SIDE];
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();
		for (int row = 0; row < PER_SIDE; row++) {
			for (int column = 0; column < PER_SIDE; column++) {
				int x = baseX + column * CELL + CELL / 2;
				int z = baseZ + row * CELL + CELL / 2;
				int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
				if (y < level.getMinY()) {
					continue;
				}
				MapColor map = chunk.getBlockState(pos.set(x, y, z)).getMapColor(level, pos);
				if (map == MapColor.NONE) {
					continue;
				}
				MapColor.Brightness light;
				if (map == MapColor.WATER) {
					int depth = 0;
					while (depth < 12 && !chunk.getBlockState(pos.set(x, y - depth - 1, z)).getFluidState().isEmpty()) {
						depth++;
					}
					light = depth < 3 ? MapColor.Brightness.HIGH : depth < 7 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW;
				} else {
					int north = level.hasChunkAt(x, z - CELL) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z - CELL) - 1 : y;
					light = y > north ? MapColor.Brightness.HIGH : y < north ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
				}
				out[row * PER_SIDE + column] = map.getPackedId(light);
			}
		}
		return out;
	}

	/** The colour this player's chart gives a block, or -1 where they have not been. */
	static int colour(UUID player, String dimension, int x, int z) {
		Map<String, LongSet> worlds = SEEN.get(player);
		LongSet seen = worlds == null ? null : worlds.get(dimension);
		long at = ChunkPos.pack(x >> 4, z >> 4);
		if (seen == null || !seen.contains(at)) {
			return -1;
		}
		Long2ObjectMap<byte[]> ground = GROUND.get(dimension);
		byte[] samples = ground == null ? null : ground.get(at);
		if (samples == null) {
			return -1;
		}
		int packed = samples[((z & 15) / CELL) * PER_SIDE + (x & 15) / CELL] & 0xFF;
		return packed == 0 ? -1 : MapColor.getColorFromPackedId(packed) & 0xFFFFFF;
	}

	/** How many chunks this player has seen in a world. */
	static int seen(UUID player, String dimension) {
		Map<String, LongSet> worlds = SEEN.get(player);
		LongSet seen = worlds == null ? null : worlds.get(dimension);
		return seen == null ? 0 : seen.size();
	}

	// ================================= On disk =================================

	private static void load(Path root) {
		directory = root;
		GROUND.clear();
		SEEN.clear();
		try {
			Files.createDirectories(root.resolve("players"));
			try (var files = Files.list(root)) {
				for (Path file : files.filter(f -> f.toString().endsWith(".bin")).toList()) {
					readGround(file);
				}
			}
			try (var files = Files.list(root.resolve("players"))) {
				for (Path file : files.filter(f -> f.toString().endsWith(".bin")).toList()) {
					readSeen(file);
				}
			}
		} catch (IOException e) {
			CivilCraft.LOGGER.error("Could not read the survey chart", e);
		}
	}

	private static void readGround(Path file) throws IOException {
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(file)))) {
			if (in.readInt() != VERSION) {
				return;
			}
			String dimension = in.readUTF();
			Long2ObjectMap<byte[]> ground = GROUND.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
			for (int i = in.readInt(); i > 0; i--) {
				long at = in.readLong();
				byte[] samples = new byte[PER_SIDE * PER_SIDE];
				in.readFully(samples);
				ground.put(at, samples);
			}
		}
	}

	private static void readSeen(Path file) throws IOException {
		String name = file.getFileName().toString();
		UUID player = UUID.fromString(name.substring(0, name.length() - ".bin".length()));
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(file)))) {
			if (in.readInt() != VERSION) {
				return;
			}
			Map<String, LongSet> worlds = SEEN.computeIfAbsent(player, id -> new HashMap<>());
			for (int w = in.readInt(); w > 0; w--) {
				LongSet seen = worlds.computeIfAbsent(in.readUTF(), d -> new LongOpenHashSet());
				for (int i = in.readInt(); i > 0; i--) {
					seen.add(in.readLong());
				}
			}
		}
	}

	static void save() {
		if (directory == null) {
			return;
		}
		try {
			for (String dimension : DIRTY_GROUND) {
				Long2ObjectMap<byte[]> ground = GROUND.get(dimension);
				write(directory.resolve(dimension.replace(':', '_').replace('/', '_') + ".bin"), out -> {
					out.writeUTF(dimension);
					out.writeInt(ground.size());
					for (Long2ObjectMap.Entry<byte[]> entry : ground.long2ObjectEntrySet()) {
						out.writeLong(entry.getLongKey());
						out.write(entry.getValue());
					}
				});
			}
			DIRTY_GROUND.clear();
			for (UUID player : DIRTY_SEEN) {
				Map<String, LongSet> worlds = SEEN.get(player);
				write(directory.resolve("players").resolve(player + ".bin"), out -> {
					out.writeInt(worlds.size());
					for (Map.Entry<String, LongSet> world : worlds.entrySet()) {
						out.writeUTF(world.getKey());
						out.writeInt(world.getValue().size());
						for (long at : world.getValue()) {
							out.writeLong(at);
						}
					}
				});
			}
			DIRTY_SEEN.clear();
		} catch (IOException e) {
			CivilCraft.LOGGER.error("Could not save the survey chart", e);
		}
	}

	private interface Body {
		void write(DataOutputStream out) throws IOException;
	}

	/** Written beside the file first and moved over it, so a crash halfway never leaves half a chart. */
	private static void write(Path file, Body body) throws IOException {
		Files.createDirectories(file.getParent());
		Path temp = file.resolveSibling(file.getFileName() + ".tmp");
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(temp)))) {
			out.writeInt(VERSION);
			body.write(out);
		}
		Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
	}
}
