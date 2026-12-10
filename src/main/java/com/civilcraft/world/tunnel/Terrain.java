package com.civilcraft.world.tunnel;

import java.util.Objects;

/** Passes over one column of a copy's ground, bottom first. They know nothing of chunks, so they can be tested on their own. */
final class Terrain {
	interface Kinds<T> {
		boolean solid(T block);

		boolean water(T block);

		T air();

		T water();
	}

	private Terrain() {
	}

	/** The highest solid block, or -1 for an empty column. */
	static <T> int surface(T[] column, Kinds<T> kinds) {
		for (int y = column.length - 1; y >= 0; y--) {
			if (kinds.solid(column[y])) {
				return y;
			}
		}
		return -1;
	}

	/**
	 * Moves the ground so its surface ends at {@code to}. Everything up to {@code keep} stays put, the band above it is
	 * stretched or squeezed to fit and only the new surface keeps the surface block. Above it is water up to
	 * {@code waterTop} when {@code wet}, otherwise air.
	 */
	static <T> void reshape(T[] column, int from, int to, int keep, int waterTop, boolean wet, Kinds<T> kinds) {
		int n = column.length;
		keep = Math.clamp(keep, 0, n - 3);
		if (from <= keep) {
			return;
		}
		to = Math.clamp(to, keep + 1, n - 2);
		T top = column[from];
		T under = column[from - 1];
		T[] old = column.clone();
		for (int y = keep + 1; y < n; y++) {
			if (y <= to) {
				int source = keep + (int) Math.round((y - keep) * (double) (from - keep) / (to - keep));
				T block = old[Math.clamp(source, 0, n - 1)];
				if (y < to && Objects.equals(block, top) && kinds.solid(under)) {
					block = under;
				}
				column[y] = block;
			} else {
				column[y] = wet && y <= waterTop ? kinds.water() : kinds.air();
			}
		}
	}

	/** A missing layer: solid blocks from {@code bottom} up are taken out, always leaving a crust of eight under the surface. */
	static <T> void gap(T[] column, int bottom, int thickness, int surface, Kinds<T> kinds) {
		int top = Math.min(bottom + thickness, surface - 8);
		for (int y = Math.max(1, bottom); y < top; y++) {
			if (kinds.solid(column[y])) {
				column[y] = kinds.air();
			}
		}
	}

	/** The top {@code thickness} blocks of ground come loose and hang {@code lift} blocks higher, leaving a hole behind. */
	static <T> void lift(T[] column, int surface, int thickness, int lift, Kinds<T> kinds) {
		int n = column.length;
		if (surface < 1 || lift <= 0) {
			return;
		}
		int bottom = Math.max(1, surface - thickness + 1);
		for (int y = surface; y >= bottom; y--) {
			if (y + lift < n) {
				column[y + lift] = column[y];
			}
		}
		for (int y = bottom; y <= surface && y < bottom + lift; y++) {
			column[y] = kinds.air();
		}
	}
}
