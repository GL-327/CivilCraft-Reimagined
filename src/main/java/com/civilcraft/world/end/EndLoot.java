package com.civilcraft.world.end;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Loot;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

/**
 * What the outer islands hold on top of what they always held. End city chests keep shards, bolts and pith and now and then
 * a flask. End stone mined on any island but the main one sometimes comes up fused into Seam Glass, and chorus that is broken
 * gives up its dry pith. Nothing here changes terrain.
 */
final class EndLoot {
	/** The chance a block of outer end stone has a vein of glass in it. */
	static final double SEAM_CHANCE = 0.008;
	static final double PITH_CHANCE = 0.25;

	private record Line(String item, int min, int max, int weight) {
	}

	private EndLoot() {
	}

	static void init() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!End.enabled() || !source.isBuiltin() || !key.identifier().getNamespace().equals("minecraft") || !key.identifier().getPath().equals("chests/end_city_treasure")) {
				return;
			}
			table.withPool(pool(3, new Line("hollow_shard", 3, 9, 4), new Line("anchor_bolt", 2, 5, 3), new Line("chorus_pith", 4, 10, 3),
				new Line("tether_flask", 1, 2, 2), new Line("seam_glass", 1, 2, 1)));
		});
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
			if (!End.enabled() || world.dimension() != Level.END || !(world instanceof ServerLevel level) || !(player instanceof ServerPlayer)) {
				return;
			}
			if (state.is(Blocks.END_STONE) && End.zone(level, pos).outer() && level.getRandom().nextDouble() < SEAM_CHANCE) {
				give(level, pos, "seam_glass", 1);
			} else if ((state.is(Blocks.CHORUS_PLANT) || state.is(Blocks.CHORUS_FLOWER)) && level.getRandom().nextDouble() < PITH_CHANCE) {
				give(level, pos, "chorus_pith", 1 + level.getRandom().nextInt(2));
			}
		});
	}

	private static void give(ServerLevel level, net.minecraft.core.BlockPos pos, String id, int count) {
		ItemStack stack = Loot.resolve(id, count);
		if (stack != null) {
			level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
		}
	}

	private static Holder<ContextIntProvider> exactly(int value) {
		return Holder.direct(new ConstantValue(value));
	}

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
