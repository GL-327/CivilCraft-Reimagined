package com.civilcraft.mixin.gather;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingUseAccessor {
	@Accessor("useItemRemaining")
	int civilcraft$useItemRemaining();

	@Accessor("useItemRemaining")
	void civilcraft$setUseItemRemaining(int ticks);
}
