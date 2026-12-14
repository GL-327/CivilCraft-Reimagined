package com.civilcraft.world.tunnel.device;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.boss.BossFight;
import com.civilcraft.world.tunnel.Tunnel;
import com.civilcraft.world.tunnel.run.EdgeGuard;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** The guard at the last copy of each band. Beating it opens the next band for the players who stood against it. */
final class Guards {
	private static final double CREDIT_RANGE = 48;

	private record Fight(int band, UUID challenger) {
	}

	private static final Map<BossFight, Fight> FIGHTS = new IdentityHashMap<>();

	private Guards() {
	}

	static void init() {
		BossFight.ENDED.register(Guards::ended);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FIGHTS.clear());
	}

	static boolean awake(ServerLevel level, int band) {
		return FIGHTS.entrySet().stream().anyMatch(entry -> entry.getKey().level() == level && entry.getValue().band == band);
	}

	/** Wakes the guard that waits for {@code player} in this copy. Returns why not, or null when it is awake. */
	static @Nullable String challenge(ServerPlayer player) {
		ServerLevel level = player.level();
		int band = DeviceRules.guardHere(Tunnel.copyNumber(level), Travel.guards(player));
		if (band == 0) {
			return "No guard waits here for you.";
		}
		if (awake(level, band)) {
			return "The guard here is already awake.";
		}
		BossFight fight = EdgeGuard.raise(player, band);
		if (fight == null) {
			return "The ground ahead will not hold a fight. Step away from the tunnel and look elsewhere.";
		}
		FIGHTS.put(fight, new Fight(band, player.getUUID()));
		Txt.actionBar(player, "&cThe guard of copy " + DeviceRules.edge(band) + " is awake.");
		return null;
	}

	private static void ended(BossFight fight, boolean defeated) {
		Fight done = FIGHTS.remove(fight);
		if (done == null || !defeated) {
			return;
		}
		ServerPlayer challenger = Tasks.server().getPlayerList().getPlayer(done.challenger);
		if (challenger != null) {
			credit(challenger, done.band);
		}
		for (ServerPlayer player : fight.level().players()) {
			if (player.distanceToSqr(fight.centre()) <= CREDIT_RANGE * CREDIT_RANGE) {
				credit(player, done.band);
			}
		}
	}

	/** Saved on the profile. Only the next guard in order counts, so a band can not be skipped. */
	private static void credit(ServerPlayer player, int band) {
		DeviceData data = Travel.data(player);
		if (data.guards != band - 1) {
			return;
		}
		data.guards = band;
		Profiles.of(player).markDirty();
		Txt.send(player, band >= DeviceRules.BANDS
			? "&aThe last edge is behind you. The device opens every copy to 100."
			: "&aThe guard is gone. The device now opens copies " + DeviceRules.first(band + 1) + " to " + DeviceRules.edge(band + 1) + ".");
	}
}
