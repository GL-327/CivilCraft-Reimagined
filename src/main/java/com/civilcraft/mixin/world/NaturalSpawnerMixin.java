package com.civilcraft.mixin.world;

import com.civilcraft.world.protect.Protection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
	@Inject(method = "isValidPositionForMob", at = @At("HEAD"), cancellable = true)
	private static void civilcraft$spareProtectedGround(ServerLevel level, Mob mob, double nearestPlayerDistanceSqr, CallbackInfoReturnable<Boolean> cir) {
		if (mob.getType().getCategory() == MobCategory.MONSTER && !Protection.allowsSpawn(level, mob.blockPosition())) {
			cir.setReturnValue(false);
		}
	}
}
