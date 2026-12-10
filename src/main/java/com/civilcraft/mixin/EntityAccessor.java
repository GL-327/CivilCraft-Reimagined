package com.civilcraft.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets name plates be shown to one player at a time by sending the custom name visible flag by hand. */
@Mixin(Entity.class)
public interface EntityAccessor {
	@Accessor("DATA_CUSTOM_NAME_VISIBLE")
	static EntityDataAccessor<Boolean> civilcraft$nameVisible() {
		throw new AssertionError();
	}
}
