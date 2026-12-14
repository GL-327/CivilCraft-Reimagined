package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;
import static com.civilcraft.politics.Government.HOUR;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Candidate;
import com.civilcraft.politics.State.OfficeResult;
import com.civilcraft.politics.State.Party;
import com.civilcraft.politics.State.Refund;
import com.civilcraft.politics.State.Result;
import com.civilcraft.politics.State.Tally;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The election cycle: Nomination, Voting, then the rest of the term. Driven by real time and catches up in order
 * if the server was off through a boundary, so every phase change and the count happen exactly once.
 */
final class Election {
	static final long CHAIR_FEE = 10_000;
	static final long JUDGE_FEE = 5_000;
	private static final long REMOVED_BAR_MS = 30 * DAY;

	/** {@code result} is set when the term phase was entered after a count. */
	record Transition(Phase entered, @Nullable Result result) {
	}

	private Election() {
	}

	static long fee(Office office) {
		return office == Office.CHAIR ? CHAIR_FEE : JUDGE_FEE;
	}

	static long timeLeft(long now) {
		return Math.max(0, Government.state().phaseEnd - now);
	}

	/**
	 * Brings the cycle up to date, one boundary at a time. After downtime a nomination or voting window that ran out
	 * while the server was off is held open once for a short grace, so nobody loses a vote to a restart.
	 */
	static List<Transition> advance(long now) {
		State s = Government.state();
		List<Transition> done = new ArrayList<>();
		Transition first = ensureStarted(now);
		if (first != null) {
			done.add(first);
		}
		while (true) {
			Schedule.Step step = Schedule.due(s.phase, s.phaseStart, s.phaseEnd, s.extendedFor, now);
			if (step.kind() == Schedule.Kind.NONE) {
				break;
			}
			if (step.kind() == Schedule.Kind.EXTEND) {
				s.extendedFor = s.phaseStart;
				s.phaseEnd = step.at();
				Government.save();
				ActLog.announce(s.phase.label + " ran out while the server was off. It stays open for " + Txt.time(Schedule.CATCHUP_GRACE_MS / 1000) + " more.");
				break;
			}
			done.add(transition(step.at()));
		}
		return done;
	}

	/** The reminder text if one is due for the current phase and has not been sent, else null. It is marked sent, so a restart does not repeat it. */
	static @Nullable String reminder(long now) {
		State s = Government.state();
		if (!Schedule.reminderDue(s.phase, s.phaseStart, s.phaseEnd, s.reminded, now)) {
			return null;
		}
		s.reminded = Schedule.phaseId(s.phase, s.phaseStart);
		Government.save();
		String left = Txt.time(timeLeft(now) / 1000);
		return switch (s.phase) {
			case TERM -> "Nominations open in " + left + ". Standing for office needs " + Citizens.CANDIDATE_PLAY_MS / Government.HOUR + " hours played and "
				+ Citizens.CANDIDATE_MEMBER_MS / DAY + " days as a member.";
			case NOMINATION -> "Nominations close in " + left + ". " + candidates(Office.CHAIR).size() + " standing for Chair and " + candidates(Office.JUDGE).size()
				+ " for Judge. File at the podium or in /gov.";
			case VOTING -> "Voting closes in " + left + ". " + turnout() + " ballots cast so far. Vote with /vote.";
		};
	}

	/** Admin stepping: moves forward through the phases, counting votes on the way, until {@code target} is current. */
	static List<Transition> stepTo(Phase target, long now) {
		State s = Government.state();
		List<Transition> done = new ArrayList<>();
		Transition first = ensureStarted(now);
		if (first != null) {
			done.add(first);
		}
		while (s.phase != target) {
			done.add(transition(now));
		}
		return done;
	}

	/** The very first call on a nation: with nobody in office a founding election opens at once, otherwise a term begins. */
	private static @Nullable Transition ensureStarted(long now) {
		State s = Government.state();
		if (s.phaseEnd != 0) {
			return null;
		}
		boolean seated = s.chair != null || s.vice != null || s.judge != null || s.dictator != null;
		Phase first = Schedule.firstPhase(seated);
		enter(first, now);
		return first == Phase.TERM ? null : new Transition(first, null);
	}

