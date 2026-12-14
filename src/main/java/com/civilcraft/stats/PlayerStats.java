package com.civilcraft.stats;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.core.Tasks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * A player's total stats: base values plus every registered source. Results are cached for a few ticks;
 * call {@link #invalidate} when something a source reads changes (equipment, pet, level).
 * Max health stays vanilla: HP is a ratio of vanilla health, see {@link Vitals}.
 */
public final class PlayerStats {
	private static final int CACHE_TICKS = 20;
	private static final double MAX_CRIT_CHANCE = 100;
	private static final double MAX_SPEED = 400;

	private static final Identifier SPEED_ID = Ids.of("stat_speed");
	private static final Identifier ATTACK_SPEED_ID = Ids.of("stat_attack_speed");
	private static final Identifier MINING_SPEED_ID = Ids.of("stat_mining_speed");

	private record Cached(StatMap stats, long computedAt) {
	}

	private static final List<StatSource> SOURCES = new ArrayList<>();
	private static final Set<StatSource> FAILED = new HashSet<>();
	private static final Map<UUID, Cached> CACHE = new HashMap<>();

	private PlayerStats() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(CACHE_TICKS, PlayerStats::refreshOnline));
		ServerPlayerEvents.LEAVE.register(player -> CACHE.remove(player.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> invalidate(newPlayer));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CACHE.clear());
	}

	public static void addSource(StatSource source) {
		SOURCES.add(source);
	}

	/** The cached total. Treat it as read-only; {@link StatMap#copy()} it before changing anything. */
	public static StatMap of(ServerPlayer player) {
		Cached cached = CACHE.get(player.getUUID());
		if (cached != null && Tasks.tick() - cached.computedAt < CACHE_TICKS) {
			return cached.stats;
		}
		StatMap stats = compute(player);
		CACHE.put(player.getUUID(), new Cached(stats, Tasks.tick()));
		applyToVanilla(player, stats);
		return stats;
	}

	public static double get(ServerPlayer player, Stat stat) {
		return of(player).get(stat);
	}

	public static void invalidate(ServerPlayer player) {
		CACHE.remove(player.getUUID());
	}

	private static StatMap compute(ServerPlayer player) {
		StatMap stats = new StatMap();
		for (Stat stat : Stat.values()) {
			stats.set(stat, stat.base());
		}
		for (StatSource source : SOURCES) {
			try {
				source.contribute(player, stats);
			} catch (RuntimeException e) {
				// Reported once per source so a broken one cannot flood the log five times a second.
				if (FAILED.add(source)) {
					CivilCraft.LOGGER.error("Stat source failed", e);
				}
			}
		}
		stats.set(Stat.CRIT_CHANCE, Math.clamp(stats.get(Stat.CRIT_CHANCE), 0, MAX_CRIT_CHANCE));
		// Something that takes more than a player has leaves them with none, so no screen shows a guard of -99.
		stats.set(Stat.DEFENSE, Math.max(0, stats.get(Stat.DEFENSE)));
		stats.set(Stat.INTELLIGENCE, Math.max(0, stats.get(Stat.INTELLIGENCE)));
		stats.set(Stat.SPEED, Math.clamp(stats.get(Stat.SPEED), 0, MAX_SPEED));
		return stats;
	}

	/**
	 * What each source changed, worked out the same way as the total: base values, then each source in turn, keeping the
	 * difference it made. Sources are named after the class that registered them; the caps on crit chance and speed come last.
	 */
	public static Map<String, StatMap> breakdown(ServerPlayer player) {
		Map<String, StatMap> out = new java.util.LinkedHashMap<>();
		StatMap running = new StatMap();
		for (Stat stat : Stat.values()) {
			running.set(stat, stat.base());
		}
		for (StatSource source : SOURCES) {
			StatMap before = running.copy();
			try {
				source.contribute(player, running);
			} catch (RuntimeException e) {
				running = before;
				continue;
			}
			StatMap change = out.computeIfAbsent(sourceName(source), name -> new StatMap());
			for (Stat stat : Stat.values()) {
				double delta = running.get(stat) - before.get(stat);
				if (Math.abs(delta) > 1e-9) {
					change.add(stat, delta);
				}
			}
		}
		out.values().removeIf(StatMap::isEmpty);
		return out;
	}

	/** "com.civilcraft.items.Equipment$$Lambda/0x..." is "Equipment". */
	static String sourceName(StatSource source) {
		String name = source.getClass().getName();
		int lambda = name.indexOf("$$");
		name = lambda >= 0 ? name.substring(0, lambda) : name;
		int inner = name.indexOf('$');
		name = inner >= 0 ? name.substring(0, inner) : name;
		return name.substring(name.lastIndexOf('.') + 1);
	}

	private static void refreshOnline() {
		for (ServerPlayer player : Tasks.server().getPlayerList().getPlayers()) {
			of(player);
		}
	}

	private static void applyToVanilla(ServerPlayer player, StatMap stats) {
		apply(player, Attributes.MOVEMENT_SPEED, SPEED_ID, (stats.get(Stat.SPEED) - Stat.SPEED.base()) / 100);
		apply(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, stats.get(Stat.ATTACK_SPEED) / 100);
		apply(player, Attributes.BLOCK_BREAK_SPEED, MINING_SPEED_ID, stats.get(Stat.MINING_SPEED) / 100);
	}

	private static void apply(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier current = instance.getModifier(id);
		if (amount == 0) {
			if (current != null) {
				instance.removeModifier(id);
			}
			return;
		}
		// Updating an unchanged modifier would still mark the attribute dirty and resend it.
		if (current == null || current.amount() != amount) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}
}
