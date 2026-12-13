package com.civilcraft.items.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The item registry is frozen in tests, so each material gets a vanilla stand-in. The factory that does this is
 * package-private in {@code com.civilcraft.items}, hence the reflection.
 */
class MaterialsTest {
	private static List<CustomItem> materials;

	@BeforeAll
	static void register() throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup()).forEach(DataComponentInitializers.PendingComponents::apply);

		Iterator<Item> standIns = BuiltInRegistries.ITEM.stream().iterator();
		Field factory = CustomItems.class.getDeclaredField("factory");
		factory.setAccessible(true);
		factory.set(null, (Function<CustomItem, Item>) def -> standIns.next());

		int before = CustomItems.all().size();
		Materials.register();
		DropMaterials.register();
		materials = CustomItems.all().stream().skip(before).toList();
	}

	@Test
	void everyMaterialIsRegisteredOnceAndTheCountIs90() {
		assertEquals(90, materials.size());
		assertEquals(90, materials.stream().map(CustomItem::id).distinct().count());
		assertEquals(20, materials.stream().filter(item -> item.id().startsWith("enchanted_")).count());
		assertEquals(5, materials.stream().filter(item -> item.id().startsWith("refined_")).count());
	}

	@Test
	void everyRecipeIngredientResolvesToAnItem() {
		for (CustomItem material : materials) {
			for (Recipe recipe : Recipes.byResult(material.id())) {
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					assertTrue(CustomItems.exists(ingredient.id()), material.id() + " uses unknown item " + ingredient.id());
				}
			}
		}
	}

	@Test
	void compactionsUse5SlotsOf32() {
		for (CustomItem material : materials) {
			if (!material.id().startsWith("enchanted_") && !material.id().startsWith("refined_")) {
				continue;
			}
			List<Recipe> recipes = Recipes.byResult(material.id());
			assertEquals(1, recipes.size(), material.id());
			List<Recipe.Ingredient> ingredients = recipes.get(0).ingredients();
			assertEquals(5, ingredients.size(), material.id());
			int expected = material.id().equals("enchanted_ender_pearl") ? 16 : 32;
			ingredients.forEach(ingredient -> assertEquals(expected, ingredient.count(), material.id()));
		}
	}

	@Test
	void refinedRecipesConsumeTheMatchingEnchantedItem() {
		for (CustomItem material : materials) {
			if (!material.id().startsWith("refined_")) {
				continue;
			}
			String enchanted = "enchanted_" + material.id().substring("refined_".length());
			for (Recipe.Ingredient ingredient : Recipes.byResult(material.id()).get(0).ingredients()) {
				assertEquals(enchanted, ingredient.id(), material.id());
			}
		}
	}
}
