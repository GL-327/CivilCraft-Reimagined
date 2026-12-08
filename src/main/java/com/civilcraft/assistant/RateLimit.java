package com.civilcraft.assistant;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One question per player per window. */
final class RateLimit {
	private final long windowMillis;
	private final Map<UUID, Long> last = new HashMap<>();

	RateLimit(long windowMillis) {
		this.windowMillis = windowMillis;
	}

	/** True and starts a new window if the player may ask now. */
	boolean tryAcquire(UUID player, long nowMillis) {
		Long before = last.get(player);
		if (before != null && nowMillis - before < windowMillis) {
			return false;
		}
		last.put(player, nowMillis);
		return true;
	}

	void forget(UUID player) {
		last.remove(player);
	}
}
