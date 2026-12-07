package com.civilcraft.economy.auction;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.item.ItemStack;

/**
 * Item stacks as JSON text, with every component (reforge, enchants, upgraded flag) intact. Listings and claims
 * keep the text, so the data files hold complete items without the auction code knowing what is in them.
 */
public final class StackCodec {
	private StackCodec() {
	}

	public static String encode(ItemStack stack) {
		var ops = Tasks.server().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		return ItemStack.CODEC.encodeStart(ops, stack).getOrThrow().toString();
	}

	/** The stack, or an empty one when the text no longer parses (an item that was removed from the game). */
	public static ItemStack decode(String text) {
		var ops = Tasks.server().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		try {
			JsonElement json = JsonParser.parseString(text);
			return ItemStack.CODEC.parse(ops, json).result().orElse(ItemStack.EMPTY);
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Unreadable auction item {}", text, e);
			return ItemStack.EMPTY;
		}
	}
}
