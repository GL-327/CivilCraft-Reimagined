package com.civilcraft.automation;

import com.civilcraft.core.text.Txt;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** A picked up minion or spawner as an item: what was paid into it goes along in the item and comes back when it is placed. */
final class Carried {
	private static final String TIER = "machine_tier";
	private static final String FUEL = "machine_fuel_ms";

	private Carried() {
	}

	static ItemStack item(String itemId, int tier, long fuelMs) {
		ItemStack stack = CustomItems.stack(itemId, 1);
		long fuel = Math.max(0, fuelMs);
		if (tier <= 1 && fuel == 0) {
			// As it was bought, so it still stacks with new ones.
			return stack;
		}
		ItemData.editExtra(stack, extra -> {
			extra.putInt(TIER, tier);
			extra.putLong(FUEL, fuel);
		});
		List<Component> lines = new ArrayList<>();
		lines.add(Txt.of("&7Tier &f" + Txt.roman(tier)));
		if (fuel > 0) {
			lines.add(Txt.of("&7Fuel left &f" + Txt.time(fuel / 1000)));
		}
		stack.set(DataComponents.LORE, new ItemLore(lines));
		return stack;
	}

	static int tier(ItemStack stack, int highest) {
		return Math.clamp(ItemData.of(stack).extra().getIntOr(TIER, 1), 1, highest);
	}

	static long fuelMs(ItemStack stack) {
		return Math.max(0, ItemData.of(stack).extra().getLongOr(FUEL, 0));
	}
}
