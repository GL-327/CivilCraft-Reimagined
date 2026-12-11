package com.civilcraft.mixin.gather;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.enchant.CustomEnchantSupport;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets CivilCraft custom gear match vanilla and CivilCraft enchantments at enchanting tables, anvils and {@code /enchant}. */
@Mixin(Enchantment.class)
abstract class EnchantmentMixin {
	@Inject(method = "isSupportedItem", at = @At("HEAD"), cancellable = true)
	private void civilcraft$customSupported(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (CustomItems.of(stack) != null) {
			cir.setReturnValue(CustomEnchantSupport.supports((Enchantment) (Object) this, stack));
		}
	}

	@Inject(method = "isPrimaryItem", at = @At("HEAD"), cancellable = true)
	private void civilcraft$customPrimary(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (CustomItems.of(stack) != null) {
			cir.setReturnValue(CustomEnchantSupport.isPrimary((Enchantment) (Object) this, stack));
		}
	}
}
