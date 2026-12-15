package com.civilcraft.world.tunnel;

import com.civilcraft.world.copies.Copies;
import com.civilcraft.world.copies.Copy;
import net.minecraft.server.level.ServerLevel;

/** Which copy a world is, by number, and the odd things every copy has in common. The copies themselves are in {@code world.copies}. */
public final class Tunnel {
	public static final int DEPTHS = Depth.COUNT;

	private Tunnel() {
	}

	public static void init() {
		CopyMobs.init();
		Anomalies.init();
	}

	public static boolean isCopy(ServerLevel level) {
		return Copies.of(level) != null;
	}

	/** Which copy this is, {@link Depth#HEAVEN} for the one nobody counted, or 0 for the server world and anything else. */
	public static int copyNumber(ServerLevel level) {
		Copy copy = Copies.of(level);
		return copy == null ? 0 : copy.uncounted() ? Depth.HEAVEN : Integer.parseInt(copy.number);
	}
}
