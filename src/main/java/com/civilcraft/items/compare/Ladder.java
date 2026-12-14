package com.civilcraft.items.compare;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Picks the next few steps up from a piece of gear: a little better, never the best there is. Pure, so it can be tested. */
public final class Ladder {
	/** An item and how strong it is. */
	public record Entry<T>(T value, double power) {
	}

	/** A step must beat the one before by this share, or it is not worth a mention. */
	private static final double MARGIN = 0.02;

	private Ladder() {
	}

	/** Up to {@code max} items stronger than {@code current}, weakest first, each a real step above the one before. */
	public static <T> List<Entry<T>> above(double current, List<Entry<T>> pool, int max) {
		List<Entry<T>> stronger = new ArrayList<>();
		for (Entry<T> entry : pool) {
			if (entry.power() > current + Math.abs(current) * MARGIN) {
				stronger.add(entry);
			}
		}
		return steps(stronger, max);
	}

	/** Up to {@code max} of the weakest items that still have some strength, for an empty slot. */
	public static <T> List<Entry<T>> starters(List<Entry<T>> pool, int max) {
		List<Entry<T>> useful = new ArrayList<>();
		for (Entry<T> entry : pool) {
			if (entry.power() > 0) {
				useful.add(entry);
			}
		}
		return steps(useful.isEmpty() ? pool : useful, max);
	}

	private static <T> List<Entry<T>> steps(List<Entry<T>> entries, int max) {
		List<Entry<T>> sorted = new ArrayList<>(entries);
		sorted.sort(Comparator.comparingDouble(Entry::power));
		List<Entry<T>> out = new ArrayList<>();
		for (Entry<T> entry : sorted) {
			if (out.size() >= max) {
				break;
			}
			if (out.isEmpty() || entry.power() > out.get(out.size() - 1).power() * (1 + MARGIN)) {
				out.add(entry);
			}
		}
		return out;
	}
}
