package com.civilcraft.mixin;

import com.civilcraft.mobs.Mobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.warden.WardenAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A warden the mod put in the world stays in it. A warden's brain digs back into the ground the moment its dig cooldown is
 * gone. The game starts that cooldown in its own spawn step, which a custom mob never goes through, so a bounty boss sank as
 * soon as its fight let go of it and the fight ended with nobody having touched it. This keeps the cooldown running for as
 * long as the warden is one of ours.
 */
@Mixin(Warden.class)
abstract class WardenStayMixin {
	@Inject(method = "customServerAiStep(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"))
	private void civilcraft$stayUp(ServerLevel level, CallbackInfo ci) {
		Warden self = (Warden) (Object) this;
		if (Mobs.isTyped(self)) {
			self.getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, WardenAi.DIGGING_COOLDOWN);
		}
	}
}
