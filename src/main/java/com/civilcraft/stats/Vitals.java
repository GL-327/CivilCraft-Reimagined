package com.civilcraft.stats;

import com.civilcraft.mobs.Mobs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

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

	/** Players read the HEALTH stat; mobs their profile, or vanilla max health x5. */
	public static double maxHp(LivingEntity entity) {
		return entity instanceof ServerPlayer player ? maxHp(player) : Mobs.maxHp(entity);
	}

	public static double hp(LivingEntity entity) {
		return entity.getHealth() / entity.getMaxHealth() * maxHp(entity);
	}
}
