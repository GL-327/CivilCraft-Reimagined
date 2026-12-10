package com.civilcraft.items.ability.deepgather;

import com.civilcraft.core.Tasks;
import com.civilcraft.vfx.Fx;
import com.civilcraft.world.protect.Protection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Colours and small helpers the deep gathering kit shares. */
final class Deep {
	static final int AMBER = 0xFFB52E;
	static final int TEAL = 0x7FFFD0;
	static final int MAGENTA = 0xFF5AD8;
	static final int GREEN = 0x70E88C;
	static final int RESIN = 0xE0A030;
	static final int BLUE = 0x58C8FF;

	private Deep() {
	}

	/** A block the player could break by hand: solid, no container, no fluid, not unbreakable, soft enough and not protected. */
	static boolean breakable(ServerPlayer player, ServerLevel level, BlockPos pos, float hardest) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || !state.getFluidState().isEmpty() || state.getBlock() instanceof EntityBlock) {
			return false;
		}
		float hardness = state.getDestroySpeed(level, pos);
		return hardness >= 0 && hardness <= hardest && Protection.allow(player, Protection.Action.BREAK, pos);
	}

	static @Nullable BlockHitResult looking(ServerPlayer player, double range) {
		HitResult hit = player.pick(range, 1f, false);
		return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
	}

	/** Rings that leave a point one after another, out to {@code radius}. */
	static void waves(ServerLevel level, Vec3 centre, double radius, int rgb, int gap, String sprite) {
		int rings = (int) Math.ceil(radius / 4);
		for (int i = 1; i <= rings; i++) {
			double r = Math.min(radius, i * 4.0);
			Tasks.later(i * gap, () -> Fx.ring(level, centre, r, rgb, 14, sprite));
		}
	}

	/** Ticks a wave takes to reach a point {@code distance} blocks from where it started. */
	static int reach(double distance, double perTick) {
		return (int) Math.round(distance / perTick);
	}
}
