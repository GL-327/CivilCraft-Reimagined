package com.civilcraft.world.nemesis;

import com.civilcraft.core.player.ProfileKey;
import java.util.ArrayList;
import java.util.List;

/** The Nemeses that have a grudge against one player. */
public class NemesisData {
	public static final ProfileKey<NemesisData> KEY = ProfileKey.of("nemesis", NemesisData.class, NemesisData::new);

	public List<Grudge> grudges = new ArrayList<>();
}
