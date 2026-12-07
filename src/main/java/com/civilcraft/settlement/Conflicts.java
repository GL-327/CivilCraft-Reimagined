package com.civilcraft.settlement;

import com.civilcraft.settlement.caravan.Caravans;
import com.civilcraft.settlement.siege.Sieges;
import com.civilcraft.settlement.war.Wars;

/** Starts the three ways settlements meet the outside: caravans on the road, wars between towns and sieges by monsters. */
public final class Conflicts {
	private Conflicts() {
	}

	public static void init() {
		Caravans.init();
		Wars.init();
		Sieges.init();
	}
}
