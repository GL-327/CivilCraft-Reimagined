package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Alchemy;
import com.civilcraft.skills.PotionPerks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrewingStandBlockEntity.class)
abstract class BrewingStandMixin {
	/** The server thread runs one stand at a time, so the tick's starting state can wait in a field. */
	private static int civilcraft$brewTimeBefore;

	/** Bottles the recipe changed are marked; a bottle that was only sitting there keeps no mark and pays nothing. */
	@WrapOperation(method = "doBrew", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;set(ILjava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
	private static Object civilcraft$markBrewed(NonNullList<ItemStack> items, int slot, Object result, Operation<Object> original) {
		if (result instanceof ItemStack brewed && brewed != items.get(slot)) {
			Alchemy.markBrewed(brewed);
		}
		return original.call(items, slot, result);
	}

	@Inject(method = "serverTick", at = @At("HEAD"))
	private static void civilcraft$tickStart(ServerLevel level, BlockPos pos, BlockState state, BrewingStandBlockEntity entity, CallbackInfo ci) {
		civilcraft$brewTimeBefore = ((BrewingStandAccessor) entity).civilcraft$brewTime();
	}

	@Inject(method = "serverTick", at = @At("TAIL"))
	private static void civilcraft$tickEnd(ServerLevel level, BlockPos pos, BlockState state, BrewingStandBlockEntity entity, CallbackInfo ci) {
		PotionPerks.brewTicked(level, pos, (BrewingStandAccessor) entity, civilcraft$brewTimeBefore);
	}
}
