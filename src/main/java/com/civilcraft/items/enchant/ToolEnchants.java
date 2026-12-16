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
import org.jspecify.annotations.Nullable;

/** The gathering enchants: Smelter's Touch, Bumper Crop and Treasure Lure. */
public final class ToolEnchants {
	private static final Map<Item, Item> SMELTED = Map.of(
		Items.RAW_IRON, Items.IRON_INGOT,
		Items.RAW_GOLD, Items.GOLD_INGOT,
		Items.RAW_COPPER, Items.COPPER_INGOT,
		Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP);

	private ToolEnchants() {
	}

	/** The smelted form of a raw drop, or null. Machines that smelt use the same table as the enchant. */
	public static @Nullable Item smelted(Item raw) {
		return SMELTED.get(raw);
	}

	static void init() {
		Gathering.BROKEN.register(ToolEnchants::smelt);
		Gathering.HARVEST.register(ToolEnchants::harvest);
		Fishing.CATCH.register(ToolEnchants::caught);
	}

	/** Runs on every block a player breaks, so an ore the player set down themselves smelts as well. It runs before fortune, which then multiplies the ingots. */
	private static void smelt(Gathering.Broken broken) {
		ServerPlayer player = broken.player();
		if (!(player.level() instanceof ServerLevel level) || StackEnchants.level(broken.tool(), "smelters_touch") <= 0
			|| Gathering.hasSilkTouch(broken.tool())) {
			return;
		}
		boolean smelted = false;
		List<ItemStack> drops = broken.drops();
		for (int i = 0; i < drops.size(); i++) {
			Item result = SMELTED.get(drops.get(i).getItem());
			if (result != null) {
				drops.set(i, new ItemStack(result, drops.get(i).getCount()));
				smelted = true;
			}
		}
		if (smelted) {
			level.sendParticles(ParticleTypes.FLAME, broken.pos().getX() + 0.5, broken.pos().getY() + 0.6, broken.pos().getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.02);
			level.playSound(null, broken.pos(), SoundEvents.FIRECHARGE_USE, player.getSoundSource(), 0.4f, 1.4f);
		}
	}

	private static void harvest(Gathering.Harvest harvest) {
		ServerPlayer player = harvest.player();
		if (!(player.level() instanceof ServerLevel level)) {
			return;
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

	static ItemStack rod(ServerPlayer player) {
		ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
		return StackEnchants.kinds(main).contains(ItemKind.FISHING_ROD) ? main : player.getItemInHand(InteractionHand.OFF_HAND);
	}
}
