package com.civilcraft.mixin;

import com.civilcraft.CivilCraft;
import com.civilcraft.items.TableCrafting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts recipe-book clicks on {@code civilcraft:*} recipes in both the 3x3 crafting table and 2x2 inventory grid
 * so the real per-slot counts (e.g. 32 per slot for Enchanted materials) are placed instead of vanilla's 1 per slot.
 */
@Mixin(AbstractCraftingMenu.class)
abstract class AbstractCraftingMenuMixin {
	@Shadow
	@Final
	protected CraftingContainer craftSlots;

	@Shadow
	protected abstract void beginPlacingRecipe();

	@Shadow
	protected abstract void finishPlacingRecipe(ServerLevel level, RecipeHolder<CraftingRecipe> recipe);

	@SuppressWarnings("unchecked")
	@Inject(method = "handlePlacement", at = @At("HEAD"), cancellable = true)
	private void civilcraft$placeCustomRecipe(boolean useMaxItems, boolean isCreative, RecipeHolder<?> recipe,
		ServerLevel level, Inventory inventory, CallbackInfoReturnable<RecipeBookMenu.PostPlaceAction> cir) {
		if (!CivilCraft.MOD_ID.equals(recipe.id().identifier().getNamespace()) || !TableCrafting.hasBookRecipe(recipe)) {
			return;
		}
		beginPlacingRecipe();
		RecipeBookMenu.PostPlaceAction action = TableCrafting.placeFromBook(
			(AbstractCraftingMenu) (Object) this, craftSlots, useMaxItems, isCreative, recipe, level, inventory);
		finishPlacingRecipe(level, (RecipeHolder<CraftingRecipe>) recipe);
		((AbstractCraftingMenu) (Object) this).broadcastFullState();
		if (action != null) {
			cir.setReturnValue(action);
		}
	}
}
