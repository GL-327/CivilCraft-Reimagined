package com.civilcraft.research;

import com.civilcraft.core.player.Profiles;
import com.civilcraft.gather.Fishing;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.Crafted;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Loot;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * How many of each item a player has come by. Research reads this where it used to take the items, so the tree fills in
 * while a player mines, fights, fishes and crafts and nothing has to be carried to it.
 *
 * <p>A count goes up when an item is made for the player: a block they broke dropped it, a mob they killed did, they fished
 * it up, crafted it or were paid it by a tunnel. Picking a stack up off the ground is none of those, so dropping one and
 * taking it again counts for nothing. Whatever a player is carrying is also counted, once, as the least they must have come
 * by, which covers the ways of getting an item that are not listed here. That cannot be run up either: a stack is still one
 * stack however often it changes hands.
 */
public final class Tally {
	/** Ore that is no use until it is smelted. Mining it counts as coming by the ingot. */
	private static final Map<String, String> SMELTS = Map.of("minecraft:raw_iron", "minecraft:iron_ingot",
		"minecraft:raw_copper", "minecraft:copper_ingot", "minecraft:raw_gold", "minecraft:gold_ingot");

	private Tally() {
	}

	static void init() {
		Gathering.HARVEST.register(harvest -> addAll(harvest.player(), harvest.drops()));
		Fishing.CATCH.register(fish -> addAll(fish.player(), fish.loot()));
		Loot.onDrop(Tally::add);
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim && !(victim instanceof Player)
				&& context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER) instanceof ServerPlayer killer) {
				addAll(killer, drops);
			}
		});
		// Only what the mod's own recipes make. Vanilla recipes turn ingots into blocks and back for as long as anyone likes.
		Crafted.EVENT.register((player, itemId, count) -> {
			if (!itemId.startsWith("minecraft:")) {
				add(player, itemId, count);
			}
		});
	}

	public static void add(ServerPlayer player, ItemStack stack) {
		String id = CustomItems.idOf(stack);
		if (id != null) {
			add(player, id, stack.getCount());
		}
	}

	public static void addAll(ServerPlayer player, Iterable<ItemStack> stacks) {
		for (ItemStack stack : stacks) {
			add(player, stack);
		}
	}

	public static void add(ServerPlayer player, String itemId, long amount) {
		if (amount <= 0 || player.isCreative()) {
			return;
		}
		ResearchData data = Research.data(player);
		data.obtained.merge(itemId, amount, Long::sum);
		String smelted = SMELTS.get(itemId);
		if (smelted != null) {
			data.obtained.merge(smelted, amount, Long::sum);
		}
		Profiles.of(player).markDirty();
		Research.gained(player, itemId);
	}

	/**
	 * How many of what a need asks for this player's team has come by between them. A team's tree is one tree, so what any
	 * member gathers goes towards it.
	 */
	public static long count(ServerPlayer player, String needId) {
		see(player, needId);
		long total = 0;
		for (UUID member : Research.team(player)) {
			total += counted(Profiles.of(member).get(Research.DATA), needId);
		}
		return total;
	}

	/** What one player's record holds towards a need. A need for a log is met by any log, so every entry that fits is added up. */
	static long counted(ResearchData data, String needId) {
		long total = 0;
		for (Map.Entry<String, Long> entry : data.obtained.entrySet()) {
			if (Wood.matches(needId, entry.getKey())) {
				total += entry.getValue();
			}
		}
		return total;
	}

	/** Raises a player's count to what they are carrying, when that is more than is on record. */
	private static void see(ServerPlayer player, String needId) {
		int carried = Research.countItem(player, needId);
		if (carried <= 0) {
			return;
		}
		ResearchData data = Research.data(player);
		long missing = carried - counted(data, needId);
		if (missing > 0) {
			data.obtained.merge(needId, missing, Long::sum);
			Profiles.of(player).markDirty();
		}
	}
}
