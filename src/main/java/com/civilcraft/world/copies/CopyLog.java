package com.civilcraft.world.copies;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.ProfileKey;
import com.civilcraft.core.player.Profiles;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** What one person has done in the copies: which are open to them, whose boss they have beaten and what they have found. */
public final class CopyLog {
	static final ProfileKey<CopyLog> KEY = ProfileKey.of("copies_log", CopyLog.class, CopyLog::new);

	/** Numbers of the copies a tunnel will take them to. */
	Set<String> open = new LinkedHashSet<>();
	Set<String> beaten = new LinkedHashSet<>();
	/** Copies they have stood in. */
	Set<String> walked = new LinkedHashSet<>();
	/** Structures they have found, as {@code number:name}. */
	Set<String> found = new LinkedHashSet<>();
	/** Where they left the server world, so going home puts them back there. */
	@Nullable String homeWorld;
	double homeX;
	double homeY;
	double homeZ;
	/** Where they were when they logged out inside a copy. */
	@Nullable String away;
	double awayX;
	double awayY;
	double awayZ;

	static CopyLog of(ServerPlayer player) {
		return Profiles.of(player).get(KEY);
	}

	static void changed(ServerPlayer player) {
		Profiles.of(player).markDirty();
	}

	/** The first copy is open to anyone. The rest are opened by beating the boss of the one above, or all of them while the testing switch is on. */
	public static boolean isOpen(ServerPlayer player, Copy copy) {
		return isOpen(copy, of(player).open, Config.get().copiesOpenToAll);
	}

	static boolean isOpen(Copy copy, Set<String> record, boolean toAll) {
		return toAll || copy.index() == 0 || record.contains(copy.number);
	}

	/** Whether they have earned it, whatever the testing switch says. Only this ever decides what gets written down. */
	private static boolean earned(ServerPlayer player, Copy copy) {
		return isOpen(copy, of(player).open, false);
	}

	public static boolean hasBeaten(ServerPlayer player, Copy copy) {
		return of(player).beaten.contains(copy.number);
	}

	/** Opens a copy to somebody. False when it was open already. */
	static boolean open(ServerPlayer player, Copy copy) {
		boolean fresh = !earned(player, copy) && of(player).open.add(copy.number);
		if (fresh) {
			changed(player);
		}
		return fresh;
	}

	/** Takes a copy away again, for admins. */
	static void close(ServerPlayer player, Copy copy) {
		of(player).open.remove(copy.number);
		of(player).beaten.remove(copy.number);
		changed(player);
	}

	/** The deepest copy they have stood in, or null. */
	public static @Nullable Copy deepest(ServerPlayer player) {
		Copy deepest = null;
		for (String number : of(player).walked) {
			Copy copy = Copies.byNumber(number);
			if (copy != null && (deepest == null || copy.index() > deepest.index())) {
				deepest = copy;
			}
		}
		return deepest;
	}

	/** The same as a whole number, 0 for nobody's first trip. The server world is 1, which nobody has to walk to. */
	public static int deepestNumber(ServerPlayer player) {
		Copy deepest = deepest(player);
		return deepest == null ? 0 : (int) Double.parseDouble(deepest.number);
	}

	public static int foundCount(ServerPlayer player) {
		return of(player).found.size();
	}
}
