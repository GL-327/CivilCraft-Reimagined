package com.civilcraft.skills;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Fortune;
import com.civilcraft.gather.GatherBlocks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.gather.Gathering.Harvest;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.Sfx;
import com.civilcraft.world.protect.Protection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/** Perks that act on harvests and catches: bonus fortune, drops that double, items that compact themselves, and the pocket torch. */
final class GatherPerks {
	/** Raw items per compacted item. */
	private static final int COMPACT_AT = 160;
	private static final int CANE_COLUMN_LIMIT = 16;
	private static final int[] SCALE_SEMITONES = {0, 2, 4, 7, 9, 12};

	private static final Map<Item, String> COBBLESTONE = Map.of(Items.COBBLESTONE, "enchanted_cobblestone");
	private static final Map<Item, String> WHEAT = Map.of(Items.WHEAT, "enchanted_wheat");
	private static final Map<Item, String> LOGS = Map.of(Items.OAK_LOG, "enchanted_oak", Items.SPRUCE_LOG, "enchanted_spruce");
	private static final Map<Item, String> FISH = Map.of(Items.COD, "enchanted_cod", Items.SALMON, "enchanted_salmon");
	private static final List<Item> SEEDS = List.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS);

	private static final Map<UUID, Long> TORCH_READY = new HashMap<>();
	private static final Map<UUID, Integer> NOTES = new HashMap<>();

	private GatherPerks() {
	}

	static void init() {
		Gathering.addFortune(GatherPerks::bonusFortune);
		Gathering.HARVEST.register(GatherPerks::harvested);
		Gathering.HARVEST.register(Gathering.LATE, harvest -> {
			compact(harvest.player(), Perk.PEBBLE_POCKETS, COBBLESTONE, harvest.kind() == Gathering.Kind.MINING, harvest.drops());
			compact(harvest.player(), Perk.WHEAT_POCKETS, WHEAT, harvest.kind() == Gathering.Kind.FARMING, harvest.drops());
			compact(harvest.player(), Perk.LOG_POCKETS, LOGS, harvest.kind() == Gathering.Kind.FORAGING, harvest.drops());
		});
		Gathering.BROKEN.register(broken -> {
			if (broken.state().is(BlockTags.LEAVES) && Perks.has(broken.player(), Perk.SAPLING_SENSE)) {
				for (ItemStack drop : broken.drops()) {
					if (drop.is(ItemTags.SAPLINGS)) {
						drop.setCount(Fortune.scale(drop.getCount(), Perk.SAPLING_SENSE.value(), broken.player().getRandom().nextDouble()));
					}
				}
			}
		});
		Fishing.CATCH.register(GatherPerks::caught);
		Fishing.CATCH.register(Gathering.LATE, fish -> compact(fish.player(), Perk.FISH_POCKETS, FISH, true, fish.loot()));
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
			player instanceof ServerPlayer serverPlayer && pocketTorch(serverPlayer, hit) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		ServerPlayerEvents.LEAVE.register(player -> {
			TORCH_READY.remove(player.getUUID());
			NOTES.remove(player.getUUID());
		});
	}

	private static double bonusFortune(Harvest harvest) {
		double points = 0;
		for (Perk perk : Skills.data(harvest.player()).chosen()) {
			Predicate<Harvest> on = perk.fortuneOn();
			if (on != null && on.test(harvest)) {
				points += perk.value();
			}
		}
		return points;
	}

	private static void harvested(Harvest harvest) {
		ServerPlayer player = harvest.player();
		SkillData data = Skills.data(player);
		for (Perk perk : data.chosen()) {
			Predicate<Harvest> twice = perk.twiceOn();
			if (twice != null && twice.test(harvest) && player.getRandom().nextDouble() * 100 < perk.value()) {
				Fortune.twice(harvest.drops(), player.getRandom());
				break;
			}
		}
		switch (harvest.kind()) {
			case MINING -> {
				if (GatherBlocks.isOre(harvest.state())) {
					Perks.startBuff(player, Perk.STRIKE_SPARK);
				}
			}
			case FARMING -> farmed(player, data, harvest);
			case FORAGING -> {
				ServerLevel level = player.level();
				BlockPos pos = harvest.pos();
				if (!level.getBlockState(pos.above()).is(BlockTags.LOGS) && GatherBlocks.treeHeight(level, pos) >= 3) {
					Perks.startBuff(player, Perk.LUMBER_LEGS);
				}
			}
		}
	}

	private static void farmed(ServerPlayer player, SkillData data, Harvest harvest) {
		if (data.has(Perk.SEED_SAVER)) {
			for (ItemStack drop : harvest.drops()) {
				if (SEEDS.contains(drop.getItem())) {
					drop.setCount(Fortune.scale(drop.getCount(), Perk.SEED_SAVER.value(), player.getRandom().nextDouble()));
				}
			}
		}
		if (data.has(Perk.HARVEST_SONG)) {
			int step = NOTES.merge(player.getUUID(), 1, Integer::sum) % SCALE_SEMITONES.length;
			float pitch = (float) Math.pow(2, SCALE_SEMITONES[step] / 12.0);
			Sfx.play(player.level(), player.position(), SoundEvents.NOTE_BLOCK_HARP.value(), 0.35f, pitch);
		}
		Block block = harvest.state().getBlock();
		if ((block == Blocks.SUGAR_CANE || block == Blocks.CACTUS) && data.has(Perk.CANE_CUTTER)) {
			cutColumn(player, harvest.pos(), block);
		}
	}

	/** Top first, so every block is broken by the player and counts, instead of falling when the one below it goes. */
	private static void cutColumn(ServerPlayer player, BlockPos base, Block block) {
		List<BlockPos> column = new ArrayList<>();
		ServerLevel level = player.level();
		BlockPos pos = base.above();
		while (column.size() < CANE_COLUMN_LIMIT && level.getBlockState(pos).is(block)) {
			column.add(pos);
			pos = pos.above();
		}
		for (int i = column.size() - 1; i >= 0; i--) {
			if (Protection.allow(player, Protection.Action.BREAK, column.get(i))) {
				Gathering.breakFor(player, column.get(i));
			}
		}
	}

	private static void caught(Fishing.Catch fish) {
		ServerPlayer player = fish.player();
		SkillData data = Skills.data(player);
		if (data.has(Perk.LUCKY_LINE) && player.getRandom().nextDouble() * 100 < Perk.LUCKY_LINE.value()) {
			Fortune.twice(fish.loot(), player.getRandom());
		}
		FishingHook hook = fish.hook();
		if (hook != null && fish.treasure() && data.has(Perk.BAIT_SAVER) && player.getRandom().nextDouble() * 100 < Perk.BAIT_SAVER.value()) {
			ServerLevel level = player.level();
			LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, hook.position())
				.withParameter(LootContextParams.TOOL, player.getMainHandItem())
				.withParameter(LootContextParams.THIS_ENTITY, hook)
				.withLuck(player.getLuck())
				.create(LootContextParamSets.FISHING);
			fish.loot().addAll(level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_TREASURE).getRandomItems(params));
		}
	}

	/**
	 * Takes the compactable items out of the drops into the player's counter, and hands over a compacted item for each
	 * 160. Nothing happens until the compacted item exists, so a catalog without it just keeps the raw drops.
	 */
	private static void compact(ServerPlayer player, Perk perk, Map<Item, String> table, boolean applies, List<ItemStack> drops) {
		SkillData data = Skills.data(player);
		if (!applies || !data.has(perk)) {
			return;
		}
		for (Iterator<ItemStack> it = drops.iterator(); it.hasNext(); ) {
			ItemStack drop = it.next();
			String id = table.get(drop.getItem());
			if (id == null || !CustomItems.exists(id)) {
				continue;
			}
			int count = data.pockets.merge(id, drop.getCount(), Integer::sum);
			it.remove();
			while (count >= COMPACT_AT) {
				Gathering.give(player, CustomItems.stack(id, 1));
				count -= COMPACT_AT;
			}
			data.pockets.put(id, count);
		}
		Profiles.of(player).markDirty();
	}

	/** Sneak and right-click an empty hand on the side of a block. */
	private static boolean pocketTorch(ServerPlayer player, BlockHitResult hit) {
		if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || !hit.getDirection().getAxis().isHorizontal() || !Perks.has(player, Perk.POCKET_TORCH)) {
			return false;
		}
		ServerLevel level = player.level();
		BlockPos wall = hit.getBlockPos();
		BlockPos spot = wall.relative(hit.getDirection());
		BlockState torch = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, hit.getDirection());
		// Things that open a menu on use keep doing that.
		if (level.getBlockState(wall).getMenuProvider(level, wall) != null || !level.getBlockState(spot).canBeReplaced() || !torch.canSurvive(level, spot)
			|| !Protection.allow(player, Protection.Action.PLACE, spot)) {
			return false;
		}
		long now = Tasks.tick();
		long ready = TORCH_READY.getOrDefault(player.getUUID(), 0L);
		if (now < ready) {
			Sfx.play(level, player.position(), SoundEvents.UI_BUTTON_CLICK.value(), 0.3f, 0.6f);
			Txt.actionBar(player, "&7Pocket Torch ready in " + Txt.time((ready - now) / 20 + 1));
			return false;
		}
		TORCH_READY.put(player.getUUID(), now + (long) (Perk.POCKET_TORCH.value() * 20));
		level.setBlock(spot, torch, 3);
		torch.getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, spot, sound.value(), SoundSource.BLOCKS, 1f, 1f));
		return true;
	}
}
