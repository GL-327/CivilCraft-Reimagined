package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Attempt;
import com.civilcraft.politics.State.Party;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/** Seizing the monument and ruling afterwards. A counter-coup against a Dictator is a Revolution: dearer, with a larger party. */
final class Coup {
	enum Outcome {
		ONGOING, SUCCESS, FAILURE
	}

	static final long COUP_FEE = 1_000_000;
	static final long REVOLUTION_FEE = 500_000;
	static final int COUP_PARTY = 4;
	static final int REVOLUTION_PARTY = 6;
	static final long WINDOW_MS = 30 * 60 * 1000L;
	static final long HOLD_MS = 10 * 60 * 1000L;
	private static final long QUIET_AFTER_TERM_START_MS = 7 * DAY;
	private static final long QUIET_AFTER_ATTEMPT_MS = 7 * DAY;
	private static final long FAILED_LEADER_BAN_MS = 14 * DAY;
	/** A tick after a stall must not credit the pause as time held. */
	private static final long MAX_STEP_MS = 5_000;
	private static final int PLAQUE_LENGTH = 40;

	private Coup() {
	}

	static boolean isRevolution() {
		return Government.state().dictator != null;
	}

	static long fee() {
		return isRevolution() ? REVOLUTION_FEE : COUP_FEE;
	}

	static int partySize() {
		return isRevolution() ? REVOLUTION_PARTY : COUP_PARTY;
	}

	static @Nullable Attempt current() {
		return Government.state().coup;
	}

	/** Why this party cannot start a coup now. {@code members} includes the leader. Where they stand is checked by the caller. */
	static @Nullable String canStart(UUID leader, Collection<UUID> members, long now) {
		State s = Government.state();
		if (s.coup != null) {
			return "A coup is already under way.";
		}
		if (s.phase != Phase.TERM) {
			return "Nobody may seize the Capitol during an election.";
		}
		if (s.phaseEnd - now < WINDOW_MS) {
			return "Nominations open too soon for the attempt to finish.";
		}
		if (now - s.termStart < QUIET_AFTER_TERM_START_MS) {
			return "A new term is protected for 7 days.";
		}
		if (s.lastCoupAt != 0 && now - s.lastCoupAt < QUIET_AFTER_ATTEMPT_MS) {
			return "The last attempt was too recent. Wait " + Txt.time((QUIET_AFTER_ATTEMPT_MS - (now - s.lastCoupAt)) / 1000) + ".";
		}
		Long ban = s.coupBan.get(leader);
		if (ban != null && ban > now) {
			return "You cannot lead another coup for " + Txt.time((ban - now) / 1000) + ".";
		}
		if (leader.equals(s.dictator)) {
			return "You already rule.";
		}
		if (!members.contains(leader) || members.size() < partySize()) {
			return "The " + (isRevolution() ? "Revolution" : "coup") + " needs at least " + partySize() + " players, including you.";
		}
		return null;
	}

	/** Pays the fee (a sink) from the leader, or from their party fund, and starts the attempt. */
	static @Nullable String start(UUID leader, Collection<UUID> members, BlockPos seat, boolean fromPartyFund, long now) {
		String problem = canStart(leader, members, now);
		if (problem != null) {
			return problem;
		}
		long fee = fee();
		String note = (isRevolution() ? "Revolution" : "Coup") + " led by " + Citizens.name(leader);
		Party party = Parties.of(leader);
		boolean paid = fromPartyFund && party != null
			? Parties.fund(party).take(fee, Reason.UPKEEP, note)
			: Coins.take(leader, fee, Reason.UPKEEP, note);
		if (!paid) {
			return (fromPartyFund ? "The party fund" : "You") + " cannot cover " + Txt.num(fee) + " coins.";
		}
		State s = Government.state();
		Attempt attempt = new Attempt();
		attempt.leader = leader;
		attempt.members.addAll(members);
		attempt.revolution = isRevolution();
		attempt.seat = seat.immutable();
		attempt.start = now;
		attempt.end = now + WINDOW_MS;
		attempt.lastTick = now;
		s.coup = attempt;
		Government.save();
		ActLog.announce(Citizens.name(leader) + " is seizing the Capitol with " + members.size() + " followers. " + (attempt.revolution ? "A Revolution against the Dictator has begun." : "A coup has begun."));
		return null;
	}

