package com.civilcraft.mixin.sound;

import com.civilcraft.mobs.sound.MobSounds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A custom mob walks with its own step sound instead of the body's, wherever it stands. */
@Mixin(Entity.class)
abstract class EntityStepMixin {
	@WrapOperation(method = "walkingStepSound", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;playStepSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
	private void civilcraft$ownStep(Entity self, BlockPos pos, BlockState state, Operation<Void> original) {
		SoundEvent own = MobSounds.of(self, MobSounds.Kind.STEP);
		if (own != null) {
			self.playSound(own, 0.4F, 1.0F);
		} else {
			original.call(self, pos, state);
		}
	}
}
