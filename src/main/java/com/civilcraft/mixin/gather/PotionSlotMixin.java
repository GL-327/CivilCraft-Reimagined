package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Alchemy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The output slots of the brewing stand menu. */
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$PotionSlot")
abstract class PotionSlotMixin {
	@Inject(method = "onTake", at = @At("HEAD"))
	private void civilcraft$taken(Player player, ItemStack carried, CallbackInfo ci) {
		if (player instanceof ServerPlayer serverPlayer) {
			Alchemy.taken(serverPlayer, carried);
		}
	}
}
