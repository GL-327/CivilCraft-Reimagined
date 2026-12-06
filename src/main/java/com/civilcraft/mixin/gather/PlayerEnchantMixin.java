package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Enchanting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerEnchantMixin {
	/** Only the enchanting table calls this, and it does so before it takes the lapis, so listeners can still adjust the payment. */
	@Inject(method = "onEnchantmentPerformed", at = @At("HEAD"))
	private void civilcraft$enchanted(ItemStack stack, int levelsSpent, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && player.containerMenu instanceof EnchantmentMenu menu && levelsSpent >= 1 && levelsSpent <= menu.costs.length) {
			Enchanting.TABLE.invoker().enchanted(player, menu.costs[levelsSpent - 1], levelsSpent);
		}
	}
}
