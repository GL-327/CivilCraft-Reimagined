package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;
import static com.civilcraft.politics.Government.HOUR;

import com.civilcraft.core.config.Config;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Candidate;
import com.civilcraft.politics.State.OfficeResult;
import com.civilcraft.politics.State.Party;
import com.civilcraft.politics.State.Refund;
import com.civilcraft.politics.State.Result;
import com.civilcraft.politics.State.Tally;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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

	/** Brings the cycle up to date, one boundary at a time. */
	static List<Transition> advance(long now) {
		State s = Government.state();
		ensureStarted(now);
		List<Transition> done = new ArrayList<>();
		while (now >= s.phaseEnd) {
			done.add(transition(s.phaseEnd));
		}
		return done;
	}

	/** Admin stepping: moves forward through the phases, counting votes on the way, until {@code target} is current. */
	static List<Transition> stepTo(Phase target, long now) {
		State s = Government.state();
		ensureStarted(now);
		List<Transition> done = new ArrayList<>();
		while (s.phase != target) {
			done.add(transition(now));
		}
		return done;
	}

	private static void ensureStarted(long now) {
		State s = Government.state();
		if (s.phaseEnd == 0) {
			enter(Phase.TERM, now);
		}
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
				s.phaseEnd = at + Math.max(HOUR, config.electionCycleDays * DAY - nomination - voting);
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

	private static OfficeResult count(Office office) {
		State s = Government.state();
		Map<UUID, Integer> votes = new HashMap<>();
		List<Candidate> ranked = new ArrayList<>(candidates(office));
		for (Candidate candidate : ranked) {
			votes.put(candidate.id, 0);
		}
		for (Map<Office, UUID> ballot : s.ballots.values()) {
			UUID choice = ballot.get(office);
			if (choice != null) {
				votes.computeIfPresent(choice, (id, n) -> n + 1);
			}
		}
		// Ties go to whoever has played longer, then to whoever filed first.
		ranked.sort(Comparator.<Candidate>comparingInt(c -> -votes.get(c.id))
			.thenComparingLong(c -> -Citizens.playMs(c.id))
			.thenComparingLong(c -> c.filedAt));
		OfficeResult result = new OfficeResult();
		for (Candidate candidate : ranked) {
			Tally tally = new Tally();
			tally.candidate = candidate.id;
			tally.votes = votes.get(candidate.id);
			result.tally.add(tally);
		}
		return result;
	}

	private static int total(OfficeResult result) {
		return result.tally.stream().mapToInt(t -> t.votes).sum();
	}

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

		OfficeResult judge = count(Office.JUDGE);
		if (!judge.tally.isEmpty() && total(judge) > 0) {
			judge.winner = judge.tally.get(0).candidate;
			assign(Office.JUDGE, judge.winner);
			judge.note = "Elected.";
		} else {
			refundAll(Office.JUDGE);
			judge.note = judge.tally.isEmpty() ? "No candidates. The sitting Judge stays." : "No votes cast. The sitting Judge stays.";
		}
		result.offices.put(Office.JUDGE, judge);

		OfficeResult chair = count(Office.CHAIR);
		if (chair.tally.size() >= 2 && total(chair) > 0) {
			chair.winner = chair.tally.get(0).candidate;
			assign(Office.CHAIR, chair.winner);
			assign(Office.VICE_CHAIR, chair.tally.get(1).candidate);
			s.chairStreak = chair.winner.equals(previousChair) && !wasActing ? s.chairStreak + 1 : 1;
			chair.note = "Elected.";
		} else {
			refundAll(Office.CHAIR);
			if (s.chair != null) {
				s.chairStreak++;
				chair.note = "Fewer than two candidates. The sitting Chair serves another term.";
			} else if (s.vice != null) {
				s.chair = s.vice;
				s.vice = null;
				s.chairStreak = 1;
				chair.note = "Fewer than two candidates. The Vice Chair takes the Chair.";
			} else {
				chair.note = "Fewer than two candidates. The Chair's office stays empty and the Treasury runs on defaults.";
			}
		}
		result.offices.put(Office.CHAIR, chair);
		s.chairActing = false;
		s.result = result;
		Government.save();
		return result;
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
