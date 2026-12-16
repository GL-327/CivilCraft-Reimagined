package com.civilcraft.mixin.sound;

import com.civilcraft.mobs.sound.MobSounds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A custom mob is hurt and dies in its own voice. The call sites are wrapped, so a body's own overrides (zombie, skeleton) do not get a say. */
@Mixin(LivingEntity.class)
abstract class LivingVoiceMixin {
	@WrapOperation(method = "getHurtSoundForDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)Lnet/minecraft/sounds/SoundEvent;"))
	private @Nullable SoundEvent civilcraft$ownHurt(LivingEntity self, DamageSource source, Operation<SoundEvent> original) {
		SoundEvent own = MobSounds.of(self, MobSounds.Kind.HURT);
		return own != null ? own : original.call(self, source);
	}

	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDeathSound()Lnet/minecraft/sounds/SoundEvent;"))
	private @Nullable SoundEvent civilcraft$ownDeath(LivingEntity self, Operation<SoundEvent> original) {
		SoundEvent own = MobSounds.of(self, MobSounds.Kind.DEATH);
		return own != null ? own : original.call(self);
	}
}
