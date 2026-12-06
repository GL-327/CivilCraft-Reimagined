package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Case;
import com.civilcraft.politics.State.Fine;
import com.civilcraft.politics.State.Report;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Reports, cases and the Judge's sentences. A case needs reports from two different players and ends in one
 * sentence: a fine, time in jail, exile from the Capitol, or dismissal. Every sentence has a fixed end time, so
 * logging out, a restart or the Judge leaving office can never keep anyone locked up.
 */
final class Court {
	static final long MAX_FINE = 50_000;
	static final int SENTENCES_PER_DAY = 3;
	static final int REPORTS_PER_DAY = 3;
	private static final long REPORT_LIFE_MS = 7 * DAY;

	private Court() {
	}

	/** Anyone eligible to vote may report another player for a server-rule matter. */
	static @Nullable String report(UUID reporter, UUID target, String reason, long now) {
		State s = Government.state();
		if (!Citizens.canVote(reporter, now)) {
			return "You need 2 hours of playtime and 3 days as a member to report.";
		}
		if (reporter.equals(target) || !Citizens.known(target)) {
			return "Pick another player to report.";
		}
		if (reason.isBlank()) {
			return "Say what the report is about.";
		}
		prune(now);
		int today = 0;
		for (Report report : s.reports) {
			if (report.reporter.equals(reporter)) {
				if (report.target.equals(target)) {
					return "You already reported " + Citizens.name(target) + ".";
				}
				if (now - report.time <= DAY) {
					today++;
				}
			}
		}
		if (today >= REPORTS_PER_DAY) {
			return "You can file " + REPORTS_PER_DAY + " reports a day.";
		}
		Report report = new Report();
		report.reporter = reporter;
		report.target = target;
		String clean = reason.replace('&', ' ').strip();
		report.reason = clean.length() > 80 ? clean.substring(0, 80) : clean;
		report.time = now;
		s.reports.add(report);
		Government.save();
		return null;
	}

	static void prune(long now) {
		if (Government.state().reports.removeIf(r -> now - r.time > REPORT_LIFE_MS)) {
			Government.save();
		}
	}

	private static List<Report> reportsOn(UUID target) {
		return Government.state().reports.stream().filter(r -> r.target.equals(target)).toList();
	}

	/** Players reported by at least two different people and not yet in a case. */
	static List<UUID> reported(long now) {
		prune(now);
		State s = Government.state();
		Set<UUID> targets = new LinkedHashSet<>();
		for (Report report : s.reports) {
			targets.add(report.target);
		}
		List<UUID> out = new ArrayList<>();
		for (UUID target : targets) {
			boolean inCase = s.cases.stream().anyMatch(c -> c.target.equals(target));
			if (!inCase && reportsOn(target).stream().map(r -> r.reporter).distinct().count() >= 2) {
				out.add(target);
			}
		}
		return out;
	}

	static @Nullable Case caseById(String id) {
		return Government.state().cases.stream().filter(c -> c.id.equals(id)).findFirst().orElse(null);
	}

	private static @Nullable String judgeProblem(UUID actor) {
		return Government.isJudge(actor) ? null : "Only the Judge holds court.";
	}

	static @Nullable String open(UUID judge, UUID target, long now) {
		String problem = judgeProblem(judge);
		if (problem != null) {
			return problem;
		}
		if (immunity(target) != null) {
			return immunity(target);
		}
		if (!reported(now).contains(target)) {
			return "A case needs reports from two different players.";
		}
		Case court = new Case();
		court.id = Government.newId();
		court.target = target;
		court.opened = now;
		for (Report report : reportsOn(target)) {
			court.reporters.add(report.reporter);
		}
		court.reasons = String.join("; ", reportsOn(target).stream().map(r -> r.reason).distinct().toList());
		Government.state().cases.add(court);
		Government.save();
		ActLog.announce(Citizens.name(judge) + " opened a case against " + Citizens.name(target) + ".");
		return null;
	}

	/** Officials answer to impeachment, not to the court. */
	private static @Nullable String immunity(UUID target) {
		String title = Government.title(target);
		if (title != null || Government.state().chair != null && Government.state().chair.equals(target)) {
			return "The " + (title == null ? "Chair" : title) + " answers to impeachment, not to the court.";
		}
		return null;
	}

