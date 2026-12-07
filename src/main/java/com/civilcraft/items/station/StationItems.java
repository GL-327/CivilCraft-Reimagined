package com.civilcraft.items.station;

import com.civilcraft.core.Tasks;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

/** Saving and returning the items a station holds. */
public final class StationItems {
	/** Where item components get their registries from; tests swap it because they have no server. */
	public static Supplier<HolderLookup.Provider> registries = () -> Tasks.server().registryAccess();

	private StationItems() {
	}

	/** The stack as JSON text with every component; empty text for an empty stack. */
	public static String encode(ItemStack stack) {
		if (stack.isEmpty()) {
			return "";
		}
		return ItemStack.CODEC.encodeStart(registries.get().createSerializationContext(JsonOps.INSTANCE), stack).getOrThrow().toString();
	}

	/** Throws when a saved item cannot be read, so the station keeps its data instead of silently dropping the item. */
	public static ItemStack decode(String text) {
		if (text == null || text.isEmpty()) {
			return ItemStack.EMPTY;
		}
		return ItemStack.CODEC.parse(registries.get().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(text)).getOrThrow();
	}

	/** Into the inventory, or on the ground at the player's feet when it is full. */
	public static void give(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		player.getInventory().add(stack);
		if (!stack.isEmpty()) {
			player.drop(stack, false, Prediction.PREDICTED);
		}
	}
}
