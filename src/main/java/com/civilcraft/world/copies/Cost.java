package com.civilcraft.world.copies;

import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** What something takes out of a pack, by item id. */
final class Cost {
	private final Map<String, Integer> items = new LinkedHashMap<>();

	Cost with(String id, int count) {
		items.put(id, count);
		return this;
	}

	/** Half of it, rounded up, for people who know how. */
	Cost eased() {
		Cost less = new Cost();
		items.forEach((id, count) -> less.with(id, (count + 1) / 2));
		return less;
	}

	private static boolean is(ItemStack stack, String id) {
		String own = CustomItems.idOf(stack);
		return own != null ? own.equals(id) : !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(id);
	}

	static int count(ServerPlayer player, String id) {
		int count = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			count += is(stack, id) ? stack.getCount() : 0;
		}
		return count;
	}

	boolean met(ServerPlayer player) {
		return player.isCreative() || items.entrySet().stream().allMatch(entry -> count(player, entry.getKey()) >= entry.getValue());
	}

	/** Takes it all, or nothing when some of it is missing. */
	boolean take(ServerPlayer player) {
		if (!met(player)) {
			return false;
		}
		if (player.isCreative()) {
			return true;
		}
		items.forEach((id, count) -> {
			int left = count;
			for (int slot = 0; slot < player.getInventory().getContainerSize() && left > 0; slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (is(stack, id)) {
					int taken = Math.min(left, stack.getCount());
					stack.shrink(taken);
					left -= taken;
				}
			}
		});
		player.getInventory().setChanged();
		return true;
	}

	/** One line for each thing, green once there is enough of it. */
	List<String> lines(ServerPlayer player) {
		List<String> lines = new ArrayList<>();
		items.forEach((id, count) -> {
			int have = Math.min(count, count(player, id));
			ItemStack stack = CustomItems.resolve(id, 1);
			lines.add((have >= count ? "&a" : "&c") + Txt.num(have) + "&7/" + Txt.num(count) + " &f" + (stack == null ? id : stack.getHoverName().getString()));
		});
		return lines;
	}
}
