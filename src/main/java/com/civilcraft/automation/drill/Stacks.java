package com.civilcraft.automation.drill;

import com.civilcraft.economy.auction.StackCodec;
import com.civilcraft.items.CustomItems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Items kept as text so a drill's store can be saved as plain data. Decoded stacks are cached by their text. */
final class Stacks {
	private static final Map<String, ItemStack> CACHE = new HashMap<>();

	private Stacks() {
	}

	/** The text of one item of this kind, with its count taken out so equal items share a key. */
	static String key(ItemStack stack) {
		return StackCodec.encode(stack.copyWithCount(1));
	}

	static ItemStack of(@Nullable String key, int count) {
		if (key == null || count <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack proto = CACHE.computeIfAbsent(key, StackCodec::decode);
		return proto.isEmpty() ? ItemStack.EMPTY : proto.copyWithCount(count);
	}

	static @Nullable String idOf(@Nullable String key) {
		return key == null || key.isEmpty() ? null : CustomItems.idOf(of(key, 1));
	}

	static int maxStack(String key) {
		ItemStack proto = of(key, 1);
		return proto.isEmpty() ? 64 : proto.getMaxStackSize();
	}

	static void clear() {
		CACHE.clear();
	}
}
