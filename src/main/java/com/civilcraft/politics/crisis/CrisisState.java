package com.civilcraft.politics.crisis;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Everything the crisis engine remembers, saved as one file so a restart picks the running crisis up where it stood. */
public final class CrisisState {
	/** A Bandit Captain: where its road is, and whether it still lives. The mob itself only exists while its chunk is loaded. */
	public static final class Captain {
		public String name;
		/** The road it patrols runs from the Capitol to a settlement. */
		public int fromX;
		public int fromZ;
		public int toX;
		public int toZ;
		public boolean dead;
	}

	/** One hourly reading of the CBT share price. */
	public static final class Sample {
		public long time;
		public long price;
	}

	/** Number of the last incident opened; the System numbers them from 1. */
	public int incident;
	public @Nullable String active;
	public long startedAt;
	public long endsAt;
	/** The chosen response, or -1 while the Chair has not decided. */
	public int response = -1;
	public long decidedAt;
	/** True when the 24 hours ran out and "Do nothing" was applied for the Chair. */
	public boolean defaulted;
	/** Chair petitions need 10% more signatures until this time, after a crisis went unanswered. */
	public long unansweredUntil;
	public long lastStartedAt;
	/** Epoch day of the last daily roll. */
	public long lastRollDay;
	/** The Treasury at the last check, or -1 before the first. */
	public long lastTreasury = -1;
	public long cropPriceUntil;
	public List<Sample> cbt = new ArrayList<>();
	public List<Captain> captains = new ArrayList<>();
	/** Bounty coins paid to captain killers so far. */
	public long bountyPaid;
}
