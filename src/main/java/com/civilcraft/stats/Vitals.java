package com.civilcraft.stats;

import net.minecraft.server.level.ServerPlayer;

/** HP is vanilla health as a fraction of the HEALTH stat, so changing max HP keeps the ratio. */
public final class Vitals {
	private Vitals() {
	}

	public static double maxHp(ServerPlayer player) {
		return PlayerStats.get(player, Stat.HEALTH);
	}

	public static double hp(ServerPlayer player) {
		return player.getHealth() / player.getMaxHealth() * maxHp(player);
	}
}
