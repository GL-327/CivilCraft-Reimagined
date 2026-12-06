package com.civilcraft.mixin.gather;

import com.civilcraft.skills.PotionPerks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.effect.HealOrHarmMobEffect")
abstract class HealOrHarmMixin {
	@WrapOperation(method = "applyInstantaneousEffect",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
	private void civilcraft$heal(LivingEntity mob, float amount, Operation<Void> original,
		@Local(argsOnly = true, ordinal = 0) Entity source, @Local(argsOnly = true, ordinal = 1) Entity owner) {
		original.call(mob, PotionPerks.healed(amount, source, owner));
	}
}