	private static Transition transition(long at) {
		State s = Government.state();
		Phase next = s.phase.next();
		Result result = null;
		if (s.phase == Phase.VOTING) {
			result = resolve(at);
		}
		enter(next, at);
		return new Transition(next, result);
	}

	private static void enter(Phase phase, long at) {
		State s = Government.state();
		Config config = Config.get();
		long nomination = config.electionNominationHours * HOUR;
		long voting = config.electionVotingHours * HOUR;
		s.phase = phase;
		s.phaseStart = at;
		switch (phase) {
			case NOMINATION -> {
				s.candidates.clear();
				s.ballots.clear();
				s.phaseEnd = at + nomination;
			}
			case VOTING -> s.phaseEnd = at + voting;
			case TERM -> {
				s.termStart = at;
				s.phaseEnd = at + Schedule.termLength(config.electionCycleDays * DAY, nomination, voting, s.chair != null);
			}
		}
		Government.save();
	}

	/** Why this player cannot file for the office right now, or null if they can. */
	static @Nullable String candidateProblem(UUID id, Office office, long now) {
		State s = Government.state();
		if (office == Office.VICE_CHAIR) {
			throw new IllegalArgumentException("The Vice Chair is the runner-up, not a ballot");
		}
		if (s.phase != Phase.NOMINATION) {
			return "Nominations are not open.";
		}
		if (!Citizens.canStand(id, now)) {
			return "You need 10 hours of playtime and 7 days as a member to stand.";
		}
		Long removed = s.removed.get(id);
		if (removed != null && now - removed < REMOVED_BAR_MS) {
			return "You were removed by impeachment in the last 30 days.";
		}
		if (id.equals(s.dictator)) {
			return "The Dictator cannot stand while ruling.";
		}
		for (Candidate candidate : s.candidates) {
			if (candidate.id.equals(id)) {
				return "You have already filed; a player may hold one office at a time.";
			}
		}
		if (office == Office.CHAIR && id.equals(s.chair) && s.chairStreak >= 2 && !s.chairActing) {
			return "You have been Chair for two terms in a row.";
		}
		return null;
	}

	/** Pays the filing fee to the Treasury, from the party fund when {@code partyId} is given, and lists the candidate. */
	static @Nullable String file(UUID id, Office office, @Nullable String partyId, long now) {
		String problem = candidateProblem(id, office, now);
		if (problem != null) {
			return problem;
		}
		long fee = fee(office);
		if (partyId != null) {
			// The menu offered the fund while they were a member. They may have left the party before confirming.
			Party party = Parties.of(id);
			if (party == null || !party.id.equals(partyId)) {
				return "You are no longer in that party, so its fund cannot pay your fee.";
			}
		}
		String note = "Filing fee, " + office.title + " " + Citizens.name(id);
		boolean paid = partyId != null
			? Treasury.account("party:" + partyId).transferTo(Treasury.national(), fee, Reason.POLITICS, note)
			: Treasury.national().collectFrom(id, fee, Reason.POLITICS, note);
		if (!paid) {
			return partyId != null ? "The party fund cannot cover the " + fee + " filing fee." : "You need " + fee + " coins in your purse to file.";
		}
		Candidate candidate = new Candidate();
		candidate.id = id;
		candidate.office = office;
		candidate.fee = fee;
		candidate.filedAt = now;
		candidate.fundedBy = partyId;
		Government.state().candidates.add(candidate);
		Government.save();
		return null;
	}

	static List<Candidate> candidates(Office office) {
		List<Candidate> out = new ArrayList<>();
		for (Candidate candidate : Government.state().candidates) {
			if (candidate.office == office) {
				out.add(candidate);
			}
		}
		return out;
	}

	static @Nullable String voterProblem(UUID id, long now) {
		if (Government.state().phase != Phase.VOTING) {
			return "Voting is not open.";
		}
		if (!Citizens.canVote(id, now)) {
			return "You need 2 hours of playtime and 3 days as a member to vote.";
		}
		return null;
	}

	/** Records or changes the voter's ballot for one office; it can be changed until voting ends. */
	static @Nullable String vote(UUID voter, Office office, UUID candidate, long now) {
		String problem = voterProblem(voter, now);
		if (problem != null) {
			return problem;
		}
		if (candidates(office).stream().noneMatch(c -> c.id.equals(candidate))) {
			return "That player is not a candidate for " + office.title + ".";
		}
		Government.state().ballots.computeIfAbsent(voter, key -> new HashMap<>()).put(office, candidate);
		Government.save();
		return null;
	}

