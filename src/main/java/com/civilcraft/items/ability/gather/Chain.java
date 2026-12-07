package com.civilcraft.items.ability.gather;

import com.civilcraft.core.Tasks;
import com.civilcraft.gather.Gathering;
import com.civilcraft.items.CustomItems;
import com.civilcraft.world.protect.Protection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Breaks a list of blocks for a player one after another. Doing it on later ticks keeps the extra breaks out of the loot
 * table call of the block that started them, and gives the vein, tree and sweep their visible pace.
 */
public final class Chain {
	private static boolean breaking;
	private static boolean pickUp;
	private static boolean ready;

	private Chain() {
	}

	public static void init() {
		if (ready) {
			return;
		}
		ready = true;
		// After collections and fortune have seen the drops: a sweep hands them straight to the player.
		Gathering.HARVEST.register(Gathering.LATE, harvest -> {
			if (breaking && pickUp) {
				harvest.drops().forEach(stack -> Gathering.give(harvest.player(), stack));
				harvest.drops().clear();
			}
		});
	}

	/** True while a chained break runs, so a harvest it causes does not start another chain. */
	public static boolean active() {
		return breaking;
	}

	/**
	 * @param toolId the custom item that has to stay in the main hand, or null for effects that need no tool
	 * @param valid whether a block is still worth breaking when its turn comes
	 * @param before runs just before each block breaks, while it is still there
	 */
	public static void breakAll(ServerPlayer player, @Nullable String toolId, List<BlockPos> targets, int gapTicks, boolean collect,
		Predicate<BlockState> valid, Consumer<BlockPos> before) {
		ServerLevel level = player.level();
		for (int i = 0; i < targets.size(); i++) {
			BlockPos pos = targets.get(i);
			Tasks.later(gapTicks * (i + 1), () -> breakOne(player, level, toolId, pos, collect, valid, before));
		}
	}

	private static void breakOne(ServerPlayer player, ServerLevel level, @Nullable String toolId, BlockPos pos, boolean collect,
		Predicate<BlockState> valid, Consumer<BlockPos> before) {
		if (!player.isAlive() || player.level() != level || Tasks.server().getPlayerList().getPlayer(player.getUUID()) != player) {
			return;
		}
		if (toolId != null && !toolId.equals(CustomItems.idOf(player.getMainHandItem()))) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		if (!valid.test(state) || !Protection.allow(player, Protection.Action.BREAK, pos)) {
			return;
		}
		before.accept(pos);
		breaking = true;
		pickUp = collect;
		try {
			Gathering.breakFor(player, pos);
		} finally {
			breaking = false;
			pickUp = false;
		}
	}
}
