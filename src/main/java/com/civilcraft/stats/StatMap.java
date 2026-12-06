package com.civilcraft.stats;

/** A small mutable Stat-to-number map. Missing stats read as 0. */
public final class StatMap {
	public interface Visitor {
		void accept(Stat stat, double value);
	}

	private static final Stat[] STATS = Stat.values();

	private final double[] values = new double[STATS.length];

	/** {@code StatMap.of(Stat.STRENGTH, 20, Stat.CRIT_CHANCE, 5)}. */
	public static StatMap of(Object... statValuePairs) {
		if (statValuePairs.length % 2 != 0) {
			throw new IllegalArgumentException("Expected stat and value pairs");
		}
		StatMap map = new StatMap();
		for (int i = 0; i < statValuePairs.length; i += 2) {
			map.add((Stat) statValuePairs[i], ((Number) statValuePairs[i + 1]).doubleValue());
		}
		return map;
	}

	public double get(Stat stat) {
		return values[stat.ordinal()];
	}

	public StatMap set(Stat stat, double value) {
		values[stat.ordinal()] = value;
		return this;
	}

	public StatMap add(Stat stat, double value) {
		values[stat.ordinal()] += value;
		return this;
	}

	public StatMap addAll(StatMap other) {
		for (int i = 0; i < values.length; i++) {
			values[i] += other.values[i];
		}
		return this;
	}

	public StatMap scale(double factor) {
		for (int i = 0; i < values.length; i++) {
			values[i] *= factor;
		}
		return this;
	}

	public boolean isEmpty() {
		for (double value : values) {
			if (value != 0) {
				return false;
			}
		}
		return true;
	}

	/** Visits every non-zero stat in enum order. */
	public void forEach(Visitor visitor) {
		for (int i = 0; i < values.length; i++) {
			if (values[i] != 0) {
				visitor.accept(STATS[i], values[i]);
			}
		}
	}

	public StatMap copy() {
		StatMap copy = new StatMap();
		System.arraycopy(values, 0, copy.values, 0, values.length);
		return copy;
	}
}
