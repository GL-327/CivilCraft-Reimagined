package com.civilcraft.stats;

import net.minecraft.server.level.ServerPlayer;

/** Anything that adds to a player's stats: gear, pets, skills, reforges. Called when the stats are recomputed, so keep it cheap. */
@FunctionalInterface
public interface StatSource {
	void contribute(ServerPlayer player, StatMap out);
}
