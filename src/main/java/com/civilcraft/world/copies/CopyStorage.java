package com.civilcraft.world.copies;

import com.civilcraft.core.text.Txt;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** A copy is cut off from home, so nothing there can reach the storage that lives at home: no ender chests and no backpack. */
public final class CopyStorage {
	private CopyStorage() {
	}

	static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel world) || Copies.of(world) == null) {
				return InteractionResult.PASS;
			}
			if (world.getBlockState(hit.getBlockPos()).is(Blocks.ENDER_CHEST) || sp.getItemInHand(hand).is(Items.ENDER_CHEST)) {
				blocked(sp);
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}

	private static void blocked(ServerPlayer player) {
		Txt.actionBar(player, "&cThe copy is cut off from home. Nothing here reaches your storage.");
	}

	/** Refuses with a message when this person is in a copy. True means the storage must stay shut. */
	public static boolean refuse(ServerPlayer player) {
		if (Copies.of(player.level()) == null) {
			return false;
		}
		blocked(player);
		return true;
	}
}
