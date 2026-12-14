package com.civilcraft.politics;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the offices filled between elections. An officeholder who has left falls out of the seat; an empty seat waits a
 * day for an election and is then given to the longest-played active citizen. Runs on saved times, so downtime changes nothing.
 */
final class Vacancies {
	private static final Office[] ORDER = {Office.CHAIR, Office.JUDGE, Office.VICE_CHAIR};

	private Vacancies() {
	}

	static @Nullable UUID holder(Office office) {
		State s = Government.state();
		return switch (office) {
			case CHAIR -> s.chair;
			case VICE_CHAIR -> s.vice;
			case JUDGE -> s.judge;
		};
	}

	static void tick(long now) {
		State s = Government.state();
		if (s.dictator != null) {
			return;
		}
		for (Office office : ORDER) {
			UUID holder = holder(office);
			if (holder != null && Clerk.left(Citizens.lastSeen(holder), now)) {
				Impeachment.vacate(holder);
				ActLog.announce(office.title + " seat vacated: " + Citizens.name(holder) + " has not been seen for " + Clerk.LEFT_MS / Government.DAY + " days.");
			}
		}
		List<Office> opened = new ArrayList<>();
		for (Office office : ORDER) {
			if (holder(office) != null) {
				if (s.vacantSince.remove(office.name()) != null) {
					Government.save();
				}
			} else if (s.vacantSince.putIfAbsent(office.name(), now) == null) {
				opened.add(office);
				Government.save();
			}
		}
		if (s.phase != Phase.TERM) {
			return;
		}
		if (!opened.isEmpty()) {
			ActLog.announce("Vacant: " + names(opened) + ". The next election fills it, or the clerk does after " + Clerk.VACANCY_GRACE_MS / Government.HOUR + " hours.");
		}
		fill(now);
	}

	private static String names(List<Office> offices) {
		return String.join(" and ", offices.stream().map(o -> o.title).toList());
	}

	/** Gives each empty seat that has waited long enough to the longest-played active citizen who holds nothing. */
	private static void fill(long now) {
		State s = Government.state();
		List<Clerk.Member> pool = null;
		for (Office office : ORDER) {
			Long since = s.vacantSince.get(office.name());
			if (holder(office) != null || since == null || !Clerk.vacancyDue(since, now)) {
				continue;
			}
			if (pool == null) {
				pool = Election.pool(now);
			}
			Set<UUID> taken = new HashSet<>();
			for (Office other : Office.values()) {
				if (holder(other) != null) {
					taken.add(holder(other));
				}
			}
			UUID pick = Clerk.appoint(pool, taken, now);
			if (pick == null) {
				continue;
			}
			Election.assign(office, pick);
			if (office == Office.CHAIR) {
				s.chairStreak = 1;
				s.chairActing = false;
			}
			s.vacantSince.remove(office.name());
			Government.save();
			ActLog.announce(Citizens.name(pick) + " is seated as " + office.title + " by the clerk. The seat sat empty and they have played the longest.");
		}
	}
}
