package com.civilcraft.mixin.world;

import com.civilcraft.world.protect.Protection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@Shadow
	public abstract ServerLevel level();

	/** The list feeds both block destruction and fire, so protected blocks are spared from either. */
	@Inject(method = "calculateExplodedPositions", at = @At("RETURN"))
	private void civilcraft$spareProtectedBlocks(CallbackInfoReturnable<List<BlockPos>> cir) {
		Protection.sparedFromExplosion(level(), cir.getReturnValue());
	}
}
