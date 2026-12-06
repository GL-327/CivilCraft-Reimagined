package com.civilcraft.mixin.gather;

import com.civilcraft.skills.PotionPerks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class EffectsMixin {
	/** Every effect a player receives passes here, whether it came from a potion, a cloud, a beacon or a mob. */
	@ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), argsOnly = true)
	private MobEffectInstance civilcraft$scaleEffect(MobEffectInstance effect) {
		return (Object) this instanceof ServerPlayer player ? PotionPerks.scaled(player, effect) : effect;
	}
}
