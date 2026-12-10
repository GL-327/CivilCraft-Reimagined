package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/** Fires when a player takes a custom item out of the crafting grid, once per click with everything it made. */
public final class Crafted {
	@FunctionalInterface
	public interface Listener {
		void crafted(ServerPlayer player, String itemId, int count);
	}

	public static final Event<Listener> EVENT = EventFactory.createArrayBacked(Listener.class, listeners -> (player, itemId, count) -> {
		for (Listener listener : listeners) {
			try {
				listener.crafted(player, itemId, count);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Craft listener failed", e);
			}
		}
	});

	private Crafted() {
	}
}
