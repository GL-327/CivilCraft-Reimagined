package com.civilcraft.world.tunnel;

import java.util.Objects;

/** Passes over one column of ground, bottom first. They know nothing of chunks, so they can be tested on their own. */
public final class Terrain {
	public interface Kinds<T> {
		boolean solid(T block);

		boolean water(T block);

		T air();

		T water();
	}

	private Terrain() {
	}

	/** The highest solid block, or -1 for an empty column. */
	public static <T> int surface(T[] column, Kinds<T> kinds) {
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
	public static <T> void reshape(T[] column, int from, int to, int keep, int waterTop, boolean wet, Kinds<T> kinds) {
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
	public static <T> void gap(T[] column, int bottom, int thickness, int surface, Kinds<T> kinds) {
		int top = Math.min(bottom + thickness, surface - 8);
		for (int y = Math.max(1, bottom); y < top; y++) {
			if (kinds.solid(column[y])) {
				column[y] = kinds.air();
			}
		}
	}

	/** The top {@code thickness} blocks of ground come loose and hang {@code lift} blocks higher, leaving a hole behind. */
	public static <T> void lift(T[] column, int surface, int thickness, int lift, Kinds<T> kinds) {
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

	/**
	 * As {@link #reshape}, but the top {@code skin} blocks of ground (grass, dirt, sand) keep their thickness and only the
	 * rock under them is stretched, so a hill made far taller is still green on top and stone inside.
	 */
	public static <T> void reshapeUnderSkin(T[] column, int from, int to, int keep, int skin, int waterTop, boolean wet, Kinds<T> kinds) {
		int n = column.length;
		skin = Math.clamp(skin, 0, Math.max(0, from - keep - 1));
		to = Math.clamp(to, keep + 1 + skin, n - 2);
		if (skin == 0 || from <= keep) {
			reshape(column, from, to, keep, waterTop, wet, kinds);
			return;
		}
		T[] top = java.util.Arrays.copyOfRange(column, from - skin + 1, from + 1);
		reshape(column, from - skin, to - skin, keep, waterTop, wet, kinds);
		System.arraycopy(top, 0, column, to - skin + 1, skin);
		for (int y = to + 1; y < n; y++) {
			column[y] = wet && y <= waterTop ? kinds.water() : kinds.air();
		}
	}

	/** Every block in the column becomes air, bedrock and all: a hole through to the void. */
	public static <T> void clear(T[] column, Kinds<T> kinds) {
		java.util.Arrays.fill(column, kinds.air());
	}
}
