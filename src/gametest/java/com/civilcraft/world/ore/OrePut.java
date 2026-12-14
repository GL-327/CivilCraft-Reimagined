package com.civilcraft.world.ore;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Puts a void ore down by hand for a test, the way the generator does: the block a client sees and the mark that makes it ore. */
public final class OrePut {
	private OrePut() {
	}

	public static void put(ServerLevel level, BlockPos pos, VoidOre ore) {
		level.setBlockAndUpdate(pos, VoidOres.skin(ore));
		VoidOres.mark(level.getChunkAt(pos), pos, ore);
	}
}
