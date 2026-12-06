package com.civilcraft.economy;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.data.JsonStore;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Record of every coin movement. Entries stay in memory for menus and queries, go to a daily file
 * under {@code <world>/civilcraft/ledger/}, and feed running totals that other systems read as signals.
 */
public final class Ledger {
	/** One side of a movement: a player's UUID, {@code treasury:<id>}, or {@link #WORLD} for coins created or destroyed. */
	public record Entry(long time, String from, String to, long amount, Reason reason, String note) {
	}

	static class Day {
		Map<String, Long> created = new HashMap<>();
		Map<String, Long> destroyed = new HashMap<>();
	}

	static class State {
		long supply;
		Map<String, Day> days = new TreeMap<>();
	}

	public static final String WORLD = "world";

	private static final int KEEP_ENTRIES = 5000;
	// One day more than the longest window anyone asks for, so "last 7 days" is always complete.
	private static final int KEEP_DAYS = 8;

	// The shared Gson pretty-prints, which would spread one entry over many lines of the log.
	private static final Gson LINES = new GsonBuilder().disableHtmlEscaping().create();
	private static final JsonStore<State> STORE = JsonStore.open("ledger.json", State.class, State::new);
	private static final Deque<Entry> RECENT = new ArrayDeque<>();
	private static final List<Entry> UNWRITTEN = new ArrayList<>();
	private static Path logDirectory;
	static LongSupplier clock = System::currentTimeMillis;

	private Ledger() {
	}

	/** Called once the stores are loaded, with {@code <world>/civilcraft}. Reloads recent history from the log files. */
	public static void start(Path root) {
		logDirectory = root.resolve("ledger");
		RECENT.clear();
		UNWRITTEN.clear();
		loadRecent();
	}

	public static void stop() {
		flush();
		logDirectory = null;
		RECENT.clear();
	}

	/** Every coin in purses, banks and treasuries. */
	public static long supply() {
		return STORE.get().supply;
	}

	/** Coins that entered the economy for this reason over the last {@code days} days, today included. */
	public static long created(Reason reason, int days) {
		return total(reason, days, true);
	}

	public static long destroyed(Reason reason, int days) {
		return total(reason, days, false);
	}

	/** Newest first. A player's entries are those where they paid or were paid. */
	public static List<Entry> recent(UUID player, int n) {
		String id = player.toString();
		return recent(n, entry -> entry.from.equals(id) || entry.to.equals(id));
	}

	public static List<Entry> recent(String account, int n) {
		return recent(n, entry -> entry.from.equals(account) || entry.to.equals(account));
	}

	public static List<Entry> recent(int n) {
		return recent(n, entry -> true);
	}

	/** Called by {@link Coins} and {@link Treasury} after they have changed balances. */
	static void record(String from, String to, long amount, Reason reason, String note) {
		long now = clock.getAsLong();
		Entry entry = new Entry(now, from, to, amount, reason, note == null ? "" : note);
		RECENT.addFirst(entry);
		if (RECENT.size() > KEEP_ENTRIES) {
			RECENT.removeLast();
		}
		UNWRITTEN.add(entry);

		State state = STORE.get();
		if (from.equals(WORLD)) {
			state.supply += amount;
			day(state, now).created.merge(reason.name(), amount, Long::sum);
		} else if (to.equals(WORLD)) {
			state.supply -= amount;
			day(state, now).destroyed.merge(reason.name(), amount, Long::sum);
		}
		STORE.markDirty();
	}

	/** Replaces the running supply with the real sum of all accounts, if they ever disagree. */
	static void resync(long actual) {
		State state = STORE.get();
		if (state.supply != actual) {
			CivilCraft.LOGGER.error("Money supply was {} but accounts add up to {}; using the accounts", state.supply, actual);
			state.supply = actual;
			STORE.markDirty();
		}
	}

	static void flush() {
		if (UNWRITTEN.isEmpty() || logDirectory == null) {
			UNWRITTEN.clear();
			return;
		}
		try {
			Files.createDirectories(logDirectory);
			Map<LocalDate, StringBuilder> perDay = new TreeMap<>();
			for (Entry entry : UNWRITTEN) {
				perDay.computeIfAbsent(dateOf(entry.time), d -> new StringBuilder()).append(LINES.toJson(entry)).append('\n');
			}
			for (Map.Entry<LocalDate, StringBuilder> day : perDay.entrySet()) {
				Files.writeString(logDirectory.resolve(day.getKey() + ".log"), day.getValue(), StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			}
			UNWRITTEN.clear();
		} catch (IOException e) {
			// Kept for the next attempt so nothing is lost from the log.
			CivilCraft.LOGGER.error("Could not write the ledger log", e);
		}
	}

	static void checkAmount(long amount) {
		if (amount < 0) {
			throw new IllegalArgumentException("Negative amount: " + amount);
		}
	}

	static void checkReason(Reason reason, Reason.Kind wanted) {
		if (!reason.allows(wanted)) {
			throw new IllegalArgumentException(reason + " is a " + reason.kind + " reason, not a " + wanted);
		}
	}

	private static List<Entry> recent(int n, Predicate<Entry> match) {
		List<Entry> found = new ArrayList<>();
		for (Entry entry : RECENT) {
			if (found.size() >= n) {
				break;
			}
			if (match.test(entry)) {
				found.add(entry);
			}
		}
		return found;
	}

	private static long total(Reason reason, int days, boolean created) {
		LocalDate today = dateOf(clock.getAsLong());
		long sum = 0;
		for (int i = 0; i < days; i++) {
			Day day = STORE.get().days.get(today.minusDays(i).toString());
			if (day != null) {
				sum += (created ? day.created : day.destroyed).getOrDefault(reason.name(), 0L);
			}
		}
		return sum;
	}

	private static Day day(State state, long now) {
		LocalDate today = dateOf(now);
		Day day = state.days.get(today.toString());
		if (day == null) {
			day = new Day();
			state.days.put(today.toString(), day);
			state.days.keySet().removeIf(key -> LocalDate.parse(key).isBefore(today.minusDays(KEEP_DAYS - 1)));
		}
		return day;
	}

	private static LocalDate dateOf(long millis) {
		return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
	}

	private static void loadRecent() {
		if (!Files.isDirectory(logDirectory)) {
			return;
		}
		List<Path> files;
		try (Stream<Path> stream = Files.list(logDirectory)) {
			files = new ArrayList<>(stream.filter(p -> p.getFileName().toString().endsWith(".log")).toList());
		} catch (IOException e) {
			CivilCraft.LOGGER.error("Could not list the ledger logs", e);
			return;
		}
		files.sort(Comparator.reverseOrder());
		for (Path file : files) {
			if (RECENT.size() >= KEEP_ENTRIES) {
				return;
			}
			try {
				List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
				Collections.reverse(lines);
				for (String line : lines) {
					if (RECENT.size() >= KEEP_ENTRIES) {
						return;
					}
					Entry entry = parse(line);
					if (entry != null) {
						RECENT.addLast(entry);
					}
				}
			} catch (IOException e) {
				CivilCraft.LOGGER.error("Could not read {}", file, e);
			}
		}
	}

	private static Entry parse(String line) {
		try {
			return LINES.fromJson(line, Entry.class);
		} catch (RuntimeException e) {
			return null;
		}
	}
}