	private static @Nullable String sentenceProblem(UUID judge, String caseId, long now) {
		String problem = judgeProblem(judge);
		if (problem != null) {
			return problem;
		}
		Case court = caseById(caseId);
		if (court == null) {
			return "That case is closed.";
		}
		if (immunity(court.target) != null) {
			return immunity(court.target);
		}
		State s = Government.state();
		s.sentenceTimes.removeIf(t -> now - t > DAY);
		if (s.sentenceTimes.size() >= SENTENCES_PER_DAY) {
			return "The court can pass " + SENTENCES_PER_DAY + " sentences a day.";
		}
		return null;
	}

	private static void close(Case court, long now) {
		State s = Government.state();
		s.cases.remove(court);
		s.sentenceTimes.add(now);
		s.reports.removeIf(r -> r.target.equals(court.target));
		Government.save();
	}

	/** A fine up to 50,000 to the Treasury, once per case. A purse that holds less pays what it has. */
	static @Nullable String fine(UUID judge, String caseId, long amount, long now) {
		String problem = sentenceProblem(judge, caseId, now);
		if (problem != null) {
			return problem;
		}
		if (amount <= 0 || amount > MAX_FINE) {
			return "A fine is between 1 and " + Txt.num(MAX_FINE) + " coins.";
		}
		Case court = caseById(caseId);
		long taken = Math.min(amount, Coins.purse(court.target));
		if (taken <= 0 || !Treasury.national().collectFrom(court.target, taken, Reason.POLITICS, "Fine, " + Citizens.name(court.target))) {
			return Citizens.name(court.target) + " has nothing in their purse to fine.";
		}
		Fine fine = new Fine();
		fine.id = court.id;
		fine.target = court.target;
		fine.amount = taken;
		fine.time = now;
		Government.state().fines.add(fine);
		close(court, now);
		ActLog.announce(Citizens.name(judge) + " fined " + Citizens.name(court.target) + " " + Txt.num(taken) + " coins.");
		return null;
	}

	static @Nullable String jail(UUID judge, String caseId, int minutes, long now) {
		String problem = sentenceProblem(judge, caseId, now);
		if (problem != null) {
			return problem;
		}
		State s = Government.state();
		if (s.jail == null) {
			return "No holding area has been set up at the Capitol.";
		}
		int max = Config.get().jailMaxMinutes;
		if (minutes < 1 || minutes > max) {
			return "Jail time is between 1 and " + max + " minutes.";
		}
		Case court = caseById(caseId);
		s.jailed.put(court.target, now + minutes * 60_000L);
		close(court, now);
		ActLog.announce(Citizens.name(judge) + " jailed " + Citizens.name(court.target) + " for " + minutes + " minutes.");
		return null;
	}

	static @Nullable String exile(UUID judge, String caseId, int hours, long now) {
		String problem = sentenceProblem(judge, caseId, now);
		if (problem != null) {
			return problem;
		}
		int max = Config.get().exileMaxHours;
		if (hours < 1 || hours > max) {
			return "Exile is between 1 and " + max + " hours.";
		}
		Case court = caseById(caseId);
		Government.state().exiled.put(court.target, now + hours * Government.HOUR);
		close(court, now);
		ActLog.announce(Citizens.name(judge) + " exiled " + Citizens.name(court.target) + " from the Capitol for " + hours + " hours.");
		return null;
	}

	static @Nullable String dismiss(UUID judge, String caseId) {
		String problem = judgeProblem(judge);
		Case court = caseById(caseId);
		if (problem != null || court == null) {
			return problem != null ? problem : "That case is closed.";
		}
		Government.state().cases.remove(court);
		Government.state().reports.removeIf(r -> r.target.equals(court.target));
		Government.save();
		ActLog.announce(Citizens.name(judge) + " dismissed the case against " + Citizens.name(court.target) + ".");
		return null;
	}

	/** Ends a jail or exile sentence early. */
	static @Nullable String pardon(UUID judge, UUID target) {
		String problem = judgeProblem(judge);
		if (problem != null) {
			return problem;
		}
		State s = Government.state();
		boolean freed = s.jailed.remove(target) != null;
		freed |= s.exiled.remove(target) != null;
		if (!freed) {
			return Citizens.name(target) + " is not serving a sentence.";
		}
		Government.save();
		ActLog.announce(Citizens.name(judge) + " pardoned " + Citizens.name(target) + ".");
		return null;
	}

	static long jailedUntil(UUID player) {
		return Government.state().jailed.getOrDefault(player, 0L);
	}

	static long exiledUntil(UUID player) {
		return Government.state().exiled.getOrDefault(player, 0L);
	}
}
