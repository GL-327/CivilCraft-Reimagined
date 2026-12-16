package com.civilcraft.core.death;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A waypoint to where a player last fell, on their minimap until they stand at the spot again. Dying again with one still up
 * asks which to keep: the new one is kept unless they pick the old.
 */
public final class DeathMarks {
	/** How close counts as having found the spot. */
	static final double FOUND = 6;

	public static final class Mark {
		public String dimension = "";
		public int x, y, z;
	}

	static final class Data {
		Map<String, Mark> kept = new HashMap<>();
		/** A new death's spot while the player chooses between it and the one they kept. */
		Map<String, Mark> candidate = new HashMap<>();
		/** Players who have picked the old one in the question that is open. */
		Map<String, Boolean> keepOld = new HashMap<>();
	}

	private static final JsonStore<Data> STORE = JsonStore.open("death_marks.json", Data.class, Data::new);

	private DeathMarks() {
	}

	static void init() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				died(player);
			}
		});
		Tasks.every(20, DeathMarks::tick);
	}

	private static void died(ServerPlayer player) {
		Mark mark = new Mark();
		mark.dimension = player.level().dimension().identifier().toString();
		mark.x = player.getBlockX();
		mark.y = player.getBlockY();
		mark.z = player.getBlockZ();
		String id = player.getStringUUID();
		if (STORE.get().kept.containsKey(id)) {
			STORE.get().candidate.put(id, mark);
			STORE.get().keepOld.remove(id);
		} else {
			STORE.get().kept.put(id, mark);
		}
		STORE.markDirty();
	}

	/** Whether this player has two waypoints to choose between. */
	static boolean choosing(ServerPlayer player) {
		return STORE.get().candidate.containsKey(player.getStringUUID());
	}

	static @Nullable Mark kept(ServerPlayer player) {
		return STORE.get().kept.get(player.getStringUUID());
	}

	static @Nullable Mark candidate(ServerPlayer player) {
		return STORE.get().candidate.get(player.getStringUUID());
	}

	static boolean keepingOld(ServerPlayer player) {
		return STORE.get().keepOld.getOrDefault(player.getStringUUID(), false);
	}

	static void pick(ServerPlayer player, boolean old) {
		STORE.get().keepOld.put(player.getStringUUID(), old);
		STORE.markDirty();
	}

	/** Ends the question: the new spot replaces the old unless the old was picked. */
	static void settle(ServerPlayer player) {
		String id = player.getStringUUID();
		Mark fresh = STORE.get().candidate.remove(id);
		boolean old = Boolean.TRUE.equals(STORE.get().keepOld.remove(id));
		if (fresh != null && !old) {
			STORE.get().kept.put(id, fresh);
		}
		STORE.markDirty();
		Mark now = STORE.get().kept.get(id);
		if (now != null) {
			Txt.send(player, "&7Death waypoint: &f" + describe(now) + "&7. It is on your map until you get there.");
		}
	}

	static String describe(@Nullable Mark mark) {
		if (mark == null) {
			return "none";
		}
		String where = mark.dimension.contains("copy") ? "a copy" : mark.dimension.replace("minecraft:", "").replace('_', ' ');
		return mark.x + " " + mark.y + " " + mark.z + " in " + where;
	}

	/** The waypoint to draw for this player, when it is in the world they stand in. */
	public static @Nullable Vec3 of(ServerPlayer player) {
		Mark mark = STORE.get().kept.get(player.getStringUUID());
		if (mark == null || !mark.dimension.equals(player.level().dimension().identifier().toString())) {
			return null;
		}
		return new Vec3(mark.x + 0.5, mark.y, mark.z + 0.5);
	}

	private static void tick() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			if (player.isDeadOrDying() || choosing(player)) {
				continue;
			}
			Vec3 at = of(player);
			if (at != null && at.distanceToSqr(player.position()) <= FOUND * FOUND) {
				STORE.get().kept.remove(player.getStringUUID());
				STORE.markDirty();
				Txt.actionBar(player, "&aYou found where you fell. The death waypoint is gone.");
			}
		}
	}

	/** For tests and admin tools: forgets a player's waypoints. */
	static void forget(UUID player) {
		STORE.get().kept.remove(player.toString());
		STORE.get().candidate.remove(player.toString());
		STORE.markDirty();
	}
}
