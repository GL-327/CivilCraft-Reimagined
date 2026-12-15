package com.civilcraft.world.copies;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Every copy people can go to, in the order they reach them. MFLUX wrote the numbers between them off as no use to anyone. */
public final class Copies {
	static final List<Copy> ALL = new ArrayList<>();
	private static final Map<String, Copy> BY_PATH = new HashMap<>();

	private Copies() {
	}

	/** Empties the list, so everything can be registered over again. Only tests do that. */
	static void reset() {
		ALL.clear();
		BY_PATH.clear();
	}

	static void add(Copy copy) {
		copy.index(ALL.size());
		ALL.add(copy);
		if (BY_PATH.put(copy.path(), copy) != null) {
			throw new IllegalStateException("Two copies are numbered " + copy.number);
		}
	}

	public static List<Copy> all() {
		return List.copyOf(ALL);
	}

	public static @Nullable Copy byNumber(String number) {
		return BY_PATH.get("copy_" + number.replace('.', '_'));
	}

	/** The copy a world is, or null for the server world and anything else. */
	public static @Nullable Copy of(ServerLevel level) {
		return level.dimension().identifier().getNamespace().equals(com.civilcraft.CivilCraft.MOD_ID) ? BY_PATH.get(level.dimension().identifier().getPath()) : null;
	}

	/** The next one down that the system knows about. The uncounted one is never next. */
	public static @Nullable Copy after(Copy copy) {
		for (int i = copy.index() + 1; i < ALL.size(); i++) {
			if (!ALL.get(i).uncounted()) {
				return ALL.get(i);
			}
		}
		return null;
	}

	/** The one above, or null when that is the server world. */
	public static @Nullable Copy before(Copy copy) {
		for (int i = copy.index() - 1; i >= 0; i--) {
			if (!ALL.get(i).uncounted()) {
				return ALL.get(i);
			}
		}
		return null;
	}

	public static Copy first() {
		return ALL.getFirst();
	}

	public static @Nullable Copy uncounted() {
		return ALL.stream().filter(Copy::uncounted).findFirst().orElse(null);
	}
}
