package com.civilcraft.world.copies;

import com.civilcraft.core.data.JsonStore;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** What the server remembers about the copies and the tunnels that lead to them. */
final class CopyState {
	static final JsonStore<CopyState> STORE = JsonStore.open("copies.json", CopyState.class, CopyState::new);

	static final class World {
		/** When its boss was last beaten, in milliseconds. 0 when it never was. */
		long bossDown;
		/** Whether somebody has repaired the way down. */
		boolean downRepaired;
		/** When each structure's guards were last sent out, by its key. */
		Map<String, Long> guarded = new HashMap<>();
		/** The boss's places seen to stand whole, by key and spot, so ground made before one stood there is mended once. */
		java.util.Set<String> rooms = new java.util.HashSet<>();
	}

	/** A tunnel in the wild of the server world. */
	static final class Wild {
		int x;
		int y;
		int z;
		boolean built;
		boolean repaired;
		String by = "";
	}

	Map<String, World> worlds = new LinkedHashMap<>();
	/** By the cell of the grid they stand in. */
	Map<String, Wild> wild = new LinkedHashMap<>();
	/** Set once the files of the old copies have been cleared away. */
	boolean rebuilt;

	static World world(Copy copy) {
		return STORE.get().worlds.computeIfAbsent(copy.number, key -> new World());
	}

	static void changed() {
		STORE.markDirty();
	}
}
