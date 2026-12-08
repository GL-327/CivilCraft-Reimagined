package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.ActivePerk;
import com.civilcraft.politics.State.Decision;
import com.civilcraft.stats.StatMap;
import com.civilcraft.core.text.Txt;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * National Perks: up to four switched on (five under a Dictator), paid from the Treasury at midnight. Features that
 * own the thing a perk changes ask here: {@link #isActive} and {@link #multiplier}.
 */
public final class Perks {
	static final long FESTIVAL_COST = 200_000;
	private static final int SLOTS = 4;
	private static final int DICTATOR_SLOTS = 5;

	/** What "midnight" means; tests pin it. */
	static ZoneId zone = ZoneId.systemDefault();

	private Perks() {
	}

	public static boolean isActive(Perk perk) {
		for (ActivePerk active : Government.state().perks) {
			if (active.perk == perk) {
				return true;
			}
		}
		return false;
	}

	/** The perk's factor while it is on (for example 0.85 for Slayer Subsidy), otherwise 1. */
	public static double multiplier(Perk perk) {
		return isActive(perk) ? perk.factor : 1;
	}

	/** XP multiplier for a skill from Militia Drills or the Scholars' Stipend, and Festival Day. */
	public static double xpMultiplier(boolean combat) {
		return multiplier(combat ? Perk.MILITIA_DRILLS : Perk.SCHOLARS_STIPEND) * (festivalActive() ? 1.10 : 1);
	}

	public static boolean festivalActive() {
		return Government.now() < Government.state().festivalUntil;
	}

	public static List<Perk> active() {
		List<Perk> out = new ArrayList<>();
		for (ActivePerk active : Government.state().perks) {
			out.add(active.perk);
		}
		return out;
	}

	/** Adds every active perk's stats to {@code out}. */
	static void addStats(StatMap out) {
		for (ActivePerk active : Government.state().perks) {
			out.addAll(active.perk.stats);
		}
	}

	static int capacity() {
		return Government.isDictatorship() ? DICTATOR_SLOTS : SLOTS;
	}

	private enum Role {
		DICTATOR, CHAIR, VICE
	}

	private static @Nullable Role role(UUID actor) {
		if (Government.isDictator(actor)) {
			return Role.DICTATOR;
		}
		if (Government.isChair(actor)) {
			return Role.CHAIR;
		}
		return Government.isViceChair(actor) ? Role.VICE : null;
	}

	private static boolean controls(Role role, ActivePerk entry) {
		return switch (role) {
			case DICTATOR -> true;
			case CHAIR -> !entry.viceSlot || Government.viceChair() == null;
			case VICE -> entry.viceSlot;
		};
	}

	/** Chair seats: all of them, less the Vice Chair's one while there is a Vice Chair. */
	private static int chairSeats() {
		return capacity() - (Government.viceChair() != null ? 1 : 0);
	}

	private static String cooldownProblem(Perk perk, long now) {
		Long changed = Government.state().perkChanged.get(perk.name());
		if (changed != null && now - changed < DAY) {
			return perk.label + " was switched lately. It can change again in " + Txt.time((DAY - (now - changed)) / 1000) + ".";
		}
		return null;
	}

	static @Nullable String activate(UUID actor, Perk perk, long now) {
		State s = Government.state();
		Role role = role(actor);
		if (role == null) {
			return "Only the Chair, the Vice Chair or the Dictator choose National Perks.";
		}
		if (isActive(perk)) {
			return perk.label + " is already active.";
		}
		String cooldown = cooldownProblem(perk, now);
		if (cooldown != null) {
			return cooldown;
		}
		if (Treasury.national().balance() < perk.upkeep) {
			return "The Treasury cannot cover " + Txt.num(perk.upkeep) + " a day.";
		}
		ActivePerk entry = new ActivePerk();
		entry.perk = perk;
		if (role == Role.VICE) {
			entry.viceSlot = true;
			ActivePerk replaced = s.perks.stream().filter(p -> p.viceSlot).findFirst().orElse(null);
			// A Chair who filled every slot before there was a Vice leaves no room. The Vice's own slot only swaps.
			if (replaced == null && s.perks.size() >= capacity()) {
				return "All " + capacity() + " perk slots are in use. The Chair has to switch one off first.";
			}
			if (replaced != null) {
				s.perks.remove(replaced);
				s.perkChanged.put(replaced.perk.name(), now);
			}
		} else {
			long mine = s.perks.stream().filter(p -> role == Role.DICTATOR || !p.viceSlot).count();
			int seats = role == Role.DICTATOR ? capacity() : chairSeats();
			if (mine >= seats || s.perks.size() >= capacity()) {
				return "All " + seats + " perk slots are in use. Switch one off first.";
			}
		}
		s.perks.add(entry);
		s.perkChanged.put(perk.name(), now);
		if (role == Role.CHAIR) {
			Decision decision = Decisions.add(Decision.Kind.PERK, actor, "Activated " + perk.label, now);
			decision.key = perk.name();
			decision.activated = true;
		}
		Government.save();
		ActLog.announce("Site program funded: " + perk.label + ".");
		return null;
	}

	static @Nullable String deactivate(UUID actor, Perk perk, long now) {
		State s = Government.state();
		Role role = role(actor);
		ActivePerk entry = s.perks.stream().filter(p -> p.perk == perk).findFirst().orElse(null);
		if (role == null || entry == null || !controls(role, entry)) {
			return "You cannot switch off " + perk.label + ".";
		}
		String cooldown = cooldownProblem(perk, now);
		if (cooldown != null) {
			return cooldown;
		}
		s.perks.remove(entry);
		s.perkChanged.put(perk.name(), now);
		if (role == Role.CHAIR) {
			Decision decision = Decisions.add(Decision.Kind.PERK, actor, "Switched off " + perk.label, now);
			decision.key = perk.name();
		}
		Government.save();
		ActLog.announce("Site program withdrawn: " + perk.label + ".");
		return null;
	}

	static void revert(Decision decision) {
		State s = Government.state();
		Perk perk = Perk.valueOf(decision.key);
		s.perks.removeIf(p -> p.perk == perk);
		s.perkChanged.remove(perk.name());
		if (!decision.activated && s.perks.size() < capacity()) {
			ActivePerk entry = new ActivePerk();
			entry.perk = perk;
			s.perks.add(entry);
		}
		Government.save();
	}

	/** One Festival Day per term: +10% skill XP for 24 hours. */
	static @Nullable String festival(UUID actor, long now) {
		State s = Government.state();
		if (!Government.isChair(actor)) {
			return "Only the Chair can call a Festival Day.";
		}
		if (s.festivalTerm == s.termStart && s.festivalTerm != 0) {
			return "Festival Day was already held this term.";
		}
		if (!Treasury.national().take(FESTIVAL_COST, Reason.UPKEEP, "Festival Day")) {
			return "The Treasury cannot cover " + Txt.num(FESTIVAL_COST) + ".";
		}
		s.festivalTerm = s.termStart;
		s.festivalUntil = now + DAY;
		Government.save();
		ActLog.announce("Festival Day authorised by " + Citizens.name(actor) + ". Skill XP +10% for 24 hours.");
		return null;
	}

	/** Pays the day's upkeep when midnight has passed since the last time; perks the Treasury cannot pay for switch off. */
	static void dailyUpkeep(long now) {
		State s = Government.state();
		long today = LocalDate.ofInstant(Instant.ofEpochMilli(now), zone).toEpochDay();
		if (s.lastUpkeepDay == 0) {
			s.lastUpkeepDay = today;
			Government.save();
			return;
		}
		if (today <= s.lastUpkeepDay) {
			return;
		}
		// After downtime the missed days are not billed: the nation was not running.
		s.lastUpkeepDay = today;
		Iterator<ActivePerk> it = s.perks.iterator();
		while (it.hasNext()) {
			Perk perk = it.next().perk;
			if (!Treasury.national().take(perk.upkeep, Reason.UPKEEP, perk.label + " upkeep")) {
				it.remove();
				ActLog.announce("Site program lapsed: " + perk.label + ". Budget insufficient.");
			}
		}
		Parties.dailyUpkeep();
		Government.save();
	}

	/** After a dictatorship ends the extra slot closes; the newest perks go first. */
	static void trim() {
		State s = Government.state();
		while (s.perks.size() > capacity()) {
			Perk dropped = s.perks.removeLast().perk;
			ActLog.announce("Site program closed: " + dropped.label + ". No slot remains.");
		}
		Government.save();
	}
}
