package com.civilcraft.mixin;

import com.civilcraft.mobs.Mobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A custom warden's sonic attacks are its fight's telegraphed moves; the brain's own boom would hit unannounced. */
@Mixin(SonicBoom.class)
abstract class SonicBoomMixin {
	@Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;)Z",
		at = @At("HEAD"), cancellable = true)
	private void civilcraft$noBoom(ServerLevel level, Warden warden, CallbackInfoReturnable<Boolean> cir) {
		if (Mobs.isTyped(warden)) {
			cir.setReturnValue(false);
		}
	}
}
