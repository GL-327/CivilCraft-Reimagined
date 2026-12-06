package com.civilcraft.settlement;

import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * What a settlement's citizens do for it. Defense and fishing perks are wired here, as stats for members standing in
 * the claim; the rest are numbers other systems read when they need them. Nothing works while upkeep is unpaid.
 */
public final class Perks {
	private Perks() {
	}

	static void init() {
		PlayerStats.addSource((player, out) -> {
			Settlement settlement = Settlements.at(player.level(), player.blockPosition());
			if (settlement != null && settlement.isMember(player.getUUID())) {
				out.add(Stat.DEFENSE, total(settlement, Job.ARMORER));
				out.add(Stat.FISHING_SPEED, total(settlement, Job.FISHER));
			}
		});
	}

	/** The perk of all citizens with this job, capped: 15 Defense from armorers, 20% off reforge fees from smiths, and so on. */
	public static int total(Settlement settlement, Job job) {
		return settlement.producing() ? job.total(Citizens.count(settlement.citizens, job)) : 0;
	}

	/** The perk where something happens in the world, for systems that act on a place: 0 outside any claim. */
	public static int at(ServerLevel level, BlockPos pos, Job job) {
		Settlement settlement = Settlements.at(level, pos);
		return settlement == null ? 0 : total(settlement, job);
	}
}
