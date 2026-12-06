package com.civilcraft.slayer;

import com.civilcraft.mobs.Loot;
import com.civilcraft.mobs.MobType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * One row of the catalog's summary table: what the quest costs and pays, how much charge it needs, the boss and its
 * drops, and how to start its fight. {@code kills} is the charge the quest needs (a plain kill is 1 charge).
 */
public record SlayerTier(int number, Gear gear, long fee, int kills, int xp, long coins, MobType boss, Loot loot, Fight fight) {
	@FunctionalInterface
	public interface Fight {
		SlayerFight create(SlayerTier tier, ServerLevel level, Vec3 centre);
	}
}
