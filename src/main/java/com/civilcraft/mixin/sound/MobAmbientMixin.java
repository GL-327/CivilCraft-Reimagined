package com.civilcraft.mixin.sound;

import com.civilcraft.mobs.sound.MobSounds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A custom mob idles in its own voice, also when the body it borrows is a silent one. */
@Mixin(Mob.class)
abstract class MobAmbientMixin {
	@WrapOperation(method = "playAmbientSound", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getAmbientSound()Lnet/minecraft/sounds/SoundEvent;"))
	private @Nullable SoundEvent civilcraft$ownAmbient(Mob self, Operation<SoundEvent> original) {
		SoundEvent own = MobSounds.of(self, MobSounds.Kind.AMBIENT);
		return own != null ? own : original.call(self);
	}
}
