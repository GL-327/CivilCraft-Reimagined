package com.civilcraft.world.boss;

import com.civilcraft.core.text.Sys;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;

/**
 * How an item calls a boss that is built somewhere else. The boss registers a call under its id and the item asks for it
 * by that id, so neither needs to know the other's class. Until a boss registers, the call says so and costs nothing.
 */
public final class Calls {
	private static final Map<String, Function<ServerPlayer, Boolean>> CALLS = new HashMap<>();

	private Calls() {
	}

	/** {@code call} runs the call for this player and returns whether it went through: false leaves the item unused. */
	public static void register(String bossId, Function<ServerPlayer, Boolean> call) {
		CALLS.put(bossId, call);
	}

	/** True when something answered. With nothing registered the player is told in one line and nothing is used up. */
	public static boolean call(ServerPlayer player, String bossId) {
		Function<ServerPlayer, Boolean> call = CALLS.get(bossId);
		if (call == null) {
			Sys.say(player, "Nothing answers here yet.");
			return false;
		}
		return Boolean.TRUE.equals(call.apply(player));
	}

	public static boolean has(String bossId) {
		return CALLS.containsKey(bossId);
	}
}
