package com.civilcraft.world.nether;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

/**
 * What the chests of the Nether hold on top of what they always held, and what piglins hand over for gold. A fortress
 * keeps what its blazes shed and something to drink. A bastion keeps tusks and now and then a Furnace Core. A piglin
 * with gold in its hand sometimes pays in a Coolant Flask or a pinch of Soul Ash.
 */
final class NetherLoot {
	/** One line of a pool: the item, how many, and its weight against the others. */
	private record Line(String item, int min, int max, int weight) {
	}

	private NetherLoot() {
	}

	static void init() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!source.isBuiltin() || !key.identifier().getNamespace().equals("minecraft")) {
				return;
			}
			String path = key.identifier().getPath();
			if (path.equals("chests/nether_bridge")) {
				table.withPool(pool(4, new Line("kiln_scale", 3, 8, 3), new Line("coolant_flask", 1, 3, 3), new Line("soul_ash", 2, 6, 2), new Line("furnace_core", 1, 1, 1)));
			} else if (path.startsWith("chests/bastion_")) {
				table.withPool(pool(4, new Line("razor_tusk", 3, 8, 4), new Line("coolant_flask", 1, 2, 2), new Line("furnace_core", 1, 2, 2)));
			} else if (path.equals("chests/ruined_portal")) {
				table.withPool(pool(3, new Line("coolant_flask", 1, 2, 1)));
			} else if (path.equals("gameplay/piglin_bartering")) {
				table.withPool(pool(12, new Line("coolant_flask", 1, 2, 2), new Line("soul_ash", 1, 4, 1)));
			}
		});
	}

	private static Holder<ContextIntProvider> exactly(int value) {
		return Holder.direct(new ConstantValue(value));
	}

	/** One roll among the lines and {@code nothing}, the weight of coming up empty. */
	private static LootPool.Builder pool(int nothing, Line... lines) {
		LootPool.Builder pool = LootPool.lootPool().setRolls(exactly(1)).add(EmptyLootItem.emptyItem().setWeight(nothing));
		for (Line line : lines) {
			CustomItem item = CustomItems.find(line.item);
			if (item != null) {
				pool.add(LootItem.lootTableItem(item.item()).setWeight(line.weight).apply(SetItemCountFunction.setCount(Holder.direct(new UniformGenerator(exactly(line.min), exactly(line.max))))));
			}
		}
		return pool;
	}
}
