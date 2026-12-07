package com.civilcraft.mixin.world;

import com.civilcraft.world.protect.Protection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
	/** A dispenser outside a protected place may not empty buckets or light fires into it. */
	@Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
	private void civilcraft$stopAtBorders(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
		if (!Protection.allowsMachine(level, pos.relative(state.getValue(DispenserBlock.FACING)), pos)) {
			ci.cancel();
		}
	}
}
