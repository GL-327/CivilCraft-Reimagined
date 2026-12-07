package com.civilcraft.mixin;

import com.civilcraft.mobs.Mobs;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A custom enderman (a slayer boss, its mirrors) is moved only by its fight: it does not hop away in daylight, rain
 * or when struck, does not dodge arrows and does not take damage from water.
 */
@Mixin(Enderman.class)
abstract class EnderManMixin {
	@Inject(method = "teleport()Z", at = @At("HEAD"), cancellable = true)
	private void civilcraft$stayPut(CallbackInfoReturnable<Boolean> cir) {
		if (Mobs.isTyped((Entity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "isSensitiveToWater", at = @At("HEAD"), cancellable = true)
	private void civilcraft$waterproof(CallbackInfoReturnable<Boolean> cir) {
		if (Mobs.isTyped((Entity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	/** The projectile check is what makes vanilla endermen refuse the hit and teleport instead. */
	@WrapOperation(method = "hurtServer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean civilcraft$arrowsLand(DamageSource source, TagKey<DamageType> tag, Operation<Boolean> original) {
		return !Mobs.isTyped((Entity) (Object) this) && original.call(source, tag);
	}
}
