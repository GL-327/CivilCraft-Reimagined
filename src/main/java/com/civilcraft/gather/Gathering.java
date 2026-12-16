package com.civilcraft.gather;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Ids;
import com.civilcraft.items.enchant.Tether;
import com.civilcraft.stats.PlayerStats;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Ore, stone, log and crop harvesting. A harvest counts only when a player broke a block they did not place (crops:
 * only when fully grown); pistons, explosions, fluids and every other non-player break never count.
 *
 * <p>The drops are taken from the block's loot table before they spawn: the player's fortune stat is applied first,
 * then {@link #HARVEST} listeners may add, multiply or remove drops. Listeners that take items away (compaction)
 * belong in the {@link #LATE} phase so collection trackers in the default phase still see everything.
 */
public final class Gathering {
	public enum Kind {
		MINING(Stat.MINING_FORTUNE), FARMING(Stat.FARMING_FORTUNE), FORAGING(Stat.FORAGING_FORTUNE);

		public final Stat fortune;

		Kind(Stat fortune) {
			this.fortune = fortune;
		}
	}

	/** {@code drops} is the live list that will be spawned; change it freely. */
	public record Harvest(ServerPlayer player, Kind kind, BlockState state, BlockPos pos, ItemStack tool, List<ItemStack> drops) {
	}

	/** Any block a player broke that rolled its loot table, farmable or not (leaves, glass, dirt). */
	public record Broken(ServerPlayer player, BlockState state, BlockPos pos, ItemStack tool, List<ItemStack> drops) {
	}

	@FunctionalInterface
	public interface HarvestListener {
		void harvested(Harvest harvest);
	}

	@FunctionalInterface
	public interface BrokenListener {
		void broken(Broken broken);
	}

	public static final Identifier LATE = Ids.of("late");

	public static final Event<HarvestListener> HARVEST = EventFactory.createArrayBacked(HarvestListener.class, listeners -> harvest -> {
		for (HarvestListener listener : listeners) {
			try {
				listener.harvested(harvest);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Harvest listener failed", e);
			}
		}
	});

	public static final Event<BrokenListener> BROKEN = EventFactory.createArrayBacked(BrokenListener.class, listeners -> broken -> {
		for (BrokenListener listener : listeners) {
			try {
				listener.broken(broken);
			} catch (RuntimeException e) {
				CivilCraft.LOGGER.error("Block break listener failed", e);
			}
		}
	});

	static {
		HARVEST.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
	}

	/** The break being processed: the loot table runs inside the same call, after the block is already gone. */
	private record Pending(ServerPlayer player, BlockPos pos, boolean placed) {
	}

	private static final List<ToDoubleFunction<Harvest>> FORTUNE_SOURCES = new ArrayList<>();

	private static @Nullable Pending pending;

	private Gathering() {
	}

	public static void init() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			begin(player, pos, state);
			return true;
		});
		PlayerBlockBreakEvents.CANCELED.register((level, player, pos, state, blockEntity) -> clearPending());
		LootTableEvents.MODIFY_DROPS.register(Gathering::onDrops);
		Fishing.init();
	}

	/** Clears the active block-break context once destroyBlock completes. */
	public static void clearPending() {
		pending = null;
	}

	/** Extra fortune points a source grants on a particular harvest, on top of the player's fortune stat. */
	public static void addFortune(ToDoubleFunction<Harvest> source) {
		FORTUNE_SOURCES.add(source);
	}

	public static double fortune(Harvest harvest) {
		double total = PlayerStats.get(harvest.player(), harvest.kind().fortune);
		for (ToDoubleFunction<Harvest> source : FORTUNE_SOURCES) {
			total += source.applyAsDouble(harvest);
		}
		return total;
	}

	/** Breaks a block as if the player had, with its drops, so extra blocks of a harvest count like the first one. */
	public static boolean breakFor(ServerPlayer player, BlockPos pos) {
		ServerLevel level = player.level();
		BlockState state = level.getBlockState(pos);
		begin(player, pos, state);
		boolean broken = level.destroyBlock(pos, true, player);
		pending = null;
		return broken;
	}

	/** Puts the stack in the inventory, or on the ground at the player's feet when it does not fit. */
	public static void give(ServerPlayer player, ItemStack stack) {
		// Some things arrive a moment after they were earned. A pack that has already been saved would swallow them.
		if (!player.hasDisconnected() && !player.isRemoved()) {
			player.getInventory().add(stack);
		}
		if (!stack.isEmpty()) {
			player.spawnAtLocation(player.level(), stack);
		}
	}

	private static void begin(Player player, BlockPos pos, BlockState state) {
		if (!(player instanceof ServerPlayer sp) || sp.isCreative()) {
			pending = null;
			return;
		}
		boolean placed = GatherBlocks.tracksPlacement(state) && PlacedBlocks.isPlaced(sp.level(), pos);
		pending = new Pending(sp, pos.immutable(), placed);
	}

	private static void onDrops(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		Pending current = pending;
		if (current == null || !(context.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player) || player != current.player()) {
			return;
		}
		BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
		Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
		if (state == null || origin == null || !BlockPos.containing(origin).equals(current.pos())) {
			return;
		}
		// One evaluation per break: a block with a second loot table (doors, beds) must not pay twice.
		pending = null;
		ItemStack tool = context.getOptional(LootContextParams.TOOL) instanceof ItemStack stack ? stack : ItemStack.EMPTY;
		BROKEN.invoker().broken(new Broken(player, state, current.pos(), tool, drops));

		Kind kind = GatherBlocks.kindOf(state);
		if (kind == null || current.placed() || !GatherBlocks.mature(state)) {
			Tether.take(player, tool, drops);
			return;
		}
		Harvest harvest = new Harvest(player, kind, state, current.pos(), tool, drops);
		// Silk touch hands back the block itself, which is not a yield to multiply (and re-placing it pays nothing).
		if (!(kind == Kind.MINING && hasSilkTouch(tool))) {
			Fortune.apply(drops, fortune(harvest), context.getRandom());
		}
		HARVEST.invoker().harvested(harvest);
		Tether.take(player, tool, drops);
	}

	/** Silk touch and a smelter's touch never work together, so whichever sits on a tool alongside it is ignored. */
	public static boolean hasSilkTouch(ItemStack tool) {
		for (Holder<Enchantment> enchantment : tool.getEnchantments().keySet()) {
			if (enchantment.is(Enchantments.SILK_TOUCH)) {
				return true;
			}
		}
		return false;
	}
}
