package com.civilcraft.world.miscopy;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.mobs.Danger;
import com.civilcraft.settlement.Settlements;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;

/** The sun comes up twice in the Frontier. Only the clock the player's client is shown changes; the server clock is never touched. */
final class Sunrise {
	private static final int STEP = 2;
	private static final int CHECK_EVERY = 10;
	private static final int DAY = 24_000;

	private static final class Run {
		final long start;
		int tick;

		Run(long start) {
			this.start = start;
		}
	}

	private static final Map<UUID, Run> RUNNING = new HashMap<>();
	private static final Map<UUID, Long> LAST_DAY = new HashMap<>();
	private static int steps;

	private Sunrise() {
	}

	static void init() {
		Tasks.every(STEP, Sunrise::tick);
	}

	static void reset() {
		RUNNING.clear();
		LAST_DAY.clear();
	}

	/** Plays it for the player now, whatever the time and place. */
	static void play(ServerPlayer player) {
		ServerLevel level = player.level();
		Holder<WorldClock> clock = level.dimensionType().defaultClock().orElse(null);
		if (clock != null) {
			RUNNING.put(player.getUUID(), new Run(Tasks.server().clockManager().getInstance(clock).totalTicks()));
		}
	}

	/** True when the player stands in the Frontier outdoors in the overworld and not inside a claim. */
	static boolean applies(ServerPlayer player) {
		ServerLevel level = player.level();
		Danger.Ring ring = Danger.ring(Danger.distance(level, player.blockPosition()));
		return Miscopy.isOverworld(level) && ring.index() == Danger.RINGS.size() - 1
			&& Settlements.at(level, player.blockPosition()) == null && level.canSeeSky(player.blockPosition());
	}

	private static void tick() {
		MinecraftServer server = Tasks.server();
		ServerLevel overworld = server.overworld();
		Holder<WorldClock> clock = overworld.dimensionType().defaultClock().orElse(null);
		if (clock == null) {
			return;
		}
		ServerClockManager clocks = server.clockManager();
		if (++steps % CHECK_EVERY == 0) {
			long total = clocks.getInstance(clock).totalTicks();
			if (MiscopyRules.isDawn(total)) {
				for (ServerPlayer player : overworld.players()) {
					startIfDue(player, total);
				}
			}
		}
		if (RUNNING.isEmpty()) {
			return;
		}
		int duration = Config.get().miscopySunriseSeconds * 20;
		for (Iterator<Map.Entry<UUID, Run>> it = RUNNING.entrySet().iterator(); it.hasNext();) {
			Map.Entry<UUID, Run> entry = it.next();
			Run run = entry.getValue();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null) {
				it.remove();
				continue;
			}
			run.tick += STEP;
			boolean over = run.tick >= duration || !Miscopy.isOverworld(player.level());
			ClockNetworkState state = over
				? clocks.getInstance(clock).packNetworkState(server)
				: new ClockNetworkState(MiscopyRules.sunriseClock(run.start, duration, run.tick), 0, 0);
			player.connection.send(new ClientboundSetTimePacket(overworld.getGameTime(), Map.of(clock, state)));
			if (over) {
				it.remove();
			}
		}
	}

	private static void startIfDue(ServerPlayer player, long total) {
		long day = Math.floorDiv(total, DAY);
		if (RUNNING.containsKey(player.getUUID()) || LAST_DAY.getOrDefault(player.getUUID(), -1L) == day || !applies(player)) {
			return;
		}
		// Only today matters: a relog must not replay the sunrise, but yesterday's entries are of no use to anyone.
		LAST_DAY.values().removeIf(seen -> seen != day);
		LAST_DAY.put(player.getUUID(), day);
		play(player);
	}
}
