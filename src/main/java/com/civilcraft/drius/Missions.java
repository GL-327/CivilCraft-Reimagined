package com.civilcraft.drius;

import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.politics.crisis.Crises;
import com.civilcraft.slayer.Slayers;
import com.civilcraft.world.hunt.Hunt;
import com.civilcraft.world.tunnel.Tunnel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Whether a player is on a mission, and which one. */
public final class Missions {
	private Missions() {
	}

	/** The mission the player is on, or null. The first that holds in the order of {@link Mission} wins. */
	public static @Nullable Mission current(ServerPlayer player) {
		boolean fight = BossFight.active().stream().anyMatch(f -> f.present().contains(player));
		return current(Slayers.quest(player) != null, Tunnel.isCopy(player.level()), fight, Crises.active() != null, Hunt.live());
	}

	public static @Nullable Mission current(boolean contract, boolean run, boolean fight, boolean incident, boolean hunt) {
		if (fight) {
			return Mission.FIGHT;
		}
		if (run) {
			return Mission.RUN;
		}
		if (contract) {
			return Mission.CONTRACT;
		}
		if (hunt) {
			return Mission.HUNT;
		}
		return incident ? Mission.INCIDENT : null;
	}

	/** "Contract closed. 41 seconds." Past two minutes it counts whole minutes. */
	public static String debrief(Mission mission, long seconds) {
		String time = seconds < 120 ? seconds + (seconds == 1 ? " second" : " seconds") : seconds / 60 + " minutes";
		return mission.label() + " closed. " + time + ".";
	}
}