	/** A player outside the coup joins the defence by right-clicking the monument. */
	static @Nullable String defend(UUID player) {
		Attempt attempt = current();
		if (attempt == null) {
			return "There is nothing to defend.";
		}
		if (attempt.members.contains(player)) {
			return "You are part of the coup.";
		}
		if (attempt.defenders.add(player)) {
			Government.save();
		}
		return null;
	}

	/**
	 * Once a second. Time counts toward the hold while at least two conspirators stand in the hold zone and no defender
	 * does. The coup succeeds when enough has been held, and fails when the window closes first.
	 */
	static Outcome tick(long now, int membersInside, int defendersInside) {
		State s = Government.state();
		Attempt attempt = s.coup;
		if (attempt == null) {
			return Outcome.ONGOING;
		}
		long step = Math.clamp(now - attempt.lastTick, 0, MAX_STEP_MS);
		attempt.lastTick = now;
		if (membersInside >= 2 && defendersInside == 0) {
			attempt.heldMs += step;
		}
		Government.save();
		if (attempt.heldMs >= HOLD_MS) {
			succeed(attempt, now);
			return Outcome.SUCCESS;
		}
		if (now >= attempt.end) {
			fail(attempt, now);
			return Outcome.FAILURE;
		}
		return Outcome.ONGOING;
	}

	private static void succeed(Attempt attempt, long now) {
		State s = Government.state();
		s.coup = null;
		s.dictator = attempt.leader;
		s.dictatorSince = now;
		s.dictatorCut = false;
		s.plaque = "";
		s.lastCoupAt = now;
		Impeachment.clear();
		Government.save();
		ActLog.announce(Citizens.name(attempt.leader) + " holds the Capitol and is now Dictator. The Chair, Vice Chair and Judge are suspended.");
	}

	private static void fail(Attempt attempt, long now) {
		State s = Government.state();
		s.coup = null;
		s.lastCoupAt = now;
		s.coupBan.put(attempt.leader, now + FAILED_LEADER_BAN_MS);
		Government.save();
		ActLog.announce("The " + (attempt.revolution ? "Revolution" : "coup") + " led by " + Citizens.name(attempt.leader) + " has failed.");
	}

	/** The suspended officials return unless an election has replaced them. */
	static void endRule(String why) {
		State s = Government.state();
		if (s.dictator == null) {
			return;
		}
		UUID dictator = s.dictator;
		s.dictator = null;
		s.plaque = "";
		Government.save();
		Perks.trim();
		ActLog.announce("The dictatorship of " + Citizens.name(dictator) + " has ended: " + why + ".");
	}

	static void checkDictator(long now) {
		UUID dictator = Government.state().dictator;
		if (dictator != null && Government.absent(dictator, Government.state().dictatorSince)) {
			endRule("they were away for 72 hours, so the suspended officials return");
		}
	}

	/** Once per dictatorship: a tenth of the Treasury into the Dictator's purse. */
	static @Nullable String takeCut(UUID actor) {
		State s = Government.state();
		if (!actor.equals(s.dictator)) {
			return "Only the Dictator can do that.";
		}
		if (s.dictatorCut) {
			return "You have already taken your share.";
		}
		long share = Treasury.national().balance() / 10;
		if (share <= 0 || !Treasury.national().payTo(actor, share, Reason.POLITICS, "Dictator's share")) {
			return "The Treasury is empty.";
		}
		s.dictatorCut = true;
		Government.save();
		ActLog.announce("The Dictator took " + Txt.num(share) + " coins from the Treasury.");
		return null;
	}

	static @Nullable String rename(UUID actor, String text) {
		State s = Government.state();
		if (!actor.equals(s.dictator)) {
			return "Only the Dictator can do that.";
		}
		String clean = text.strip();
		if (clean.isEmpty() || clean.length() > PLAQUE_LENGTH) {
			return "A plaque holds 1 to " + PLAQUE_LENGTH + " characters.";
		}
		s.plaque = clean;
		Government.save();
		ActLog.announce("The monument plaque now reads \"" + clean + "\".");
		return null;
	}
}
