package com.civilcraft.world.boss;

import com.civilcraft.politics.PartyPerk;
import com.civilcraft.politics.Parties;
import com.civilcraft.stats.damage.Strike;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The three world bosses, in the order they take turns. */
public final class WorldBosses {
	@FunctionalInterface
	public interface Factory {
		WorldBossFight create(ServerLevel level, Vec3 centre, int participants);
	}

	/** {@code high} bosses look for hills and mountains; {@code band} is the distance from world spawn they appear at. */
	public record Def(String id, String name, int colour, EventSites.Band band, boolean high, Factory factory) {
	}

	public static final List<Def> ALL = List.of(
		new Def("stone_colossus", "The Stone Colossus", 0x8C8478, EventSites.Band.RING_II, false, StoneColossus::new),
		new Def("gale_tyrant", "The Gale Tyrant", 0xCFF3FF, EventSites.Band.RING_II_III, true, GaleTyrant::new),
		new Def("ashen_wyrm", "The Ashen Wyrm", 0xFF5A1F, EventSites.Band.RING_III, false, AshenWyrm::new));

	private WorldBosses() {
	}

	public static void init() {
		WorldBossFight.hook();
	}

	public static @Nullable Def byId(String id) {
		return ALL.stream().filter(def -> def.id().equals(id)).findFirst().orElse(null);
	}

	/** The boss of slot {@code ordinal}: each one comes round every three slots, so every 36 hours at two a day. */
	public static Def rotation(long ordinal) {
		return ALL.get((int) Math.floorMod(ordinal, (long) ALL.size()));
	}

	/** Wardens' Lodge members hit bosses harder. */
	public static void lodge(Strike strike) {
		ServerPlayer player = strike.player();
		if (player != null) {
			strike.addPercent(Parties.percent(player.getUUID(), PartyPerk.WARDENS_LODGE));
		}
	}
}
