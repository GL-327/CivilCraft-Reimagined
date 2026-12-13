package com.civilcraft.mixin.gather;

import com.civilcraft.skills.Perk;
import com.civilcraft.skills.Perks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FarmlandBlock.class)
abstract class FarmlandMixin {
	/** Also runs when farmland dries out, but then there is no entity to credit, so only trampling is stopped. */
	@Inject(method = "turnToBaseBlock", at = @At("HEAD"), cancellable = true)
	private void civilcraft$softSoil(@Nullable Entity source, BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
		if (source instanceof ServerPlayer player) {
			if (Perks.has(player, Perk.SOFT_SOIL) || !com.civilcraft.world.protect.Protection.allow(player, com.civilcraft.world.protect.Protection.Action.BREAK, pos)) {
				ci.cancel();
			}
		} else if (source != null && level instanceof net.minecraft.server.level.ServerLevel serverLevel
			&& !com.civilcraft.world.protect.Protection.allowsExplosion(serverLevel, pos)) {
			ci.cancel();
		}
	}
}
