package com.civilcraft.automation.drill;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A fixed number of slots, each holding one kind of item as a text key and a count. It knows nothing about the game: what a key
 * means and how many fit in a stack is told to it on every call. Everything that goes in can be counted again when it comes out,
 * which is what the tests check.
 */
public final class Hold {
	private String[] keys;
	private int[] counts;

	/** For the saving code. */
	Hold() {
		this(1);
	}

	public Hold(int slots) {
		keys = new String[slots];
		counts = new int[slots];
	}

	public int size() {
		return keys.length;
	}

	public @Nullable String key(int slot) {
		return counts[slot] <= 0 ? null : keys[slot];
	}

	public int count(int slot) {
		return Math.max(0, counts[slot]);
	}

	public boolean isEmpty() {
		for (int count : counts) {
			if (count > 0) {
				return false;
			}
		}
		return true;
	}

	/** How many of this key are held in all, or of everything when {@code key} is null. */
	public int total(@Nullable String key) {
		int sum = 0;
		for (int i = 0; i < keys.length; i++) {
			if (counts[i] > 0 && (key == null || key.equals(keys[i]))) {
				sum += counts[i];
			}
		}
		return sum;
	}

	/** Puts as much as fits in, topping up stacks of the same key first, and returns what did not fit. */
	public int add(String key, int count, int maxStack) {
		int left = count;
		for (int i = 0; i < keys.length && left > 0; i++) {
			if (counts[i] > 0 && key.equals(keys[i]) && counts[i] < maxStack) {
				int moved = Math.min(left, maxStack - counts[i]);
				counts[i] += moved;
				left -= moved;
			}
		}
		for (int i = 0; i < keys.length && left > 0; i++) {
			if (counts[i] <= 0) {
				int moved = Math.min(left, maxStack);
				keys[i] = key;
				counts[i] = moved;
				left -= moved;
			}
		}
		return left;
	}

	/** An independent copy, for trying a change before making it. */
	public Hold copy() {
		Hold copy = new Hold(keys.length);
		System.arraycopy(keys, 0, copy.keys, 0, keys.length);
		System.arraycopy(counts, 0, copy.counts, 0, counts.length);
		return copy;
	}

	/** Whether every one of these would fit, counting the room each takes from the next. */
	public boolean fitsAll(List<Entry> entries) {
		Hold trial = copy();
		for (Entry entry : entries) {
			if (trial.add(entry.key, entry.count, entry.maxStack) > 0) {
				return false;
			}
		}
		return true;
	}

	/** Puts all of them in. The caller has checked with {@link #fitsAll}; whatever does not fit is returned. */
	public int addAll(List<Entry> entries) {
		int lost = 0;
		for (Entry entry : entries) {
			lost += add(entry.key, entry.count, entry.maxStack);
		}
		return lost;
	}

	/** Takes up to {@code most} from a slot and returns how many came out. */
	public int take(int slot, int most) {
		int moved = Math.clamp(most, 0, Math.max(0, counts[slot]));
		counts[slot] -= moved;
		return moved;
	}

	/** Replaces a slot outright, which is what a click in a menu does. A count of 0 empties it. */
	public void set(int slot, @Nullable String key, int count) {
		keys[slot] = count > 0 ? key : null;
		counts[slot] = count > 0 && key != null ? count : 0;
	}

	/** One thing to put in. */
	public record Entry(String key, int count, int maxStack) {
	}
}
