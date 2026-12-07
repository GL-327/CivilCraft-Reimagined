package com.civilcraft.bestiary;

import java.util.HashMap;
import java.util.Map;

/** One player's weighted kill count per bestiary family. */
public final class BestiaryData {
	public Map<String, Long> kills = new HashMap<>();
}
