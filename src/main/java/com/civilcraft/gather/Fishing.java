package com.civilcraft.gather;

import com.civilcraft.CivilCraft;
import java.util.List;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/**
 * Catches from the water, taken from the fishing loot table before the items fly to the player. Lava fishing rolls its
 * own loot and reports it with {@link #caught} so the same listeners see it.
 */
public final class Fishing {
	/** {@code loot} is the live list that will be spawned; {@code hook} is null for catches that did not come from a vanilla bobber. */
	public record Catch(ServerPlayer player, List<ItemStack> loot, boolean lava, boolean treasure, @Nullable FishingHook hook) {
	}

	@FunctionalInterface
	public interface CatchListener {
		void caught(Catch fish);
	}

	public static final Event<CatchListener> CATCH = EventFactory.createArrayBacked(CatchListener.class, listeners -> fish -> {
		for (CatchListener listener : listeners) {
			try {
				listener.caught(fish);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Fishing listener failed", e);
			}
		}
	});

	static {
		CATCH.addPhaseOrdering(Event.DEFAULT_PHASE, Gathering.LATE);
	}

	/** The treasure table is rolled as part of the main table, just before the main table finishes. */
	private static boolean treasureRolled;

	private Fishing() {
	}

	static void init() {
		LootTableEvents.MODIFY_DROPS.register(Fishing::onLoot);
	}

	/** For lava fishing and anything else that reels in a catch of its own. */
	public static void caught(ServerPlayer player, List<ItemStack> loot, boolean lava, boolean treasure) {
		CATCH.invoker().caught(new Catch(player, loot, lava, treasure, null));
	}

	/** A roll of the vanilla treasure table for a player; leaves the "treasure was rolled" mark as it found it so the next catch is not misread. */
	public static List<ItemStack> rollTreasure(ServerPlayer player, ItemStack rod) {
		ServerLevel level = player.level();
		LootParams params = new LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, player.position())
			.withParameter(LootContextParams.TOOL, rod)
			.withParameter(LootContextParams.THIS_ENTITY, player)
			.create(LootContextParamSets.FISHING);
		boolean before = treasureRolled;
		List<ItemStack> items = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_TREASURE).getRandomItems(params);
		treasureRolled = before;
		return items;
	}

	private static void onLoot(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		if (table.is(BuiltInLootTables.FISHING_TREASURE)) {
			treasureRolled = true;
			return;
		}
		if (!table.is(BuiltInLootTables.FISHING)) {
			return;
		}
		boolean treasure = treasureRolled;
		treasureRolled = false;
		if (context.getOptional(LootContextParams.THIS_ENTITY) instanceof FishingHook hook && hook.getPlayerOwner() instanceof ServerPlayer player) {
			CATCH.invoker().caught(new Catch(player, drops, false, treasure, hook));
		}
	}
}
