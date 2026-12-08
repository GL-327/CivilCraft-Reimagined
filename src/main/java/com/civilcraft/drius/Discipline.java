package com.civilcraft.drius;

import java.util.EnumMap;
import java.util.Map;

/** One wearer's record with the suit: which breaches were warned and until when the suit is locked. Times are server ticks. */
final class Discipline {
	enum Response {
		WARNED,
		LOCKED
	}

	/** A warning is forgotten after this long, so an old one does not make the next breach a lock. */
	static final long WARNING_TICKS = 10 * 60 * 20L;

	private final Map<Breach, Long> warned = new EnumMap<>(Breach.class);
	private long lockedUntil;

	/** The first breach of a kind gets a warning, a repeat while the warning stands locks the suit. */
	Response breach(Breach breach, long now, long lockTicks) {
		Long at = warned.get(breach);
		if (at != null && now - at < WARNING_TICKS) {
			lockedUntil = now + lockTicks;
			warned.remove(breach);
			return Response.LOCKED;
		}
		warned.put(breach, now);
		return Response.WARNED;
	}

	boolean locked(long now) {
		return now < lockedUntil;
	}
}
