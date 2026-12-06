package com.civilcraft.gather;

import com.civilcraft.CivilCraft;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Animal;

/** A player's animals produced a baby. */
public final class Breeding {
	@FunctionalInterface
	public interface BredListener {
		void bred(ServerPlayer player, Animal parent);
	}

	public static final Event<BredListener> BRED = EventFactory.createArrayBacked(BredListener.class, listeners -> (player, parent) -> {
		for (BredListener listener : listeners) {
			try {
				listener.bred(player, parent);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Breeding listener failed", e);
			}
		}
	});

	private Breeding() {
	}
}
