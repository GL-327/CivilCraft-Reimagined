package com.civilcraft.slayer;

import com.civilcraft.core.player.ProfileKey;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Everything slayer-related that is saved per player. */
public final class SlayerData {
	public static final ProfileKey<SlayerData> KEY = ProfileKey.of("slayers", SlayerData.class, SlayerData::new);

	/** Cumulative slayer XP by family id. */
	public Map<String, Long> xp = new HashMap<>();
	public @Nullable Quest quest;

	long xp(String family) {
		return xp.getOrDefault(family, 0L);
	}
}
