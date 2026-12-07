package com.civilcraft.mixin.world;

import com.civilcraft.world.season.Seasons;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CropBlock.class)
abstract class CropBlockMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void civilcraft$slowSeason(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (Seasons.skipsGrowth(level, pos, state, random)) {
			ci.cancel();
		}
	}

	@Inject(method = "randomTick", at = @At("TAIL"))
	private void civilcraft$quickSeason(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (Seasons.extraGrowth(level, pos, state, random)) {
			try {
				if (level.getBlockState(pos).is(state.getBlock())) {
					level.getBlockState(pos).randomTick(level, pos, random);
				}
			} finally {
				Seasons.endExtraGrowth();
			}
		}
	}
}
