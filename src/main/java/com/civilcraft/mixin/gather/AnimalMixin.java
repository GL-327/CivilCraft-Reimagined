package com.civilcraft.mixin.gather;

import com.civilcraft.gather.Breeding;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
abstract class AnimalMixin {
	@Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
	private void civilcraft$bred(ServerLevel level, Animal partner, @Nullable AgeableMob offspring, CallbackInfo ci) {
		Animal self = (Animal) (Object) this;
		var cause = self.getLoveCause() != null ? self.getLoveCause() : partner.getLoveCause();
		if (cause != null) {
			Breeding.BRED.invoker().bred(cause, self);
		}
	}
}
