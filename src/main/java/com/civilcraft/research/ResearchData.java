package com.civilcraft.research;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Per-player unlocked Research Tree nodes, saved inside the player profile. */
public final class ResearchData {
	public Set<String> unlocked = new LinkedHashSet<>();
	/** The Supply Lines and Conditioning nodes ({@link ResearchPerks}) this player has. */
	public Set<String> perks = new LinkedHashSet<>();
	/** What this player has handed in towards a need and not yet used: "node|item" to a count. See {@link HandIns}. */
	public Map<String, Integer> handedIn = new LinkedHashMap<>();
	/** How many of each item this player has come by, by item id. See {@link Tally}. */
	public Map<String, Long> obtained = new LinkedHashMap<>();
	/** The most of each thing research has asked for that this player has carried at one time, by the id asked for. See {@link Tally}. */
	public Map<String, Long> held = new LinkedHashMap<>();
}
