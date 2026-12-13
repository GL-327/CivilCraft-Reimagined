package com.civilcraft.research;

import java.util.LinkedHashSet;
import java.util.Set;

/** Per-player unlocked Research Tree nodes, saved inside the player profile. */
public final class ResearchData {
	public Set<String> unlocked = new LinkedHashSet<>();
}
