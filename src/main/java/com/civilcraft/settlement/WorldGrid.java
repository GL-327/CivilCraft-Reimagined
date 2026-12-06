package com.civilcraft.settlement;

import com.civilcraft.settlement.scan.Cell;
import com.civilcraft.settlement.scan.Cells;
import com.civilcraft.settlement.scan.Feature;
import com.civilcraft.settlement.scan.Grid;
import com.civilcraft.settlement.scan.Kind;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * The scanner's view of a level. It reads only chunks that are already in memory and answers {@link Kind#UNKNOWN}
 * for the rest, so scanning never loads a chunk. Block states of one chunk are looked up through a one-entry cache.
 */
final class WorldGrid implements Grid {
	private static final Cell STATION = Cell.solid("civilcraft:station");

	private final ServerLevel level;
	private final Set<String> stationBlocks = new HashSet<>();
	private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
	private final Map<Long, Map<Long, Cell>> hangings = new HashMap<>();
	private final Map<Long, Map<Long, Integer>> animals = new HashMap<>();
	private long cachedKey = Long.MIN_VALUE;
	private LevelChunk cached;
	private long hangingKey = Long.MIN_VALUE;
	private Map<Long, Cell> hangingCache;

	WorldGrid(ServerLevel level) {
		this.level = level;
		for (StationType type : StationTypes.all()) {
			if (type.block() != null) {
				stationBlocks.add(BuiltInRegistries.BLOCK.getKey(type.block()).toString());
			}
		}
	}

	/** Forget which chunk was last read; it may have been unloaded since the previous tick. */
	void refresh() {
		cachedKey = Long.MIN_VALUE;
		cached = null;
	}

	@Override
	public Cell cell(int x, int y, int z) {
		if (y < level.getMinY()) {
			return Cell.solid("minecraft:bedrock");
		}
		if (y > level.getMaxY()) {
			return Cell.AIR;
		}
		LevelChunk chunk = chunk(x >> 4, z >> 4);
		if (chunk == null) {
			return Cell.UNKNOWN;
		}
		Cell cell = BlockClasses.of(chunk.getBlockState(cursor.set(x, y, z)));
		if (cell.kind() == Kind.AIR) {
			Cell hanging = hangingsOf(x >> 4, z >> 4).get(Cells.pack(x, y, z));
			return hanging != null ? hanging : cell;
		}
		if (stationBlocks.contains(cell.block()) && Stations.at(level, new BlockPos(x, y, z)) != null) {
			// A public station's block is furniture of the town, not of any home.
			return STATION;
		}
		return cell;
	}

	@Override
	public int light(int x, int y, int z) {
		return chunk(x >> 4, z >> 4) == null ? 0 : level.getBrightness(LightLayer.BLOCK, new BlockPos(x, y, z));
	}

	@Override
	public int top(int x, int z) {
		LevelChunk chunk = chunk(x >> 4, z >> 4);
		// An unloaded column is never reported as open sky: the room fill reads UNKNOWN next and stops without a verdict.
		return chunk == null ? Integer.MAX_VALUE : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
	}

	@Override
	public int minY() {
		return level.getMinY();
	}

	@Override
	public long[] animals(int chunkX, int chunkZ) {
		return animalsOf(chunkX, chunkZ).keySet().stream().mapToLong(Long::longValue).toArray();
	}

	@Override
	public int animalsAt(int x, int y, int z) {
		return animalsOf(x >> 4, z >> 4).getOrDefault(Cells.pack(x, y, z), 0);
	}

	private LevelChunk chunk(int chunkX, int chunkZ) {
		long key = Cells.chunk(chunkX, chunkZ);
		if (key != cachedKey) {
			cached = level.getChunkSource().getChunkNow(chunkX, chunkZ);
			cachedKey = key;
		}
		return cached;
	}

	private Map<Long, Cell> hangingsOf(int chunkX, int chunkZ) {
		long key = Cells.chunk(chunkX, chunkZ);
		if (key != hangingKey) {
			hangingCache = hangings.computeIfAbsent(key, k -> loadHangings(chunkX, chunkZ));
			hangingKey = key;
		}
		return hangingCache;
	}

	/** Item frames, paintings and armor stands are entities, so they are read once per chunk and laid over the blocks. */
	private Map<Long, Cell> loadHangings(int chunkX, int chunkZ) {
		Map<Long, Cell> found = new HashMap<>();
		AABB box = chunkBox(chunkX, chunkZ);
		for (HangingEntity entity : level.getEntitiesOfClass(HangingEntity.class, box)) {
			BlockPos pos = entity.blockPosition();
			found.put(Cells.pack(pos.getX(), pos.getY(), pos.getZ()), Cell.featured(Kind.OPEN, "civilcraft:hanging", Feature.DECORATION));
		}
		for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, box)) {
			BlockPos pos = stand.blockPosition();
			found.put(Cells.pack(pos.getX(), pos.getY(), pos.getZ()), Cell.featured(Kind.OPEN, "civilcraft:armor_stand", Feature.DECORATION));
		}
		return found;
	}

	private Map<Long, Integer> animalsOf(int chunkX, int chunkZ) {
		return animals.computeIfAbsent(Cells.chunk(chunkX, chunkZ), key -> {
			Map<Long, Integer> found = new HashMap<>();
			for (Animal animal : level.getEntitiesOfClass(Animal.class, chunkBox(chunkX, chunkZ), candidate -> !(candidate instanceof TamableAnimal))) {
				BlockPos pos = animal.blockPosition();
				found.merge(Cells.pack(pos.getX(), pos.getY(), pos.getZ()), 1, Integer::sum);
			}
			return found;
		});
	}

	private AABB chunkBox(int chunkX, int chunkZ) {
		return new AABB(chunkX << 4, level.getMinY(), chunkZ << 4, (chunkX << 4) + 16, level.getMaxY() + 1, (chunkZ << 4) + 16);
	}
}
