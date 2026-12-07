package com.civilcraft.politics;

import com.civilcraft.core.data.JsonStore;
import java.util.UUID;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import org.jspecify.annotations.Nullable;

/** Who holds which office right now. The rest of the mod asks here; the rules that change it live in the classes beside it. */
public final class Government {
	public static final long HOUR = 60L * 60 * 1000;
	public static final long DAY = 24 * HOUR;
	static final int DEFAULT_INTEREST_BP = 50;
	static final int MAX_INTEREST_BP = 150;
	/** The Chair is covered by the Vice Chair once they have been offline this long. */
	static final long ABSENT_MS = 72 * HOUR;

	static final JsonStore<State> STORE = JsonStore.open("politics.json", State.class, State::new);

	/** Replaced in tests. */
	static LongSupplier clock = System::currentTimeMillis;

	private static IntSupplier petitionBonus = () -> 0;

	private Government() {
	}

	/** Extra percent of active players a petition against the Chair needs; the crises raise it while one goes unanswered. */
	public static void setPetitionBonus(IntSupplier percent) {
		petitionBonus = percent;
	}

	static int petitionBonus() {
		return petitionBonus.getAsInt();
	}

	/** The name the public record uses for a citizen. */
	public static String nameOf(UUID player) {
		return Citizens.name(player);
	}

	static State state() {
		return STORE.get();
	}

	static long now() {
		return clock.getAsLong();
	}

	/** Offline for 72 hours counts from the later of their last visit and the moment they took the seat. */
	static boolean absent(UUID player, long tookOffice) {
		return now() - Math.max(tookOffice, now() - Citizens.offlineFor(player, now())) >= ABSENT_MS;
	}

	/** A short unique id for things that are listed and picked from menus. */
	static String newId() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	static void save() {
		STORE.markDirty();
	}

	/** The person doing the Chair's job: the Chair, or the Vice Chair while the Chair is away. Nobody under a dictator. */
	public static @Nullable UUID chair() {
		State s = state();
		if (s.dictator != null || s.chair == null) {
			return null;
		}
		if (s.vice != null && absent(s.chair, s.termStart)) {
			return s.vice;
		}
		return s.chair;
	}

	public static @Nullable UUID viceChair() {
		State s = state();
		return s.dictator != null || s.vice == null || s.vice.equals(chair()) ? null : s.vice;
	}

	public static @Nullable UUID judge() {
		State s = state();
		return s.dictator != null ? null : s.judge;
	}

	public static @Nullable UUID dictator() {
		return state().dictator;
	}

	/** Whoever sets the taxes: the dictator, else the Chair. */
	public static @Nullable UUID ruler() {
		UUID dictator = dictator();
		return dictator != null ? dictator : chair();
	}

	public static @Nullable UUID holder(Office office) {
		return switch (office) {
			case CHAIR -> chair();
			case VICE_CHAIR -> viceChair();
			case JUDGE -> judge();
		};
	}

	public static boolean isChair(UUID player) {
		return player.equals(chair());
	}

	public static boolean isViceChair(UUID player) {
		return player.equals(viceChair());
	}

	public static boolean isJudge(UUID player) {
		return player.equals(judge());
	}

	public static boolean isDictator(UUID player) {
		return player.equals(dictator());
	}

	/** "Chair", "Vice Chair", "Judge", "Dictator", or null for everyone else. */
	public static @Nullable String title(UUID player) {
		if (isDictator(player)) {
			return "Dictator";
		}
		for (Office office : Office.values()) {
			if (player.equals(holder(office))) {
				return office.title;
			}
		}
		return null;
	}

	/** Weekly rate as a fraction, 0.005 for 0.5%. The Bank pays a seventh of it each day. */
	public static double bankInterestRate() {
		return (state().chair == null && state().dictator == null ? DEFAULT_INTEREST_BP : state().interestBp) / 10_000.0;
	}

	public static Phase phase() {
		return state().phase;
	}

	public static boolean electionRunning() {
		return state().phase != Phase.TERM;
	}

	/** True while a dictator rules. */
	public static boolean isDictatorship() {
		return state().dictator != null;
	}
}
