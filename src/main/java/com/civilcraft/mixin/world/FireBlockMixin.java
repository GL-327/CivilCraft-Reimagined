package com.civilcraft.mixin.world;

import com.civilcraft.world.protect.Protection;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fire neither spreads into a protected place nor burns its blocks away. A fire lit there simply keeps burning where it is. */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {
	@Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
	private void civilcraft$spareProtectedBlocks(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo ci) {
		if (level instanceof ServerLevel server && !Protection.allowsExplosion(server, pos)) {
			ci.cancel();
		}
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
	private boolean civilcraft$noSpread(ServerLevel level, BlockPos target, BlockState fire, int flags, Operation<Boolean> original,
		@Local(argsOnly = true) BlockPos burning) {
		return (target.equals(burning) || Protection.allowsExplosion(level, target)) && original.call(level, target, fire, flags);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean civilcraft$noSpreadUpdate(ServerLevel level, BlockPos target, BlockState fire, Operation<Boolean> original,
		@Local(argsOnly = true) BlockPos burning) {
		return (target.equals(burning) || Protection.allowsExplosion(level, target)) && original.call(level, target, fire);
	}
}
