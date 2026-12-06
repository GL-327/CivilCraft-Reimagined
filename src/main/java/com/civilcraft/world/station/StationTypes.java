package com.civilcraft.world.station;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public final class StationTypes {
	private static final Map<String, StationType> TYPES = new LinkedHashMap<>();

	private StationTypes() {
	}

	/** Call during mod initialisation, before a server starts. */
	public static StationType register(StationType type) {
		if (type.use() == null) {
			throw new IllegalStateException("Station type " + type.id() + " has no onUse handler");
		}
		if ((type.block() == null) == (type.body() == null)) {
			throw new IllegalStateException("Station type " + type.id() + " must be either a block or an NPC");
		}
		if (TYPES.putIfAbsent(type.id(), type) != null) {
			throw new IllegalStateException("Station type " + type.id() + " is registered twice");
		}
		return type;
	}

	public static @Nullable StationType get(String id) {
		return TYPES.get(id);
	}

	public static Collection<StationType> all() {
		return TYPES.values();
	}
}
