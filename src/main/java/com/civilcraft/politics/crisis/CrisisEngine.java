package com.civilcraft.politics.crisis;

import com.civilcraft.world.season.Season;
import java.util.List;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/**
 * The rules of the crises with no game in them: what may start and when, the 24 hour decision window, and when a
 * crisis ends. All time is real milliseconds, passed in, so a restart changes nothing: the state holds the clock
 * readings and the engine reads them again.
 */
public final class CrisisEngine {
	public static final long HOUR = 60L * 60 * 1000;
	public static final long DAY = 24 * HOUR;
	/** A crisis can begin at most this long after the previous one began. */
	public static final long GAP = 4 * DAY;
	public static final long DECISION = DAY;
	/** How long after a crisis the Chair's unanswered-crisis penalty on petitions lasts. */
	public static final long UNANSWERED = 7 * DAY;
	private static final long BOUNTY = 20_000;
	private static final long BOUNTY_CAP = 300_000;
	private static final long SAMPLE_EVERY = HOUR;

	/** What the world looks like when the event triggers are checked. */
	public record World(int festeredInDay, int ambushesInDay, long treasury, long cbtPrice) {
	}

	public enum Step {
		NONE, DEFAULTED, ENDED
	}

	private static final List<CrisisType> DAILY_ORDER = List.of(CrisisType.BLIGHT, CrisisType.NIGHT_OF_THE_RESTLESS, CrisisType.HEATWAVE);

	private final CrisisState state;
	private final RandomGenerator random;
	/** The crisis that ended on the last {@link #tick} or {@link #end}, and the one that followed it, if any. */
	private @Nullable CrisisType ended;
	private @Nullable CrisisType followUp;

	public CrisisEngine(CrisisState state, RandomGenerator random) {
		this.state = state;
		this.random = random;
	}

	public CrisisState state() {
		return state;
	}

	public @Nullable CrisisType active() {
		return state.active == null ? null : CrisisType.byId(state.active);
	}

	public @Nullable CrisisType ended() {
		return ended;
	}

	public @Nullable CrisisType followUp() {
		return followUp;
	}

	public long remaining(long now) {
		return active() == null ? 0 : Math.max(0, state.endsAt - now);
	}

	public boolean undecided() {
		return active() != null && state.response < 0;
	}

	/** Milliseconds left for the Chair to choose; 0 once chosen or out of time. */
	public long decisionLeft(long now) {
		return undecided() ? Math.max(0, state.startedAt + DECISION - now) : 0;
	}

	/** The effects now in force, or null while no crisis runs. */
	public @Nullable Effects effects() {
		CrisisType type = active();
		return type == null ? null : Effects.of(type, state.response);
	}

	/** Chair petitions need 10% more signatures while a crisis is going unanswered and for a week after one was. */
	public boolean petitionBonus(long now) {
		return state.defaulted && active() != null || now < state.unansweredUntil;
	}

	/** Why no crisis may start right now, or null when one may. */
	public @Nullable String blocker(long now) {
		if (active() != null) {
			return "A crisis is already under way.";
		}
		if (state.lastStartedAt != 0 && now - state.lastStartedAt < GAP) {
			return "The last crisis began less than 4 days ago.";
		}
		return null;
	}

	/** Starts a crisis the rules allow; returns false when one is running or the gap has not passed. */
	public boolean start(CrisisType type, long now) {
		if (blocker(now) != null) {
			return false;
		}
		begin(type, now);
		return true;
	}

	/** Starts a crisis whatever the gap says (an admin, or a Night of the Restless after a Rift Surge); still never two at once. */
	public boolean force(CrisisType type, long now) {
		if (active() != null) {
			return false;
		}
		begin(type, now);
		return true;
	}

	private void begin(CrisisType type, long now) {
		state.active = type.id();
		state.startedAt = now;
		state.endsAt = now + type.hours * HOUR;
		state.lastStartedAt = now;
		state.response = -1;
		state.decidedAt = 0;
		state.defaulted = false;
		state.captains.clear();
		state.bountyPaid = 0;
	}

	/** Once per day, rolls the seasonal crises. Returns the one that began. */
	public @Nullable CrisisType rollDaily(long now, @Nullable Season season) {
		long today = now / DAY;
		if (today <= state.lastRollDay) {
			return null;
		}
		state.lastRollDay = today;
		if (blocker(now) != null) {
			return null;
		}
		for (CrisisType type : DAILY_ORDER) {
			if (random.nextDouble() < Triggers.daily(type, season)) {
				begin(type, now);
				return type;
			}
		}
		return null;
	}

