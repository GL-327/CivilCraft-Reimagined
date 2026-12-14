package com.civilcraft.politics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/** Everything the government remembers, saved as one file. Plain data; the rules live in the classes next to it. */
final class State {
	static final class Citizen {
		String name = "";
		long firstSeen;
		long playMs;
		long lastSeen;
	}

	static final class Candidate {
		UUID id;
		Office office;
		long fee;
		long filedAt;
		/** Party id when the party fund paid the fee; a voided election refunds it there. */
		@Nullable String fundedBy;
	}

	static final class Tally {
		UUID candidate;
		int votes;
	}

	static final class OfficeResult {
		List<Tally> tally = new ArrayList<>();
		@Nullable UUID winner;
		String note = "";
	}

	static final class Result {
		long at;
		Map<Office, OfficeResult> offices = new HashMap<>();
	}

	static final class Refund {
		UUID player;
		@Nullable String account;
		long amount;
	}

	static final class RateWindow {
		long start;
		int base;
	}

	static final class ActivePerk {
		Perk perk;
		boolean viceSlot;
	}

	static final class Decision {
		String id;
		Kind kind;
		UUID by;
		long time;
		String text;
		/** What reverting it needs: the old value for a tax, the account for a grant. */
		String key = "";
		long before;
		long windowStart;
		long amount;
		boolean activated;
		boolean vetoed;

		enum Kind {
			TAX, PERK, GRANT
		}
	}

	static final class Entry {
		long time;
		String text;
	}

	static final class Petition {
		Office office;
		UUID target;
		UUID opener;
		long opened;
		boolean byJudge;
		Set<UUID> signers = new LinkedHashSet<>();
	}

	static final class Poll {
		String id;
		Kind kind;
		/** The office holder being impeached, or the fined player. */
		UUID target;
		@Nullable Office office;
		/** The fine id for an appeal. */
		String subject = "";
		long start;
		long end;
		int needPct;
		int turnoutPct;
		Set<UUID> yes = new LinkedHashSet<>();
		Set<UUID> no = new LinkedHashSet<>();

		enum Kind {
			IMPEACH, APPEAL
		}
	}

	static final class Report {
		UUID reporter;
		UUID target;
		String reason;
		long time;
	}

	static final class Case {
		String id;
		UUID target;
		long opened;
		Set<UUID> reporters = new LinkedHashSet<>();
		String reasons = "";
	}

	static final class Fine {
		String id;
		UUID target;
		long amount;
		long time;
		boolean appealed;
	}

	static final class Attempt {
		UUID leader;
		Set<UUID> members = new LinkedHashSet<>();
		Set<UUID> defenders = new LinkedHashSet<>();
		boolean revolution;
		BlockPos seat;
		long start;
		long end;
		long heldMs;
		long lastTick;
	}

	static final class Party {
		String id;
		String name;
		int colour;
		UUID leader;
		Set<UUID> members = new LinkedHashSet<>();
		@Nullable PartyPerk perk;
		boolean perkActive;
		/** Term start in which the perk was last picked; a perk may be switched once per term. */
		long perkTerm;
		/** Since when the party has had fewer members than it needs; 0 when it has enough. */
		long belowSince;
	}

	// Citizens
	Map<UUID, Citizen> citizens = new HashMap<>();
	long lastCitizenTick;

	// Offices
	@Nullable UUID chair;
	@Nullable UUID vice;
	@Nullable UUID judge;
	/** True while the Vice Chair has taken over after the Chair was removed. */
	boolean chairActing;
	int chairStreak;
	Map<UUID, Long> removed = new HashMap<>();

	// Election cycle
	Phase phase = Phase.TERM;
	long phaseStart;
	long phaseEnd;
	long termStart;
	/** The phase start that already got its one catch-up extension after the server slept through its end. */
	long extendedFor;
	/** The phase the closing reminder was last sent for, as {@code PHASE@start}, so a restart never repeats it. */
	String reminded = "";
	/** When each empty office (by name) was first seen empty; the clerk fills it once the grace has passed. */
	Map<String, Long> vacantSince = new HashMap<>();
	List<Candidate> candidates = new ArrayList<>();
	Map<UUID, Map<Office, UUID>> ballots = new HashMap<>();
	@Nullable Result result;
	List<Refund> refunds = new ArrayList<>();

	// Powers
	Map<String, Integer> rates = new HashMap<>();
	Map<String, RateWindow> windows = new HashMap<>();
	int interestBp = Government.DEFAULT_INTEREST_BP;
	List<ActivePerk> perks = new ArrayList<>();
	Map<String, Long> perkChanged = new HashMap<>();
	long lastUpkeepDay;
	long festivalUntil;
	long festivalTerm;
	long vetoTerm;
	List<Decision> decisions = new ArrayList<>();
	Map<String, Long> grantWeek = new HashMap<>();
	List<Entry> record = new ArrayList<>();

	// Impeachment
	List<Petition> petitions = new ArrayList<>();
	List<Poll> polls = new ArrayList<>();
	Map<String, Long> impeachTerm = new HashMap<>();
	Map<UUID, Long> petitionCooldown = new HashMap<>();

	// Court
	List<Report> reports = new ArrayList<>();
	List<Case> cases = new ArrayList<>();
	List<Fine> fines = new ArrayList<>();
	List<Long> sentenceTimes = new ArrayList<>();
	Map<UUID, Long> jailed = new HashMap<>();
	Map<UUID, Long> exiled = new HashMap<>();
	@Nullable BlockPos jail;

	// Coup and dictatorship
	@Nullable Attempt coup;
	@Nullable UUID dictator;
	long dictatorSince;
	boolean dictatorCut;
	String plaque = "";
	long lastCoupAt;
	Map<UUID, Long> coupBan = new HashMap<>();

	// Parties
	List<Party> parties = new ArrayList<>();
	Map<UUID, Long> partyCooldown = new HashMap<>();
}
