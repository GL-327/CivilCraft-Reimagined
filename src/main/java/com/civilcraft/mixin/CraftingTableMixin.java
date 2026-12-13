package com.civilcraft.mixin;

import com.civilcraft.items.TableCrafting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The crafting table and the inventory grid show what our own recipes make. See {@link TableCrafting}. */
@Mixin(CraftingMenu.class)
abstract class CraftingTableMixin {
	@Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
	private static void civilcraft$ourResult(AbstractContainerMenu menu, ServerLevel level, Player player, CraftingContainer craft,
			ResultContainer result, RecipeHolder<CraftingRecipe> hint, CallbackInfo ci) {
		if (player instanceof ServerPlayer serverPlayer) {
			TableCrafting.fixResult(menu, level, serverPlayer, craft, result);
		}
	}
}
