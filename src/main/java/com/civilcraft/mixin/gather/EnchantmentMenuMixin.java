package com.civilcraft.mixin.gather;

import com.civilcraft.items.enchant.LevelCaps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The table past level 30: an outer ring of shelves raises the costs to 90, and a cost over 30 lifts vanilla enchants past their maximum. */
@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
	@Shadow
	@Final
	private DataSlot enchantmentSeed;

	@WrapOperation(method = "lambda$slotsChanged$0", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentCost(Lnet/minecraft/util/RandomSource;IILnet/minecraft/world/item/ItemStack;)I"))
	private int civilcraft$cost(RandomSource random, int slot, int shelves, ItemStack stack, Operation<Integer> original,
		@Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos table) {
		int power = shelves < LevelCaps.VANILLA_SHELVES ? shelves : LevelCaps.power(shelves, LevelCaps.outerShelves(level, table));
		if (power <= LevelCaps.VANILLA_SHELVES || !stack.has(DataComponents.ENCHANTABLE)) {
			return original.call(random, slot, shelves, stack);
		}
		int eight = random.nextInt(8);
		return LevelCaps.cost(slot, power, eight, random.nextInt(power + 1));
	}

	/** The pool is always drawn as at cost 30, where every vanilla enchant can still appear; the level is lifted after. */
	@ModifyArg(method = "getEnchantmentList", index = 2, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;selectEnchantment(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;ILjava/util/stream/Stream;)Ljava/util/List;"))
	private int civilcraft$poolCost(int cost) {
		return Math.min(cost, LevelCaps.VANILLA_COST);
	}

	@Inject(method = "getEnchantmentList", at = @At("RETURN"), cancellable = true)
	private void civilcraft$overMax(RegistryAccess registries, ItemStack stack, int slot, int cost, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
		if (cost > LevelCaps.VANILLA_COST && !stack.is(Items.BOOK)) {
			cir.setReturnValue(LevelCaps.raise(cir.getReturnValue(), cost, (long) enchantmentSeed.get() + slot));
		}
	}
}
