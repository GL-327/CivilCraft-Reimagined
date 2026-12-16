package com.civilcraft.core.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Who died while away: a player who left in a fight and whose body was killed before they came back. The record is the only thing
 * that takes their things at login, so it is written first and kept until the clear has been saved.
 */
public final class Away {
	/** One death while away. {@code keep} is whether the world keeps inventories, so there is nothing to clear. */
	public static final class Gone {
		public String name = "";
		public String by = "";
		/** The killer's id when a player did it. A name can be anybody's on an offline server, so the killer is found by this. */
		public String byId = "";
		public boolean keep;
		public long at;
	}

	/** What the world file holds. */
	public static final class State {
		public Map<String, Gone> gone = new HashMap<>();
	}

	private Away() {
	}

	/** Writes down that a player died while away. A second death before the first is settled changes nothing. */
	public static Gone mark(State state, UUID player, String name, String by, boolean keep, long at) {
		Gone gone = new Gone();
		gone.name = name;
		gone.by = by;
		gone.keep = keep;
		gone.at = at;
		Gone first = state.gone.putIfAbsent(player.toString(), gone);
		return first == null ? gone : first;
	}

	/** The record for a player, or null when they did not die while away. It stays until {@link #settle}. */
	public static @Nullable Gone pending(State state, UUID player) {
		return state.gone.get(player.toString());
	}

	/** Takes the record out once its death has been carried out and saved. */
	public static void settle(State state, UUID player) {
		state.gone.remove(player.toString());
	}
}
