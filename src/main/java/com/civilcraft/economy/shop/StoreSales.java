package com.civilcraft.economy.shop;

import com.civilcraft.CivilCraft;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Tells other systems what a player sold to the site stores, after the coins have been paid. */
public final class StoreSales {
	@FunctionalInterface
	public interface Listener {
		/** {@code itemId} is the sold item's id, {@code coins} what the stores paid for the line before tax. */
		void sold(ServerPlayer player, String itemId, int count, long coins);
	}

	public static final Event<Listener> SOLD = EventFactory.createArrayBacked(Listener.class, listeners -> (player, itemId, count, coins) -> {
		for (Listener listener : listeners) {
			try {
				listener.sold(player, itemId, count, coins);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Store sale listener failed", e);
			}
		}
	});

	@FunctionalInterface
	public interface ReturnCheck {
		/** Why this sale may not be taken back, or null to let it go. */
		@Nullable String refusal(ServerPlayer player, String itemId, int count);
	}

	/** Asked before a recent sale is handed back. The first refusal stops it. */
	public static final Event<ReturnCheck> RETURN_CHECK = EventFactory.createArrayBacked(ReturnCheck.class, checks -> (player, itemId, count) -> {
		for (ReturnCheck check : checks) {
			String refusal = check.refusal(player, itemId, count);
			if (refusal != null) {
				return refusal;
			}
		}
		return null;
	});

	private StoreSales() {
	}
}
