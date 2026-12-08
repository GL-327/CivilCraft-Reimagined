package com.civilcraft.world.tunnel.run;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The team that is forming at the gate: the first to sign on starts the count, anyone who signs on before it ends joins. */
final class Signup {
	static final int MAX_TEAM = 4;
	static final int COUNT_TICKS = 20 * 20;

	private final List<UUID> members = new ArrayList<>();
	private long startedAt = -1;

	/** False when the team is full, the count is over or the contractor is already in. The first to join starts the count. */
	boolean join(UUID player, long now) {
		if (members.size() >= MAX_TEAM || members.contains(player) || startedAt >= 0 && over(now)) {
			return false;
		}
		if (members.isEmpty()) {
			startedAt = now;
		}
		members.add(player);
		return true;
	}

	/** Takes a contractor out before the count ends. The count goes on unless nobody is left. */
	boolean leave(UUID player) {
		boolean removed = members.remove(player);
		if (members.isEmpty()) {
			startedAt = -1;
		}
		return removed;
	}

	boolean contains(UUID player) {
		return members.contains(player);
	}

	boolean isEmpty() {
		return members.isEmpty();
	}

	boolean over(long now) {
		return startedAt >= 0 && now - startedAt >= COUNT_TICKS;
	}

	/** Whole seconds until the count ends, rounded up; 0 once it is over. */
	int secondsLeft(long now) {
		if (startedAt < 0) {
			return COUNT_TICKS / 20;
		}
		return (int) Math.max(0, (COUNT_TICKS - (now - startedAt) + 19) / 20);
	}

	List<UUID> members() {
		return List.copyOf(members);
	}
}
