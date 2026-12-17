package com.civilcraft.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a player takes out of a furnace counts towards research as coming by it: smelted ingots are earned at the furnace. */
@Mixin(FurnaceResultSlot.class)
abstract class FurnaceResultSlotMixin {
	@Shadow
	@Final
	private Player player;

	@Shadow
	private int removeCount;

	@Inject(method = "checkTakeAchievements", at = @At("HEAD"))
	private void civilcraft$tally(ItemStack stack, CallbackInfo ci) {
		String id = com.civilcraft.items.CustomItems.idOf(stack);
		if (player instanceof ServerPlayer taker && removeCount > 0 && id != null) {
			com.civilcraft.research.Tally.add(taker, id, removeCount);
		}
	}
}
