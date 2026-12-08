package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Fine;
import com.civilcraft.politics.State.Petition;
import com.civilcraft.politics.State.Poll;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The 24 hour yes or no votes at the podium: impeachment and fine appeals. */
final class Polls {
	static final long LENGTH_MS = DAY;
	private static final int APPEAL_YES = 60;
	private static final int APPEAL_TURNOUT = 20;

	private Polls() {
	}

	static void startImpeachment(Petition petition, long now) {
		State s = Government.state();
		Poll poll = new Poll();
		poll.id = Government.newId();
		poll.kind = Poll.Kind.IMPEACH;
		poll.target = petition.target;
		poll.office = petition.office;
		poll.start = now;
		poll.end = now + LENGTH_MS;
		poll.needPct = Impeachment.yesPercent(petition.office);
		poll.turnoutPct = Impeachment.turnoutPercent(petition.office);
		s.polls.add(poll);
		Government.save();
		ActLog.announce("Staff petition against the " + petition.office.title + " accepted. Motion open at the podium for 24 hours.");
	}

	/** A fined player puts the fine to a public vote. Overturned fines are refunded. */
	static @Nullable String appeal(UUID player, String fineId, long now) {
		State s = Government.state();
		Fine fine = s.fines.stream().filter(f -> f.id.equals(fineId)).findFirst().orElse(null);
		if (fine == null || !fine.target.equals(player)) {
			return "That is not your fine.";
		}
		if (fine.appealed) {
			return "That fine was already appealed.";
		}
		if (now - fine.time > DAY) {
			return "Fines can only be appealed within 24 hours.";
		}
		fine.appealed = true;
		Poll poll = new Poll();
		poll.id = Government.newId();
		poll.kind = Poll.Kind.APPEAL;
		poll.target = player;
		poll.subject = fineId;
		poll.start = now;
		poll.end = now + LENGTH_MS;
		poll.needPct = APPEAL_YES;
		poll.turnoutPct = APPEAL_TURNOUT;
		s.polls.add(poll);
		Government.save();
		ActLog.announce("Appeal filed by " + Citizens.name(player) + ": fine of " + Txt.num(fine.amount) + ". Motion open for 24 hours.");
		return null;
	}

	static @Nullable Poll byId(String id) {
		return Government.state().polls.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
	}

	/** Records or changes a vote until the poll ends. */
	static @Nullable String vote(UUID voter, String pollId, boolean yes, long now) {
		Poll poll = byId(pollId);
		if (poll == null || now >= poll.end) {
			return "That vote is over.";
		}
		if (!Citizens.canVote(voter, now)) {
			return "You need 2 hours of playtime and 3 days as a member to vote.";
		}
		poll.yes.remove(voter);
		poll.no.remove(voter);
		(yes ? poll.yes : poll.no).add(voter);
		Government.save();
		return null;
	}

	static boolean passes(Poll poll, int active) {
		int cast = poll.yes.size() + poll.no.size();
		return cast > 0 && poll.yes.size() * 100L >= (long) poll.needPct * cast && cast * 100L >= (long) poll.turnoutPct * active;
	}

	static String describe(Poll poll) {
		return switch (poll.kind) {
			case IMPEACH -> "Impeach the " + poll.office.title + ", " + Citizens.name(poll.target);
			case APPEAL -> "Appeal of " + Citizens.name(poll.target) + "'s fine";
		};
	}

	/** Closes polls whose time is up and applies the outcome. */
	static void tick(long now) {
		State s = Government.state();
		List<Poll> over = s.polls.stream().filter(p -> now >= p.end).toList();
		for (Poll poll : over) {
			s.polls.remove(poll);
			int active = Citizens.activeCount(now);
			boolean passed = passes(poll, active);
			int cast = poll.yes.size() + poll.no.size();
			String figures = poll.yes.size() + " yes, " + poll.no.size() + " no, turnout " + Math.min(100, cast * 100 / active) + "%.";
			if (poll.kind == Poll.Kind.IMPEACH) {
				finishImpeachment(poll, passed, figures, now);
			} else {
				finishAppeal(poll, passed, figures);
			}
		}
		if (!over.isEmpty()) {
			Government.save();
		}
	}

	private static void finishImpeachment(Poll poll, boolean passed, String figures, long now) {
		UUID target = poll.target;
		State s = Government.state();
		boolean stillServing = target.equals(s.chair) || target.equals(s.vice) || target.equals(s.judge);
		if (!passed || !stillServing) {
			ActLog.announce("Staff motion against " + Citizens.name(target) + " failed. " + figures);
			return;
		}
		Impeachment.remove(target, now);
		ActLog.announce(poll.office.title + " removed by staff motion. The seat is vacant.");
		ActLog.log(figures);
	}

	private static void finishAppeal(Poll poll, boolean passed, String figures) {
		Fine fine = Government.state().fines.stream().filter(f -> f.id.equals(poll.subject)).findFirst().orElse(null);
		if (!passed || fine == null) {
			ActLog.announce("Appeal of " + Citizens.name(poll.target) + "'s fine failed. " + figures);
			return;
		}
		Treasury treasury = Treasury.national();
		long refund = Math.min(fine.amount, treasury.balance());
		boolean paid = refund > 0 && treasury.payTo(fine.target, refund, Reason.POLITICS, "Fine overturned on appeal");
		String name = Citizens.name(poll.target);
		// The notice says what the Treasury really paid: an empty or short Treasury cannot refund in full.
		if (!paid) {
			ActLog.announce("Fine overturned: " + name + ". The Treasury could not pay the refund. " + figures);
		} else if (refund < fine.amount) {
			ActLog.announce("Fine overturned: " + name + ". The Treasury could refund " + Txt.num(refund) + " of " + Txt.num(fine.amount) + " coins. " + figures);
		} else {
			ActLog.announce("Fine overturned and refunded: " + name + ". " + figures);
		}
	}
}
