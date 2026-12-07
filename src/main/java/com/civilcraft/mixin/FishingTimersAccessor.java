package com.civilcraft.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The bobber's two countdowns, so Fishing Speed can shorten them. */
@Mixin(FishingHook.class)
public interface FishingTimersAccessor {
	@Accessor("timeUntilLured")
	int civilcraft$timeUntilLured();

	@Accessor("timeUntilLured")
	void civilcraft$setTimeUntilLured(int ticks);

	@Accessor("timeUntilHooked")
	int civilcraft$timeUntilHooked();

	@Accessor("timeUntilHooked")
	void civilcraft$setTimeUntilHooked(int ticks);
}
