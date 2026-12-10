package com.civilcraft.gather;

import com.civilcraft.CivilCraft;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/** Table enchanting, book application at the anvil and disenchanting at the grindstone. */
public final class Enchanting {
	@FunctionalInterface
	public interface TableListener {
		/**
		 * {@code cost} is the enchantment level the chosen option showed (up to 90) and {@code lapis} the lapis about to be
		 * taken for it. Fired just before the payment, so a listener can still change what is taken.
		 */
		void enchanted(ServerPlayer player, int cost, int lapis);
	}

	@FunctionalInterface
	public interface BookListener {
		/** {@code enchantLevels} is the sum of the levels on the applied book. Custom enchant books report here too. */
		void applied(ServerPlayer player, int enchantLevels);
	}

	@FunctionalInterface
	public interface DisenchantListener {
		void disenchanted(ServerPlayer player);
	}

	public static final Event<TableListener> TABLE = EventFactory.createArrayBacked(TableListener.class, listeners -> (player, cost, lapis) -> {
		for (TableListener listener : listeners) {
			run(() -> listener.enchanted(player, cost, lapis));
		}
	});

	public static final Event<BookListener> BOOK_APPLIED = EventFactory.createArrayBacked(BookListener.class, listeners -> (player, levels) -> {
		for (BookListener listener : listeners) {
			run(() -> listener.applied(player, levels));
		}
	});

	public static final Event<DisenchantListener> DISENCHANTED = EventFactory.createArrayBacked(DisenchantListener.class, listeners -> player -> {
		for (DisenchantListener listener : listeners) {
			run(() -> listener.disenchanted(player));
		}
	});

	private Enchanting() {
	}

	private static void run(Runnable listener) {
		try {
			listener.run();
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Enchanting listener failed", e);
		}
	}
}
