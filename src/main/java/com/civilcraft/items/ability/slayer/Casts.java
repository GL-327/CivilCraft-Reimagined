package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.stats.Mana;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells gear that its wearer just cast an ability. The ability framework has no cast event, so this watches the mana of
 * the few players whose gear asked for it (one second at a time) and reports a sudden drop.
 */
public final class Casts {
	private static final int POLL_TICKS = 4;
	private static final int WATCH_TICKS = 60;
	/** Regeneration is a few mana per second; every ability costs far more than this at once. */
	private static final double MIN_DROP = 8;

	private static final class Watch {
		double mana = -1;
		long until;
	}

	private static final PlayerState<Watch> WATCHED = PlayerState.of(Watch::new);
	private static final List<Consumer<ServerPlayer>> LISTENERS = new ArrayList<>();
	private static final List<BiConsumer<ServerPlayer, Double>> SPENDERS = new ArrayList<>();

	private Casts() {
	}

	private static boolean ready;

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(POLL_TICKS, Casts::poll));
	}

	public static void onCast(Consumer<ServerPlayer> listener) {
		LISTENERS.add(listener);
	}

	/** Like {@link #onCast(Consumer)}, with the mana the cast cost. */
	public static void onSpend(BiConsumer<ServerPlayer, Double> listener) {
		SPENDERS.add(listener);
	}

	/** Keeps the player under watch for another few seconds; call it from a set passive that runs every second. */
	public static void watch(ServerPlayer player) {
		Watch watch = WATCHED.get(player);
		watch.until = Tasks.tick() + WATCH_TICKS;
		if (watch.mana < 0) {
			watch.mana = Mana.current(player);
		}
	}

	/** True when mana went from {@code before} to {@code now} too fast to be regeneration. */
	static boolean isCast(double before, double now) {
		return before - now >= MIN_DROP;
	}

	private static void poll() {
		for (UUID id : WATCHED.ids()) {
			Watch watch = WATCHED.peek(id);
			ServerPlayer player = Tasks.server().getPlayerList().getPlayer(id);
			if (watch == null || player == null || Tasks.tick() > watch.until) {
				WATCHED.remove(id);
				continue;
			}
			double before = watch.mana;
			double now = Mana.current(player);
			boolean cast = isCast(before, now);
			watch.mana = now;
			if (cast) {
				LISTENERS.forEach(listener -> listener.accept(player));
				SPENDERS.forEach(listener -> listener.accept(player, before - now));
			}
		}
	}
}
