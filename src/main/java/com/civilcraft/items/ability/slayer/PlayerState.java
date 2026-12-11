package com.civilcraft.items.ability.slayer;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.Tester;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Per-player gear state (stacks, marks, timers). It is dropped when the player logs out, dies or the server stops,
 * and only players who actually triggered something ever get an entry.
 */
public final class PlayerState<T> {
	private static final List<PlayerState<?>> ALL = new ArrayList<>();

	static {
		ServerPlayerEvents.LEAVE.register(player -> forget(player.getUUID()));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				forget(player.getUUID());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ALL.forEach(PlayerState::clearAll));
	}

	private final Map<UUID, T> values = new HashMap<>();
	private final Supplier<T> fresh;
	private final Consumer<T> onClear;

	private PlayerState(Supplier<T> fresh, Consumer<T> onClear) {
		this.fresh = fresh;
		this.onClear = onClear;
	}

	public static <T> PlayerState<T> of(Supplier<T> fresh) {
		return of(fresh, value -> { });
	}

	/** {@code onClear} releases whatever the value holds in the world (a tether, a display) when it is dropped. */
	public static <T> PlayerState<T> of(Supplier<T> fresh, Consumer<T> onClear) {
		PlayerState<T> state = new PlayerState<>(fresh, onClear);
		ALL.add(state);
		return state;
	}

	public T get(ServerPlayer player) {
		T value = values.computeIfAbsent(player.getUUID(), id -> fresh.get());
		if (value instanceof Cooldown cooldown) {
			cooldown.owner = player.getUUID();
		}
		return value;
	}

	public @Nullable T peek(UUID player) {
		return values.get(player);
	}

	public void remove(UUID player) {
		T value = values.remove(player);
		if (value != null) {
			onClear.accept(value);
		}
	}

	public List<UUID> ids() {
		return new ArrayList<>(values.keySet());
	}

	private void clearAll() {
		values.values().forEach(onClear);
		values.clear();
	}

	private static void forget(UUID player) {
		ALL.forEach(state -> state.remove(player));
	}

	/** A deadline on the server tick clock. */
	public static final class Cooldown {
		private @Nullable UUID owner;
		private long until;

		public boolean ready() {
			return (owner != null && Tester.isActive(owner)) || Tasks.tick() >= until;
		}

		public void start(int ticks) {
			if (owner != null && Tester.isActive(owner)) {
				until = 0;
				return;
			}
			until = Tasks.tick() + ticks;
		}

		public long left() {
			return (owner != null && Tester.isActive(owner)) ? 0 : Math.max(0, until - Tasks.tick());
		}
	}
}
