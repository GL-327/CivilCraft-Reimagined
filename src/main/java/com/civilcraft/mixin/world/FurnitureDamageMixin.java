package com.civilcraft.mixin.world;

import com.civilcraft.world.protect.Protection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Frames, paintings, armor stands, boats and minecarts are not living, so no Fabric damage event covers them. */
@Mixin({BlockAttachedEntity.class, ItemFrame.class, ArmorStand.class, VehicleEntity.class})
public abstract class FurnitureDamageMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void civilcraft$protect(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (!Protection.allowsEntityDamage((Entity) (Object) this, source)) {
			cir.setReturnValue(false);
		}
	}
}
