package com.civilcraft.items.ability.gather;

import com.civilcraft.core.Tasks;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PlayerState;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.StatMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Stat bonuses that come and go with a condition or a timer (near a log, in water, for ten seconds). A bonus tied to a set
 * stops counting as soon as the set is no longer worn, whatever state the condition was last seen in.
 */
public final class Buffs {
	private record Entry(StatMap stats, long until, @Nullable String set) {
	}

	private static final long FOREVER = Long.MAX_VALUE;
	private static final PlayerState<Map<String, Entry>> ACTIVE = PlayerState.of(HashMap::new);
	private static boolean ready;

	private Buffs() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		PlayerStats.addSource(Buffs::contribute);
	}

	private static void contribute(ServerPlayer player, StatMap out) {
		Map<String, Entry> entries = ACTIVE.peek(player.getUUID());
		if (entries == null) {
			return;
		}
		long now = Tasks.tick();
		for (Entry entry : entries.values()) {
			if (entry.until > now && (entry.set == null || Gear.setForm(player, entry.set) > 0)) {
				out.addAll(entry.stats);
			}
		}
	}

	/** Turns a condition-driven bonus on or off; the stats are only recalculated when that changes. */
	public static void set(ServerPlayer player, String key, boolean on, StatMap stats, String set) {
		if (on == has(player, key)) {
			return;
		}
		if (on) {
			ACTIVE.get(player).put(key, new Entry(stats, FOREVER, set));
		} else {
			clear(player, key);
		}
		PlayerStats.invalidate(player);
	}

	/** A bonus for a number of ticks. Giving it again restarts the clock. */
	public static void give(ServerPlayer player, String key, StatMap stats, int ticks) {
		long until = Tasks.tick() + ticks;
		ACTIVE.get(player).put(key, new Entry(stats, until, null));
		PlayerStats.invalidate(player);
		Tasks.later(ticks + 1, () -> {
			Map<String, Entry> entries = ACTIVE.peek(player.getUUID());
			if (entries != null && entries.get(key) != null && entries.get(key).until == until) {
				entries.remove(key);
				PlayerStats.invalidate(player);
			}
		});
	}

	public static boolean has(ServerPlayer player, String key) {
		Map<String, Entry> entries = ACTIVE.peek(player.getUUID());
		return entries != null && entries.get(key) != null && entries.get(key).until > Tasks.tick();
	}

	private static void clear(ServerPlayer player, String key) {
		Map<String, Entry> entries = ACTIVE.peek(player.getUUID());
		if (entries != null) {
			entries.remove(key);
		}
	}
}
