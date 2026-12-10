package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Enchanting;
import com.civilcraft.skills.PotionPerks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The result slot of the grindstone menu (the fourth anonymous class: two containers, then the two input slots, then this). */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
abstract class GrindstoneSlotMixin {
	/** A table level past the maximum pays back only what the maximum would, so grinding never returns more than it cost. */
	@WrapOperation(method = "getExperienceFromItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMinCost(I)I"))
	private int civilcraft$cappedCost(Enchantment enchantment, int level, Operation<Integer> original) {
		return original.call(enchantment, Math.min(level, enchantment.getMaxLevel()));
	}

	@Inject(method = "onTake", at = @At("HEAD"))
	private void civilcraft$begin(Player player, ItemStack carried, CallbackInfo ci) {
		PotionPerks.grindstoneUser = null;
		if (player instanceof ServerPlayer serverPlayer && serverPlayer.containerMenu instanceof GrindstoneMenu menu
			&& (EnchantmentHelper.hasAnyEnchantments(menu.getSlot(0).getItem()) || EnchantmentHelper.hasAnyEnchantments(menu.getSlot(1).getItem()))) {
			PotionPerks.grindstoneUser = serverPlayer;
			Enchanting.DISENCHANTED.invoker().disenchanted(serverPlayer);
		}
	}

	@ModifyArg(method = "lambda$onTake$0", index = 2,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
	private int civilcraft$experience(int amount) {
		return PotionPerks.grindstoneExperience(amount);
	}

	@Inject(method = "onTake", at = @At("RETURN"))
	private void civilcraft$end(Player player, ItemStack carried, CallbackInfo ci) {
		PotionPerks.grindstoneUser = null;
	}
}
