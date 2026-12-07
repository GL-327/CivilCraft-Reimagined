package com.civilcraft.items.station;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.world.station.Station;
import com.civilcraft.world.station.Stations;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What the altar and the anvil share: the saved state, who owns the session, and giving it up when its owner wanders off. */
public final class Sessions {
	/** An untouched session is handed back to its owner after this long, so a station is never blocked for good. */
	private static final long IDLE_MS = 15 * 60_000L;

	private Sessions() {
	}

	/** A leaving player takes their things along, so a station is never held by someone who is not there. */
	public static void init() {
		ServerPlayerEvents.LEAVE.register(player -> {
			String id = player.getUUID().toString();
			for (Station station : Stations.all()) {
				if (id.equals(station.get("owner"))) {
					release(station);
				}
			}
		});
	}

	/** Ends whatever session the station holds and returns its items to their owner. Sessions only belong to online players. */
	public static void release(Station station) {
		String owner = station.get("owner");
		if (owner != null && !owner.isEmpty() && station.type() != null && station.type().tick() != null) {
			// Backdating the session makes the station's own idle check hand everything back now.
			station.put("touched", "0");
			station.type().tick().accept(station);
		}
	}

	/** Owner and time are kept beside the state so the once-a-second check does not have to read any items. */
	public static void save(Station station, String state, @Nullable UUID owner, long touched) {
		station.put("owner", owner == null ? "" : owner.toString());
		station.put("touched", Long.toString(touched));
		station.put("state", state);
	}

	/** The owner when the session has been untouched for too long and they are online to take the items; otherwise null. */
	public static @Nullable ServerPlayer expiredOwner(Station station) {
		String owner = station.get("owner");
		String touched = station.get("touched");
		if (owner == null || owner.isEmpty() || touched == null || System.currentTimeMillis() - Long.parseLong(touched) < IDLE_MS) {
			return null;
		}
		return Tasks.server().getPlayerList().getPlayer(UUID.fromString(owner));
	}

	/** The session owner if they are online, else the player who triggered the hand-back. */
	public static ServerPlayer receiver(@Nullable UUID owner, ServerPlayer fallback) {
		ServerPlayer online = owner == null ? null : Tasks.server().getPlayerList().getPlayer(owner);
		return online == null ? fallback : online;
	}

	public static String nameOf(@Nullable UUID player) {
		return player == null ? "someone" : Profiles.of(player).name();
	}
}
