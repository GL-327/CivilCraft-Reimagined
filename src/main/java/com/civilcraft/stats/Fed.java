package com.civilcraft.stats;

import com.civilcraft.core.Tasks;
import com.civilcraft.stats.damage.Damage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * There is no hunger. The food bar is held full with no saturation, which leaves vanilla's slow natural healing as the base
 * (about 1.25% of max health a second). Health Regen adds to it: every 100 doubles the base.
 */
public final class Fed {
	private static final int FULL = 20;
	/** Vanilla's slow healing, as a share of max health per second. */
	static final double BASE_PER_SECOND = 0.0125;
	private static final int PERIOD = 10;

	private Fed() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(PERIOD, Fed::tick));
	}

	private static void tick() {
		boolean second = Tasks.tick() % 20 < PERIOD;
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			player.getFoodData().setFoodLevel(FULL);
			player.getFoodData().setSaturation(0);
			if (second && player.isAlive() && player.getHealth() < player.getMaxHealth()) {
				double extra = bonusPerSecond(Vitals.maxHp(player), PlayerStats.get(player, Stat.HEALTH_REGEN));
				if (extra > 0) {
					Damage.heal(player, extra);
				}
			}
		}
	}

	/** What Health Regen heals each second on top of the base, in health points. */
	static double bonusPerSecond(double maxHp, double regen) {
		return Math.max(0, regen) / 100 * BASE_PER_SECOND * maxHp;
	}
}