	/** Starts the crisis the world's state calls for, if any and if one may begin. */
	public @Nullable CrisisType checkEvents(long now, World world) {
		boolean treasuryDropped = Triggers.treasuryDropped(state.lastTreasury, world.treasury());
		state.lastTreasury = world.treasury();
		if (blocker(now) != null) {
			return null;
		}
		CrisisType type = null;
		if (Triggers.riftSurge(world.festeredInDay())) {
			type = CrisisType.RIFT_SURGE;
		} else if (treasuryDropped || Triggers.cbtFell(state.cbt, now, world.cbtPrice())) {
			type = CrisisType.MARKET_PANIC;
		} else if (Triggers.banditKings(world.ambushesInDay())) {
			type = CrisisType.BANDIT_KINGS;
		}
		if (type != null) {
			begin(type, now);
		}
		return type;
	}

	/** Keeps an hourly price reading, newest last, and drops the ones older than the 3 day window. */
	public void sampleCbt(long now, long price) {
		// No reading, as when the market is not up yet, is not a price of nothing.
		if (price <= 0) {
			return;
		}
		List<CrisisState.Sample> samples = state.cbt;
		if (samples.isEmpty() || now - samples.getLast().time >= SAMPLE_EVERY) {
			CrisisState.Sample sample = new CrisisState.Sample();
			sample.time = now;
			sample.price = price;
			samples.add(sample);
		}
		samples.removeIf(sample -> now - sample.time > Triggers.CBT_WINDOW + SAMPLE_EVERY);
	}

	/** Coins the Treasury pays a captain's killer: 20,000, until the Bounty Board's 300,000 total (its own cost included) is reached. */
	public static long bounty(long paidSoFar) {
		long upfront = CrisisType.BANDIT_KINGS.responses.getFirst().cost();
		return Math.max(0, Math.min(BOUNTY, BOUNTY_CAP - upfront - paidSoFar));
	}

	/** Why response {@code index} cannot be chosen now, or null. */
	public @Nullable String responseProblem(int index, long now) {
		CrisisType type = active();
		if (type == null) {
			return "No crisis is under way.";
		}
		if (state.response >= 0) {
			return "A response was already chosen.";
		}
		if (now >= state.startedAt + DECISION) {
			return "The 24 hours to choose have passed.";
		}
		if (index < 0 || index >= type.responses.size()) {
			return "There is no such response.";
		}
		return null;
	}

	/** Records the choice; the caller has checked {@link #responseProblem} and taken the payment. */
	public Effects choose(int index, long now) {
		CrisisType type = active();
		state.response = index;
		state.decidedAt = now;
		Effects effects = Effects.of(type, index);
		if (effects.endsAfterHours > 0) {
			state.endsAt = Math.min(state.endsAt, now + effects.endsAfterHours * HOUR);
		}
		if (effects.cropPrice > 0) {
			state.cropPriceUntil = now + 2 * DAY;
		}
		return effects;
	}

	/** Advances the clock: applies "Do nothing" when the decision window closes, ends the crisis when its time is up. */
	public Step tick(long now) {
		CrisisType type = active();
		if (type == null) {
			return Step.NONE;
		}
		if (state.response < 0 && now >= state.startedAt + DECISION) {
			choose(type.doNothing(), now);
			state.defaulted = true;
			return Step.DEFAULTED;
		}
		if (now >= state.endsAt) {
			end(now);
			return Step.ENDED;
		}
		return Step.NONE;
	}

	/** Ends the running crisis now. A Rift Surge has an even chance to leave a Night of the Restless behind it. */
	public void end(long now) {
		CrisisType type = active();
		ended = type;
		followUp = null;
		if (type == null) {
			return;
		}
		if (state.defaulted) {
			state.unansweredUntil = now + UNANSWERED;
		}
		state.active = null;
		state.response = -1;
		if (type == CrisisType.RIFT_SURGE && random.nextDouble() < Triggers.NIGHT_AFTER_SURGE) {
			force(CrisisType.NIGHT_OF_THE_RESTLESS, now);
			followUp = CrisisType.NIGHT_OF_THE_RESTLESS;
		}
	}
}
