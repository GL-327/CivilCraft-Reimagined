package com.civilcraft.stats;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/** Ability resource: 100 + INTELLIGENCE, regenerating 2% of the maximum per second. Not saved; full after joining or respawning. */
public final class Mana {
	private static final int REGEN_TICKS = 10;
	private static final double REGEN_PER_SECOND = 0.02;

	private static final Map<UUID, Double> CURRENT = new HashMap<>();

	private Mana() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(REGEN_TICKS, Mana::regenerate));
		ServerPlayerEvents.JOIN.register(player -> CURRENT.remove(player.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> CURRENT.remove(newPlayer.getUUID()));
		ServerPlayerEvents.LEAVE.register(player -> CURRENT.remove(player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CURRENT.clear());
		Tester.onEnable(player -> CURRENT.put(player.getUUID(), max(player)));
	}

	public static double max(ServerPlayer player) {
		return 100 + PlayerStats.get(player, Stat.INTELLIGENCE);
	}

	public static double current(ServerPlayer player) {
		double max = max(player);
		if (Tester.isActive(player)) {
			return max;
		}
		double value = CURRENT.getOrDefault(player.getUUID(), max);
		return Math.min(value, max);
	}

	/** Takes the mana and returns true, or returns false and takes nothing if there is not enough. */
	public static boolean spend(ServerPlayer player, double amount) {
		if (Tester.isActive(player)) {
			return true;
		}
		double value = current(player);
		if (value < amount) {
			return false;
		}
		CURRENT.put(player.getUUID(), value - amount);
		return true;
	}

	public static void restore(ServerPlayer player, double amount) {
		CURRENT.put(player.getUUID(), Math.min(max(player), current(player) + amount));
	}

	private static void regenerate() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			double max = max(player);
			double value = current(player);
			if (value < max) {
				restore(player, max * REGEN_PER_SECOND * REGEN_TICKS / 20);
			}
		}
	}
}
