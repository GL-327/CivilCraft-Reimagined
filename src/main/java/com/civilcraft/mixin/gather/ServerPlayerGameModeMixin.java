package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Gathering;
import com.civilcraft.world.ore.VoidOres;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clears {@link Gathering}'s and {@link VoidOres}' pending block-break context only after {@code destroyBlock} finishes
 * (including {@code Block.playerDestroy} and its loot table roll). Fabric API's {@code PlayerBlockBreakEvents.AFTER}
 * fires before {@code playerDestroy}, which previously cleared pending before ore/crop/log drops rolled.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void civilcraft$clearPendingAfterDestroy(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		Gathering.clearPending();
		VoidOres.doneCutting();
	}
}
