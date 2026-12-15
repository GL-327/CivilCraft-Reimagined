package com.civilcraft.core.player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;

/**
 * Progress a team shares. Every gain still goes into the save of the player who earned it, so a save is always the
 * record of what that player did alone. What a player has while on a team is the sum of everyone's saves: their kills,
 * collections, XP and purchases are added up for each of them. When someone leaves, nothing has to be taken apart:
 * the sum just stops and each player is back to their own save.
 */
public final class Pool {
	private record Tracked(String label, ToLongFunction<UUID> value) {
	}

	private static Function<UUID, List<UUID>> members = List::of;
	private static final List<Tracked> TRACKED = new ArrayList<>();
	private static final List<Consumer<UUID>> CHANGED = new ArrayList<>();

	private Pool() {
	}

	/** Who shares with a player, the player included. Teams sets this; alone, everyone shares only with themselves. */
	public static void setMembers(Function<UUID, List<UUID>> teams) {
		members = teams;
	}

	public static List<UUID> members(UUID player) {
		return members.apply(player);
	}

	/** The others in the player's team, without the player. */
	public static List<UUID> mates(UUID player) {
		List<UUID> mates = new ArrayList<>(members(player));
		mates.remove(player);
		return mates;
	}

	/** The sum over the player's team of what each member earned alone. */
	public static long sum(UUID player, ToLongFunction<UUID> own) {
		long total = 0;
		for (UUID member : members(player)) {
			total += own.applyAsLong(member);
		}
		return total;
	}

	public static double sumDouble(UUID player, ToDoubleFunction<UUID> own) {
		double total = 0;
		for (UUID member : members(player)) {
			total += own.applyAsDouble(member);
		}
		return total;
	}

	/** Whether anyone in the player's team has it. */
	public static boolean any(UUID player, Predicate<UUID> own) {
		for (UUID member : members(player)) {
			if (own.test(member)) {
				return true;
			}
		}
		return false;
	}

	public static <T> long sum(UUID player, ProfileKey<T> key, ToLongFunction<T> value) {
		return sum(player, member -> value.applyAsLong(Profiles.of(member).get(key)));
	}

	public static <T> boolean any(UUID player, ProfileKey<T> key, Predicate<T> test) {
		return any(player, member -> test.test(Profiles.of(member).get(key)));
	}

	/** Names a shared total so a split can tell people what it changed, as "Bestiary kills". */
	public static void track(String label, ToLongFunction<UUID> pooled) {
		TRACKED.add(new Tracked(label, pooled));
	}

	/** Runs for every player whose shared totals may have moved, so caches built from them can be dropped. */
	public static void onChange(Consumer<UUID> listener) {
		CHANGED.add(listener);
	}

	/** Call after a team gains or loses someone, with everyone it touched. */
	public static void changed(Collection<UUID> players) {
		for (UUID player : players) {
			for (Consumer<UUID> listener : CHANGED) {
				listener.accept(player);
			}
		}
	}

	/** Every tracked total as the player sees it now. */
	public static Map<String, Long> snapshot(UUID player) {
		Map<String, Long> totals = new LinkedHashMap<>();
		for (Tracked tracked : TRACKED) {
			totals.put(tracked.label, tracked.value.applyAsLong(player));
		}
		return totals;
	}

	/** What moved between two snapshots, as "Skill levels 40 → 22, Chips 3 → 1", or empty when nothing did. */
	public static String changes(Map<String, Long> before, Map<String, Long> after) {
		StringBuilder text = new StringBuilder();
		for (Map.Entry<String, Long> entry : before.entrySet()) {
			Long now = after.get(entry.getKey());
			if (now != null && !now.equals(entry.getValue())) {
				text.append(text.isEmpty() ? "" : ", ").append(entry.getKey()).append(' ')
					.append(String.format(Locale.ROOT, "%,d", entry.getValue())).append(" → ").append(String.format(Locale.ROOT, "%,d", now));
			}
		}
		return text.toString();
	}
}
