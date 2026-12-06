package com.civilcraft.world.station;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** What gets saved: every station, plus a position index rebuilt after each load. */
final class StationData {
	List<Station> stations = new ArrayList<>();
	private transient Map<ResourceKey<Level>, Map<Long, Station>> byPos;

	/** Always read the list through here: it is what weeds out duplicates after a load. */
	List<Station> all() {
		index();
		return stations;
	}

	@Nullable Station at(ResourceKey<Level> dimension, BlockPos pos) {
		Map<Long, Station> inLevel = index().get(dimension);
		return inLevel == null ? null : inLevel.get(pos.asLong());
	}

	Iterable<Station> in(ResourceKey<Level> dimension) {
		Map<Long, Station> inLevel = index().get(dimension);
		return inLevel == null ? List.of() : inLevel.values();
	}

	void add(Station station) {
		index();
		stations.add(station);
		byPos.computeIfAbsent(station.dimension, k -> new HashMap<>()).put(station.pos.asLong(), station);
	}

	void remove(Station station) {
		stations.remove(station);
		Map<Long, Station> inLevel = index().get(station.dimension);
		if (inLevel != null) {
			inLevel.remove(station.pos.asLong(), station);
		}
	}

	private Map<ResourceKey<Level>, Map<Long, Station>> index() {
		if (byPos == null) {
			byPos = new HashMap<>();
			// A hand-edited file may hold two stations on one spot; the first wins and the extra is dropped.
			stations.removeIf(station -> byPos.computeIfAbsent(station.dimension, k -> new HashMap<>()).putIfAbsent(station.pos.asLong(), station) != null);
		}
		return byPos;
	}
}
