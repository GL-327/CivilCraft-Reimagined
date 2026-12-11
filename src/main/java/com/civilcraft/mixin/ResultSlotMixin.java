package com.civilcraft.mixin;

import com.civilcraft.items.TableCrafting;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Taking one of our results pays the full amount from each slot. See {@link TableCrafting}. */
@Mixin(ResultSlot.class)
abstract class ResultSlotMixin {
	@Shadow
	@Final
	private CraftingContainer craftSlots;

	@Inject(method = "onTake", at = @At("HEAD"))
	private void civilcraft$startTake(Player player, ItemStack carried, CallbackInfo ci) {
		if (player instanceof ServerPlayer serverPlayer) {
			TableCrafting.startTake(serverPlayer, craftSlots, carried);
		}
	}

	@Inject(method = "getRemainingItems", at = @At("HEAD"), cancellable = true)
	private void civilcraft$leaveNothing(CraftingInput input, Level level, CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
		if (TableCrafting.leavesNothing()) {
			cir.setReturnValue(NonNullList.withSize(input.size(), ItemStack.EMPTY));
		}
	}

	@Inject(method = "onTake", at = @At("TAIL"))
	private void civilcraft$endTake(Player player, ItemStack carried, CallbackInfo ci) {
		if (player instanceof ServerPlayer serverPlayer) {
			TableCrafting.endTake(serverPlayer, craftSlots);
		}
	}
}
