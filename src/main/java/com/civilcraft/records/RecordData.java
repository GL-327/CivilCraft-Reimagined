package com.civilcraft.records;

import com.civilcraft.core.player.ProfileKey;
import java.util.LinkedHashSet;
import java.util.Set;

/** What a player has recovered, saved on their profile. */
public final class RecordData {
	static final ProfileKey<RecordData> KEY = ProfileKey.of("records", RecordData.class, RecordData::new);

	/** Ids of the pages the player holds, in the order they were found. */
	public Set<String> found = new LinkedHashSet<>();
	/** One-time sources that already fired, so a source with several pages hands out only one per trigger. */
	public Set<String> fired = new LinkedHashSet<>();
	public int deaths;
	/** Set while the player has stood in the outermost ring since last being at the Monument. */
	public boolean farTrip;
}
