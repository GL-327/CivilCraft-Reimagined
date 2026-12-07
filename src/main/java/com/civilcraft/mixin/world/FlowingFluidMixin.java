package com.civilcraft.mixin.world;

import com.civilcraft.world.protect.Protection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
	/** Water and lava poured next to a protected place stop at its edge, like a piston's push does. */
	@Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
	private void civilcraft$stopAtBorders(LevelAccessor level, BlockPos to, BlockState state, Direction direction, FluidState fluid, CallbackInfo ci) {
		if (level instanceof ServerLevel server && !Protection.allowsMachine(server, to, to.relative(direction.getOpposite()))) {
			ci.cancel();
		}
	}
}
