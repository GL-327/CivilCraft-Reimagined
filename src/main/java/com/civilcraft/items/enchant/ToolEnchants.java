package com.civilcraft.items.enchant;

import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Fortune;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.ItemKind;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The gathering enchants: Smelter's Touch, Bumper Crop and Treasure Lure. */
public final class ToolEnchants {
	private static final Map<Item, Item> SMELTED = Map.of(
		Items.RAW_IRON, Items.IRON_INGOT,
		Items.RAW_GOLD, Items.GOLD_INGOT,
		Items.RAW_COPPER, Items.COPPER_INGOT);

	private ToolEnchants() {
	}

	static void init() {
		Gathering.HARVEST.register(ToolEnchants::harvest);
		Fishing.CATCH.register(ToolEnchants::caught);
	}

	private static void harvest(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		if (harvest.kind() == Gathering.Kind.MINING && StackEnchants.level(harvest.tool(), "smelters_touch") > 0) {
			boolean smelted = false;
			for (ItemStack drop : harvest.drops()) {
				Item result = SMELTED.get(drop.getItem());
				if (result != null) {
					harvest.drops().set(harvest.drops().indexOf(drop), new ItemStack(result, drop.getCount()));
					smelted = true;
				}
			}
			if (smelted) {
				level.sendParticles(ParticleTypes.FLAME, harvest.pos().getX() + 0.5, harvest.pos().getY() + 0.6, harvest.pos().getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.02);
				level.playSound(null, harvest.pos(), SoundEvents.FIRECHARGE_USE, player.getSoundSource(), 0.4f, 1.4f);
			}
		}
		int crop = harvest.kind() == Gathering.Kind.FARMING ? StackEnchants.level(harvest.tool(), "bumper_crop") : 0;
		if (crop > 0 && player.getRandom().nextDouble() * 100 < Enchants.get("bumper_crop").value(crop)) {
			Fortune.twice(harvest.drops(), player.getRandom());
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, harvest.pos().getX() + 0.5, harvest.pos().getY() + 0.5, harvest.pos().getZ() + 0.5, 10, 0.4, 0.3, 0.4, 0.05);
		}
	}

	private static void caught(Fishing.Catch fish) {
		ServerPlayer player = fish.player();
		ItemStack rod = rod(player);
		int level = StackEnchants.level(rod, "treasure_lure");
		if (level > 0 && !fish.treasure() && !fish.lava() && player.getRandom().nextDouble() * 100 < Enchants.get("treasure_lure").value(level)) {
			List<ItemStack> treasure = Fishing.rollTreasure(player, rod);
			if (!treasure.isEmpty()) {
				fish.loot().clear();
				fish.loot().addAll(treasure);
			}
		}
	}

	/** The extra percent on sea and lava creature drops from the player's rod. Whatever drops those creatures multiplies its drop chances by this. */
	public static double creatureDropPercent(ServerPlayer player) {
		int level = StackEnchants.level(rod(player), "treasure_lure");
		return level == 0 ? 0 : Enchants.get("treasure_lure").extra(level);
	}

	private static ItemStack rod(ServerPlayer player) {
		ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
		return StackEnchants.kinds(main).contains(ItemKind.FISHING_ROD) ? main : player.getItemInHand(InteractionHand.OFF_HAND);
	}
}
