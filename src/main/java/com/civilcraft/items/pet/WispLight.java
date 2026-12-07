package com.civilcraft.items.pet;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Lantern Wisp's glow: a light block shown to its owner only, at their head, sent as a block update and put back to
 * the real block when they move on. Nothing is placed in the world.
 */
final class WispLight {
	private static final BlockState LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12);
	private static final Map<UUID, BlockPos> SHOWN = new HashMap<>();

	private WispLight() {
	}

	static void update(ServerPlayer player, boolean on) {
		if (!on) {
			clear(player);
			return;
		}
		BlockPos head = BlockPos.containing(player.getEyePosition());
		BlockPos last = SHOWN.get(player.getUUID());
		if (head.equals(last)) {
			return;
		}
		clear(player);
		if (player.level().getBlockState(head).isAir()) {
			player.connection.send(new ClientboundBlockUpdatePacket(head, LIGHT));
			SHOWN.put(player.getUUID(), head);
		}
	}

	/** Puts the real block back where the light was shown. */
	static void clear(ServerPlayer player) {
		BlockPos last = SHOWN.remove(player.getUUID());
		if (last != null) {
			player.connection.send(new ClientboundBlockUpdatePacket(last, player.level().getBlockState(last)));
		}
	}
}
