package com.civilcraft.mixin;

import com.civilcraft.items.TableCrafting;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What the recipe book is told a recipe needs. A client only knows a custom item as the vanilla item it is drawn from, so it
 * would light a recipe that wants Raider Steel for anyone carrying plain iron. Those recipes are passed through
 * {@link TableCrafting#honest} once the recipes are loaded.
 */
@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin {
	@Shadow
	private List<RecipeManager.ServerDisplayInfo> allDisplays;
	@Shadow
	private Map<ResourceKey<Recipe<?>>, List<RecipeManager.ServerDisplayInfo>> recipeToDisplay;

	@Inject(method = "finalizeRecipeLoading", at = @At("RETURN"))
	private void civilcraft$honestRecipeBook(FeatureFlagSet enabledFeatures, CallbackInfo ci) {
		// The order is kept: a display's id is its place in this list.
		List<RecipeManager.ServerDisplayInfo> honest = new ArrayList<>(allDisplays.size());
		Map<ResourceKey<Recipe<?>>, List<RecipeManager.ServerDisplayInfo>> byRecipe = new IdentityHashMap<>();
		for (RecipeManager.ServerDisplayInfo info : allDisplays) {
			RecipeManager.ServerDisplayInfo kept = TableCrafting.honest(info);
			honest.add(kept);
			byRecipe.computeIfAbsent(kept.parent().id(), key -> new ArrayList<>()).add(kept);
		}
		allDisplays = List.copyOf(honest);
		byRecipe.replaceAll((key, list) -> List.copyOf(list));
		recipeToDisplay = byRecipe;
	}
}
