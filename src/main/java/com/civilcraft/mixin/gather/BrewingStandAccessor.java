package com.civilcraft.mixin.gather;

import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BrewingStandBlockEntity.class)
public interface BrewingStandAccessor {
	@Accessor("brewTime")
	int civilcraft$brewTime();

	@Accessor("brewTime")
	void civilcraft$setBrewTime(int ticks);

	@Accessor("fuel")
	int civilcraft$fuel();

	@Accessor("fuel")
	void civilcraft$setFuel(int uses);
}
