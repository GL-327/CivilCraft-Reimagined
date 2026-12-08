package com.civilcraft.drius;

import com.civilcraft.core.player.ProfileKey;
import java.util.LinkedHashSet;
import java.util.Set;

/** What a player has salvaged, saved on their profile. */
final class DriusData {
	static final ProfileKey<DriusData> KEY = ProfileKey.of("drius", DriusData.class, DriusData::new);

	/** Keys of the home world bodies this player has already stripped. */
	public Set<String> salvaged = new LinkedHashSet<>();
}
