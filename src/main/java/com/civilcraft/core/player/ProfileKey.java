package com.civilcraft.core.player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * One independent component of a player's saved data. Each feature declares its own key as a static field
 * with its own plain data class, so features never share one big profile class.
 */
public final class ProfileKey<T> {
	private static final Map<String, ProfileKey<?>> ALL = new LinkedHashMap<>();

	final String name;
	final Class<T> type;
	final Supplier<T> fresh;

	private ProfileKey(String name, Class<T> type, Supplier<T> fresh) {
		this.name = name;
		this.type = type;
		this.fresh = fresh;
	}

	public static <T> ProfileKey<T> of(String name, Class<T> type, Supplier<T> fresh) {
		if (name.isEmpty() || name.startsWith("_")) {
			throw new IllegalArgumentException("Invalid profile key name: " + name);
		}
		ProfileKey<T> key = new ProfileKey<>(name, type, fresh);
		if (ALL.putIfAbsent(name, key) != null) {
			throw new IllegalStateException("Duplicate profile key: " + name);
		}
		return key;
	}

	public String name() {
		return name;
	}

	static Map<String, ProfileKey<?>> all() {
		return Collections.unmodifiableMap(ALL);
	}
}