	static @Nullable UUID ballot(UUID voter, Office office) {
		Map<Office, UUID> ballot = Government.state().ballots.get(voter);
		return ballot == null ? null : ballot.get(office);
	}

	/** How many players have voted so far; the only figure shown while voting runs. */
	static int turnout() {
		return Government.state().ballots.size();
	}

	/** Everyone the clerk may seat: players allowed to stand who were not removed lately and are not the Dictator. */
	static List<Clerk.Member> pool(long now) {
		State s = Government.state();
		List<Clerk.Member> out = new ArrayList<>();
		for (UUID id : s.citizens.keySet()) {
			Long removed = s.removed.get(id);
			boolean barred = removed != null && now - removed < REMOVED_BAR_MS;
			if (!barred && !id.equals(s.dictator) && Citizens.canStand(id, now)) {
				out.add(new Clerk.Member(id, Citizens.playMs(id), Citizens.lastSeen(id)));
			}
		}
		return out;
	}

	private static Set<UUID> seated() {
		State s = Government.state();
		Set<UUID> out = new HashSet<>();
		for (UUID id : new UUID[] {s.chair, s.vice, s.judge}) {
			if (id != null) {
				out.add(id);
			}
		}
		return out;
	}

	/** Tallies one office and lets the clerk rank it. */
	private static Clerk.Race race(Office office, boolean countBallots, long now) {
		State s = Government.state();
		Map<UUID, Integer> votes = new HashMap<>();
		for (Map<Office, UUID> ballot : s.ballots.values()) {
			UUID choice = ballot.get(office);
			if (choice != null) {
				votes.merge(choice, 1, Integer::sum);
			}
		}
		List<Clerk.Entrant> entrants = new ArrayList<>();
		for (Candidate candidate : candidates(office)) {
			entrants.add(new Clerk.Entrant(candidate.id, votes.getOrDefault(candidate.id, 0), Citizens.playMs(candidate.id), candidate.filedAt, Citizens.lastSeen(candidate.id)));
		}
		return Clerk.run(entrants, countBallots, now);
	}

	private static OfficeResult report(Clerk.Race race) {
		OfficeResult result = new OfficeResult();
		for (Clerk.Entrant entrant : race.ranked()) {
			Tally tally = new Tally();
			tally.candidate = entrant.id();
			tally.votes = entrant.votes();
			result.tally.add(tally);
		}
		result.winner = race.winner();
		result.note = race.how().note;
		return result;
	}

	private static boolean present(@Nullable UUID id, long now) {
		return id != null && !Clerk.away(Citizens.lastSeen(id), now);
	}

	/**
	 * The count. Every office ends with a holder when anyone is able to hold it: the winner of the race, else the
	 * sitting holder, else the Vice Chair for the Chair, else the longest-played active citizen. Nothing waits on an admin.
	 */
	private static Result resolve(long at) {
		State s = Government.state();
		Result result = new Result();
		result.at = at;
		if (s.dictator != null) {
			Coup.endRule("the election has been held");
		}
		Impeachment.clear();
		UUID previousChair = s.chair;
		boolean wasActing = s.chairActing;
		boolean ballots = Clerk.ballotsCount(Citizens.eligibleVoters(at));
		List<Clerk.Member> pool = pool(at);

		Clerk.Race chairRace = race(Office.CHAIR, ballots, at);
		OfficeResult chair = report(chairRace);
		UUID chairWinner = chairRace.winner();
		if (chairWinner != null) {
			assign(Office.CHAIR, chairWinner);
			s.chairStreak = chairWinner.equals(previousChair) && !wasActing ? s.chairStreak + 1 : 1;
			UUID runnerUp = chairRace.runnerUp();
			if (runnerUp != null) {
				assign(Office.VICE_CHAIR, runnerUp);
			}
		} else {
			if (!candidates(Office.CHAIR).isEmpty()) {
				refundAll(Office.CHAIR);
			}
			chair.note = keepChair(at, pool);
		}
		result.offices.put(Office.CHAIR, chair);

		Clerk.Race judgeRace = race(Office.JUDGE, ballots, at);
		OfficeResult judge = report(judgeRace);
		if (judge.winner != null) {
			assign(Office.JUDGE, judge.winner);
		} else {
			if (!candidates(Office.JUDGE).isEmpty()) {
				refundAll(Office.JUDGE);
			}
			judge.note = keepJudge(at, pool);
		}
		result.offices.put(Office.JUDGE, judge);

		if (!present(s.vice, at)) {
			UUID vice = Clerk.appoint(pool, seated(), at);
			if (vice != null) {
				assign(Office.VICE_CHAIR, vice);
			}
		}
		s.chairActing = false;
		s.vacantSince.clear();
		s.result = result;
		Government.save();
		return result;
	}

