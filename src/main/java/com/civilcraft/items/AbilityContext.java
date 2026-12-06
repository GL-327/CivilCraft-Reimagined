package com.civilcraft.items;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * What an ability trigger knows about the event: the entity that was hit, killed or that hit the player, the
 * damage involved, or the block that was clicked.
 */
public record AbilityContext(@Nullable LivingEntity target, double amount, @Nullable BlockPos block) {
	public static final AbilityContext NONE = new AbilityContext(null, 0, null);

	public static AbilityContext entity(LivingEntity target, double amount) {
		return new AbilityContext(target, amount, null);
	}

	public static AbilityContext block(BlockPos block) {
		return new AbilityContext(null, 0, block);
	}
}
