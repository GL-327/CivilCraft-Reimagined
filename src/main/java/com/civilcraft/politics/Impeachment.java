package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.politics.State.Petition;
import com.civilcraft.politics.State.Poll;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Removing an office holder: a petition gathers signatures, then a 24 hour vote decides. */
final class Impeachment {
	private Impeachment() {
	}

	static int signaturePercent(Office office) {
		return office == Office.JUDGE ? 25 : office == Office.CHAIR ? 30 + Government.petitionBonus() : 30;
	}

	static int yesPercent(Office office) {
		return office == Office.JUDGE ? 55 : 60;
	}

	static int turnoutPercent(Office office) {
		return office == Office.JUDGE ? 35 : 40;
	}

	static @Nullable Petition petition(Office office) {
		return Government.state().petitions.stream().filter(p -> p.office == office).findFirst().orElse(null);
	}

	static @Nullable Poll poll(Office office) {
		return Government.state().polls.stream().filter(p -> p.office == office).findFirst().orElse(null);
	}

	/** Signatures of active players needed to put the office to a vote. */
	static int needed(Office office, long now) {
		return ceilPercent(signaturePercent(office), Citizens.activeCount(now));
	}

	/** Real signatures plus the 10% a Judge's petition starts with. */
	static int count(Petition petition, long now) {
		int boost = petition.byJudge ? ceilPercent(10, Citizens.activeCount(now)) : 0;
		return petition.signers.size() + boost;
	}

	private static int ceilPercent(int percent, int of) {
		return (percent * of + 99) / 100;
	}

	/** Opens a petition against whoever holds the office. It costs coins and signs for the opener. */
	static @Nullable String open(UUID opener, Office office, long now) {
		State s = Government.state();
		if (s.dictator != null) {
			return "Nobody can be impeached while a Dictator rules.";
		}
		UUID target = Government.holder(office);
		if (target == null) {
			return "Nobody holds that office.";
		}
		if (!Citizens.canVote(opener, now)) {
			return "You need 2 hours of playtime and 3 days as a member to petition.";
		}
		if (target.equals(opener)) {
			return "You cannot petition against yourself.";
		}
		if (petition(office) != null || poll(office) != null) {
			return "An impeachment of the " + office.title + " is already under way.";
		}
		Long term = s.impeachTerm.get(office.name());
		if (term != null && term == s.termStart) {
			return "The " + office.title + " already faced a vote this term.";
		}
		Long cooldown = s.petitionCooldown.get(target);
		if (cooldown != null && cooldown > now) {
			return Citizens.name(target) + " was petitioned lately. Wait " + Txt.time((cooldown - now) / 1000) + ".";
		}
		long cost = Config.get().impeachPetitionCost;
		if (!Coins.take(opener, cost, Reason.UPKEEP, "Impeachment petition")) {
			return "A petition costs " + Txt.num(cost) + " coins.";
		}
		Petition petition = new Petition();
		petition.office = office;
		petition.target = target;
		petition.opener = opener;
		petition.opened = now;
		petition.byJudge = Government.isJudge(opener) && office != Office.JUDGE;
		petition.signers.add(opener);
		s.petitions.add(petition);
		s.petitionCooldown.put(target, now + Config.get().impeachCooldownDays * DAY);
		Government.save();
		ActLog.announce("Staff petition filed against the " + office.title + ", " + Citizens.name(target) + ". Opened by " + Citizens.name(opener) + ".");
		checkThreshold(petition, now);
		return null;
	}

	static @Nullable String sign(UUID signer, Office office, long now) {
		Petition petition = petition(office);
		if (petition == null) {
			return "There is no petition against the " + office.title + ".";
		}
		if (!Citizens.canVote(signer, now)) {
			return "You need 2 hours of playtime and 3 days as a member to sign.";
		}
		if (!petition.signers.add(signer)) {
			return "You have already signed.";
		}
		Government.save();
		checkThreshold(petition, now);
		return null;
	}

	/** Two real signatures at least, so a Judge's head start never puts a vote up alone. */
	private static void checkThreshold(Petition petition, long now) {
		if (petition.signers.size() >= 2 && count(petition, now) >= needed(petition.office, now)) {
			State s = Government.state();
			s.petitions.remove(petition);
			s.impeachTerm.put(petition.office.name(), s.termStart);
			Polls.startImpeachment(petition, now);
		}
	}

	/** Petitions that gathered too few signatures in time lapse. */
	static void expire(long now) {
		long limit = Config.get().impeachPetitionDays * DAY;
		List<Petition> expired = Government.state().petitions.stream().filter(p -> now - p.opened >= limit).toList();
		for (Petition petition : expired) {
			Government.state().petitions.remove(petition);
			ActLog.announce("Staff petition against the " + petition.office.title + " lapsed.");
		}
		if (!expired.isEmpty()) {
			Government.save();
		}
	}

	/** An election or a coup settles who rules, so any open petition or vote is dropped. */
	static void clear() {
		State s = Government.state();
		s.petitions.clear();
		s.polls.removeIf(p -> p.kind == Poll.Kind.IMPEACH);
		Government.save();
	}

	/** Takes the person out of whichever office they hold and bars them from standing for 30 days. */
	static void remove(UUID target, long now) {
		Government.state().removed.put(target, now);
		vacate(target);
	}

	/** Empties the seat without a bar. A removed Chair is replaced by the Vice Chair until the term ends. */
	static void vacate(UUID target) {
		State s = Government.state();
		if (target.equals(s.chair)) {
			s.chair = s.vice;
			s.vice = null;
			s.chairActing = s.chair != null;
			s.chairStreak = 0;
		} else if (target.equals(s.vice)) {
			s.vice = null;
		} else if (target.equals(s.judge)) {
			s.judge = null;
		}
		Government.save();
	}
}