	/** Nobody stood for Chair, or every candidate was away: carry on with the sitting Chair, else the Vice Chair, else the clerk picks. */
	private static String keepChair(long at, List<Clerk.Member> pool) {
		State s = Government.state();
		UUID other = Clerk.appoint(pool, s.chair == null ? Set.of() : Set.of(s.chair), at);
		// Two terms in a row is the limit for someone who stood, so the clerk prefers a fresh face when one exists.
		boolean termLimit = s.chairStreak >= 2 && other != null;
		if (present(s.chair, at) && !termLimit) {
			s.chairStreak++;
			return "Nobody stood. The sitting Chair serves another term.";
		}
		if (present(s.vice, at)) {
			s.chair = s.vice;
			s.vice = null;
			s.chairStreak = 1;
			return "Nobody stood. The Vice Chair takes the Chair.";
		}
		if (other != null) {
			assign(Office.CHAIR, other);
			s.chairStreak = 1;
			return "Nobody stood. The clerk appointed the longest-played active citizen.";
		}
		if (s.chair != null) {
			s.chairStreak++;
			return "Nobody stood and nobody else is eligible. The sitting Chair stays.";
		}
		return "Nobody stood and nobody is eligible yet. The Chair's seat stays empty and the Treasury runs on defaults.";
	}

	private static String keepJudge(long at, List<Clerk.Member> pool) {
		State s = Government.state();
		if (present(s.judge, at)) {
			return "Nobody stood. The sitting Judge stays.";
		}
		UUID pick = Clerk.appoint(pool, seated(), at);
		if (pick != null) {
			assign(Office.JUDGE, pick);
			return "Nobody stood. The clerk appointed the longest-played active citizen.";
		}
		return s.judge != null ? "Nobody stood and nobody else is eligible. The sitting Judge stays." : "Nobody stood and nobody is eligible yet. The Judge's seat stays empty.";
	}

	/** One office at a time: whoever takes a seat leaves any other they held. */
	static void assign(Office office, UUID id) {
		State s = Government.state();
		if (id.equals(s.chair)) {
			s.chair = null;
		}
		if (id.equals(s.vice)) {
			s.vice = null;
		}
		if (id.equals(s.judge)) {
			s.judge = null;
		}
		switch (office) {
			case CHAIR -> s.chair = id;
			case VICE_CHAIR -> s.vice = id;
			case JUDGE -> s.judge = id;
		}
		Government.save();
	}

	/** A voided election gives the filing fees back. */
	private static void refundAll(Office office) {
		for (Candidate candidate : candidates(office)) {
			Refund refund = new Refund();
			refund.player = candidate.id;
			refund.account = candidate.fundedBy == null ? null : "party:" + candidate.fundedBy;
			refund.amount = candidate.fee;
			Government.state().refunds.add(refund);
		}
	}

	/** Pays refunds that are due; one the Treasury cannot cover yet waits for the next call. */
	static void payRefunds() {
		Iterator<Refund> it = Government.state().refunds.iterator();
		while (it.hasNext()) {
			Refund refund = it.next();
			String note = "Filing fee refund, " + Citizens.name(refund.player);
			boolean paid = refund.account != null
				? Treasury.national().transferTo(Treasury.account(refund.account), refund.amount, Reason.POLITICS, note)
				: Treasury.national().payTo(refund.player, refund.amount, Reason.POLITICS, note);
			if (paid) {
				it.remove();
				Government.save();
			}
		}
	}
}
