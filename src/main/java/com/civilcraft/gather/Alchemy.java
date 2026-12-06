package com.civilcraft.gather;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * A potion counts as brewed when a player takes it out of a brewing stand. The stand marks every bottle it brews, and
 * the mark is removed the first time anyone takes it out, so putting a potion back in and taking it out again pays nothing.
 */
public final class Alchemy {
	@FunctionalInterface
	public interface TakenListener {
		void taken(ServerPlayer player, ItemStack potion);
	}

	public static final Event<TakenListener> TAKEN = EventFactory.createArrayBacked(TakenListener.class, listeners -> (player, potion) -> {
		for (TakenListener listener : listeners) {
			try {
				listener.taken(player, potion);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Brewing listener failed", e);
			}
		}
	});

	private static final String MARK = "cc_brewed";

	private Alchemy() {
	}

	/** Called by the brewing stand for each bottle it has just made. */
	public static void markBrewed(ItemStack bottle) {
		CustomData.update(DataComponents.CUSTOM_DATA, bottle, tag -> tag.putBoolean(MARK, true));
	}

	public static boolean isFresh(ItemStack bottle) {
		return bottle.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(MARK);
	}

	public static void clearMark(ItemStack bottle) {
		if (isFresh(bottle)) {
			CustomData.update(DataComponents.CUSTOM_DATA, bottle, tag -> tag.remove(MARK));
		}
	}

	/** Called when a player takes a bottle out of the stand; fires {@link #TAKEN} only for a freshly brewed one. */
	public static boolean taken(ServerPlayer player, ItemStack bottle) {
		if (!isFresh(bottle)) {
			return false;
		}
		TAKEN.invoker().taken(player, bottle.copy());
		clearMark(bottle);
		// A shift-click moves a copy into the inventory, and that copy still carries the mark.
		Tasks.later(2, () -> sweep(player));
		return true;
	}

	private static void sweep(ServerPlayer player) {
		for (ItemStack stack : player.getInventory()) {
			clearMark(stack);
		}
		clearMark(player.containerMenu.getCarried());
	}
}
