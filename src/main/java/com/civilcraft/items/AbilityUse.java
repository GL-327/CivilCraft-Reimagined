package com.civilcraft.items;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Everything an ability handler gets when it fires. */
public record AbilityUse(ServerPlayer player, ItemStack stack, CustomItem item, Ability ability, Trigger trigger, AbilityContext context) {
	public ServerLevel level() {
		return player.level();
	}
}
