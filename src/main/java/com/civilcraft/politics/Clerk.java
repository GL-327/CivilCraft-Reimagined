package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The MFLUX clerk: the rules that settle the dull cases so a government never waits on an admin. Pure functions on plain
 * values, so they can be tested with any clock. Every number here is a plain constant on purpose.
 */
final class Clerk {
	/** A candidate who has not logged in for this long is skipped at the count. */
	static final long AWAY_MS = 7 * DAY;
	/** An officeholder or party leader gone this long has left: the seat falls vacant. */
	static final long LEFT_MS = 14 * DAY;
	/** A party whose members have all been gone this long is dissolved. */
	static final long GHOST_PARTY_MS = 45 * DAY;
	/** A vacant seat waits this long for an election before the clerk fills it. */
	static final long VACANCY_GRACE_MS = DAY;
	/** Fewer eligible voters than this and the ballots mean nothing, so seniority decides. */
	static final int MIN_ELECTORATE = 3;

	/** A candidate with the votes counted so far. */
	record Entrant(UUID id, int votes, long playMs, long filedAt, long lastSeen) {
	}

	/** A citizen the clerk could seat. The caller has already checked they are allowed to hold office. */
	record Member(UUID id, long playMs, long lastSeen) {
	}

	/** How a race was settled, for the notice. */
	enum How {
		NONE("Nobody stood."),
		UNOPPOSED("Unopposed."),
		ELECTED("Elected."),
		TIE_BREAK("Tied on votes, decided by playtime."),
		SENIORITY("Too few voters for the count to mean anything, decided by playtime.");

		final String note;

		How(String note) {
			this.note = note;
		}
	}

	/** Candidates best first, and how the first was found. */
	record Race(List<Entrant> ranked, How how) {
		@Nullable UUID winner() {
			return ranked.isEmpty() ? null : ranked.get(0).id();
		}

		@Nullable UUID runnerUp() {
			return ranked.size() < 2 ? null : ranked.get(1).id();
		}
	}

	private Clerk() {
	}

	static boolean away(long lastSeen, long now) {
		return now - lastSeen > AWAY_MS;
	}

	static boolean left(long lastSeen, long now) {
		return now - lastSeen > LEFT_MS;
	}

	static boolean vacancyDue(long since, long now) {
		return now - since >= VACANCY_GRACE_MS;
	}

	/** Most votes first. A tie goes to whoever has played longer, then to whoever filed first, then to the lower id so it is always the same answer. */
	static final Comparator<Entrant> ORDER = Comparator.<Entrant>comparingInt(e -> -e.votes())
		.thenComparingLong(e -> -e.playMs())
		.thenComparingLong(Entrant::filedAt)
		.thenComparing(Entrant::id);

	/**
	 * Settles one office. Candidates who have been away for a week are skipped. With too few voters the ballots are
	 * ignored and playtime decides. A lone candidate wins unopposed with no vote needed.
	 */
	static Race run(Collection<Entrant> entrants, boolean countBallots, long now) {
		List<Entrant> ranked = new ArrayList<>();
		for (Entrant entrant : entrants) {
			if (!away(entrant.lastSeen(), now)) {
				ranked.add(countBallots ? entrant : new Entrant(entrant.id(), 0, entrant.playMs(), entrant.filedAt(), entrant.lastSeen()));
			}
		}
		ranked.sort(ORDER);
		if (ranked.isEmpty()) {
			return new Race(ranked, How.NONE);
		}
		if (ranked.size() == 1) {
			return new Race(ranked, How.UNOPPOSED);
		}
		if (!countBallots) {
			return new Race(ranked, How.SENIORITY);
		}
		boolean tied = ranked.get(0).votes() == ranked.get(1).votes();
		return new Race(ranked, tied ? How.TIE_BREAK : How.ELECTED);
	}

	/** The longest-played citizen seen this week who is not in {@code except}, or null. */
	static @Nullable UUID appoint(Collection<Member> pool, Set<UUID> except, long now) {
		return pool.stream()
			.filter(m -> !except.contains(m.id()) && !away(m.lastSeen(), now))
			.min(Comparator.<Member>comparingLong(m -> -m.playMs()).thenComparing(Member::id))
			.map(Member::id)
			.orElse(null);
	}

	/** A party leader who has gone passes the lead to the longest-played member seen this week, or null if there is nobody. */
	static @Nullable UUID heir(Collection<Member> members, UUID leader, long now) {
		return appoint(members, Set.of(leader), now);
	}

	/** True when nobody in the party has been seen for 45 days. */
	static boolean ghostParty(Collection<Member> members, long now) {
		return members.stream().allMatch(m -> now - m.lastSeen() > GHOST_PARTY_MS);
	}

	/** Ballots count once enough players are allowed to vote. */
	static boolean ballotsCount(int eligibleVoters) {
		return eligibleVoters >= MIN_ELECTORATE;
	}
}
