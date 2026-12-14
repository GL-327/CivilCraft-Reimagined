package com.civilcraft.mixin;

import com.civilcraft.stats.Fed;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hunger is removed, so eating food never adds saturation or vanilla burst healing; instead it grants a small HP heal.
 * Other consume effects (such as golden apple absorption or stew effects) still run normally through Consumable.
 */
@Mixin(FoodProperties.class)
abstract class FoodPropertiesMixin {
	@WrapOperation(method = "onConsume",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V"))
	private void civilcraft$healInsteadOfFeed(FoodData foodData, FoodProperties properties, Operation<Void> original,
		Level level, LivingEntity user, ItemStack stack, Consumable consumable) {
		if (user instanceof ServerPlayer player) {
			Fed.onEatFood(player, stack, properties);
		} else {
			original.call(foodData, properties);
		}
	}
}
