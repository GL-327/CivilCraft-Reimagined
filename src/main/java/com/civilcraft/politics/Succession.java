package com.civilcraft.politics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Who takes over from a leader who is gone for good, for systems outside the government that nobody but their leader can run. */
public final class Succession {
	/** Longer than an office is kept for: a settlement belongs to its Mayor and a month away is still a holiday. */
	public static final long GONE_MS = 30 * Government.DAY;

	private Succession() {
	}

	/**
	 * The longest-played person of {@code first} seen this week, else of {@code then}, or null while {@code leader} has been here in
	 * the last month, was never recorded or nobody is left to take over.
	 */
	public static @Nullable UUID heir(UUID leader, Collection<UUID> first, Collection<UUID> then, long now) {
		long seen = Citizens.lastSeen(leader);
		if (!gone(seen, now)) {
			return null;
		}
		UUID heir = Clerk.heir(members(first), leader, now);
		return heir != null ? heir : Clerk.heir(members(then), leader, now);
	}

	static boolean gone(long lastSeen, long now) {
		return lastSeen > 0 && now - lastSeen > GONE_MS;
	}

	private static List<Clerk.Member> members(Collection<UUID> ids) {
		List<Clerk.Member> out = new ArrayList<>();
		for (UUID id : ids) {
			out.add(new Clerk.Member(id, Citizens.playMs(id), Citizens.lastSeen(id)));
		}
		return out;
	}
}
