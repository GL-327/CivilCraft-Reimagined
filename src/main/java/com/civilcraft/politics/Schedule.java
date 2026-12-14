package com.civilcraft.politics;

import static com.civilcraft.politics.Government.HOUR;

import org.jspecify.annotations.Nullable;

/**
 * When the election cycle moves, as pure rules on saved wall clock times. The clock only decides what is due; the
 * caller applies it. Missing a boundary because the server was off never skips a stage and never fires one twice.
 */
final class Schedule {
	/** A boundary crossed within this long of its time counts as on time. Later than that, the server was off or stalled. */
	static final long ON_TIME_MS = 5 * 60 * 1000;
	/** Nominations or voting that ran out while the server was down stay open this long after it returns, once. */
	static final long CATCHUP_GRACE_MS = 12 * HOUR;
	/** Players get a reminder this long before nominations or voting close. */
	static final long CLOSING_REMINDER_MS = 12 * HOUR;
	/** Players get a heads-up this long before nominations open. */
	static final long OPENING_REMINDER_MS = 24 * HOUR;
	/** After a count that left the Chair empty the next election comes this soon instead of after a full term. */
	static final long VACANT_TERM_MS = 3 * 24 * HOUR;

	enum Kind {
		/** Nothing is due. */
		NONE,
		/** Enter the next phase, as of {@link Step#at}. */
		MOVE,
		/** Keep the current phase open until {@link Step#at}. */
		EXTEND
	}

	record Step(Kind kind, long at) {
		static final Step NONE = new Step(Kind.NONE, 0);
	}

	private Schedule() {
	}

	/** A fresh nation with nobody in office opens a founding election at once; one that already has officers starts a term. */
	static Phase firstPhase(boolean anyoneSeated) {
		return anyoneSeated ? Phase.TERM : Phase.NOMINATION;
	}

	/**
	 * What is due now. On time, the next phase starts at the old boundary so the cycle keeps its rhythm. Late, a
	 * nomination or voting window that the server slept through is first held open once so people can still take part;
	 * every other late boundary fires now and the next phase gets its full length from now.
	 */
	static Step due(Phase phase, long phaseStart, long phaseEnd, long extendedFor, long now) {
		if (now < phaseEnd) {
			return Step.NONE;
		}
		if (now - phaseEnd <= ON_TIME_MS) {
			return new Step(Kind.MOVE, phaseEnd);
		}
		if (phase != Phase.TERM && extendedFor != phaseStart) {
			return new Step(Kind.EXTEND, now + CATCHUP_GRACE_MS);
		}
		return new Step(Kind.MOVE, now);
	}

	/** The id a phase is known by in the saved reminder marker. */
	static String phaseId(Phase phase, long phaseStart) {
		return phase.name() + "@" + phaseStart;
	}

	/** True when the reminder for this phase is due and has not been sent. {@code sent} is the saved marker. */
	static boolean reminderDue(Phase phase, long phaseStart, long phaseEnd, @Nullable String sent, long now) {
		long window = phase == Phase.TERM ? OPENING_REMINDER_MS : CLOSING_REMINDER_MS;
		if (now >= phaseEnd || phaseEnd - now > window) {
			return false;
		}
		return !phaseId(phase, phaseStart).equals(sent);
	}

	/** How long the term lasts after a count: the full rest of the cycle, or a short one when the Chair's seat is still empty. */
	static long termLength(long cycleMs, long nominationMs, long votingMs, boolean chairSeated) {
		if (!chairSeated) {
			return VACANT_TERM_MS;
		}
		return Math.max(HOUR, cycleMs - nominationMs - votingMs);
	}
}
