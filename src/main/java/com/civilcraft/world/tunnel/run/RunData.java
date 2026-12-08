package com.civilcraft.world.tunnel.run;

import com.civilcraft.core.player.ProfileKey;
import java.util.LinkedHashMap;
import java.util.Map;

/** What a contractor has done in the tunnels, saved on their profile. */
final class RunData {
	static final ProfileKey<RunData> KEY = ProfileKey.of("tunnel_runs", RunData.class, RunData::new);

	/** The deepest copy this contractor has reached, 0 for none. */
	int deepest;
	/** Case items still owed after a disconnect, handed over the next time the contractor joins. */
	Map<String, Integer> owed = new LinkedHashMap<>();
}
