package com.civilcraft.items.mastery;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One player's handling record for every weapon type. Saved with the profile. */
public final class MasteryData {
	/** One weapon type: experience, the kinds of mob it has killed and the damage dealt with it. */
	public static final class Record {
		public double xp;
		public double damage;
		public Set<String> kinds = new HashSet<>();
	}

	public Map<String, Record> types = new HashMap<>();

	Record of(WeaponType type) {
		return types.computeIfAbsent(type.id(), id -> new Record());
	}

	Record peek(WeaponType type) {
		Record found = types.get(type.id());
		return found == null ? new Record() : found;
	}
}
