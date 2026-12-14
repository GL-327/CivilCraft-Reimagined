package com.civilcraft.mixin.gather;

import com.civilcraft.core.anticheat.OreVeil;
import com.civilcraft.gather.PlacedBlocks;
import com.civilcraft.world.ore.VoidOres;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every block change in the world passes here, so the handler leaves at once for chunks with nothing marked. */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
	@Inject(method = "setBlockState", at = @At("RETURN"))
	private void civilcraft$trackPlaced(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
		BlockState old = cir.getReturnValue();
		if (old != null) {
			PlacedBlocks.changed((LevelChunk) (Object) this, pos, old, state);
			VoidOres.changed((LevelChunk) (Object) this, pos, old, state);
			OreVeil.changed((LevelChunk) (Object) this, pos, old, state);
		}
	}
}
