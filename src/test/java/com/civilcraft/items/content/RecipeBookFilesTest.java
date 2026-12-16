package com.civilcraft.items.content;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.enchant.EnchantBooks;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every grid recipe as a vanilla recipe file, so the recipe book at the crafting table lists it. The files only show the
 * layout; the amounts per slot and the gates are checked by TableCrafting. Run with CIVILCRAFT_WRITE_RECIPES=1 to write them.
 */
class RecipeBookFilesTest {
	private static final Path DIR = Path.of("src/main/resources/data/civilcraft/recipe");

	@BeforeAll
	static void load() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
	}

	@AfterAll
	static void clear() {
		TestItems.reset();
	}

	@Test
	void recipeBookFilesMatchTheRecipes() throws IOException {
		Map<String, String> wanted = files();
		if (System.getenv("CIVILCRAFT_WRITE_RECIPES") != null) {
			if (Files.isDirectory(DIR)) {
				try (Stream<Path> old = Files.list(DIR)) {
					for (Path path : old.toList()) {
						Files.delete(path);
					}
				}
			}
			Files.createDirectories(DIR);
			for (Map.Entry<String, String> entry : wanted.entrySet()) {
				Files.writeString(DIR.resolve(entry.getKey()), entry.getValue(), StandardCharsets.UTF_8);
			}
		}
		Map<String, String> found = new TreeMap<>();
		if (Files.isDirectory(DIR)) {
			try (Stream<Path> files = Files.list(DIR)) {
				for (Path path : files.toList()) {
					found.put(path.getFileName().toString(), Files.readString(path, StandardCharsets.UTF_8));
				}
			}
		}
		assertEquals(wanted.keySet(), found.keySet(), "recipe book files are stale: run the tests with CIVILCRAFT_WRITE_RECIPES=1");
		for (Map.Entry<String, String> entry : wanted.entrySet()) {
			assertEquals(entry.getValue(), found.get(entry.getKey()), entry.getKey() + " is stale: run the tests with CIVILCRAFT_WRITE_RECIPES=1");
		}
	}

	private static Map<String, String> files() {
		Map<String, String> out = new TreeMap<>();
		Map<String, Integer> seen = new LinkedHashMap<>();
		for (Recipe recipe : Recipes.all()) {
			if (recipe.station() != Station.GRID || recipe.isUpgrade() || EnchantBooks.isKey(recipe.result())) {
				continue;
			}
			int index = seen.merge(recipe.result(), 1, Integer::sum);
			String name = recipe.result() + (index > 1 ? "_" + index : "") + ".json";
			out.put(name, new GsonBuilder().setPrettyPrinting().create().toJson(json(recipe)) + "\n");
		}
		return out;
	}

	private static JsonObject json(Recipe recipe) {
		JsonObject json = new JsonObject();
		CustomItem item = CustomItems.find(recipe.result());
		boolean gear = item != null && item.kind() != ItemKind.MATERIAL && item.kind() != ItemKind.CONSUMABLE;
		if (recipe.isShaped()) {
			json.addProperty("type", "minecraft:crafting_shaped");
			json.addProperty("category", gear ? "equipment" : "misc");
			Map<String, Character> letters = new LinkedHashMap<>();
			List<String> rows = new ArrayList<>();
			for (int y = 0; y < Recipe.SIZE; y++) {
				StringBuilder row = new StringBuilder();
				for (int x = 0; x < Recipe.SIZE; x++) {
					Recipe.Ingredient cell = recipe.displayCell(x, y);
					row.append(cell == null ? ' ' : letters.computeIfAbsent(id(cell.id()), id -> (char) ('A' + letters.size())));
				}
				rows.add(row.toString());
			}
			JsonArray pattern = new JsonArray();
			trim(rows).forEach(pattern::add);
			json.add("pattern", pattern);
			JsonObject key = new JsonObject();
			letters.forEach((id, letter) -> key.addProperty(String.valueOf(letter), id));
			json.add("key", key);
		} else {
			json.addProperty("type", "minecraft:crafting_shapeless");
			json.addProperty("category", gear ? "equipment" : "misc");
			JsonArray ingredients = new JsonArray();
			recipe.ingredients().forEach(ingredient -> ingredients.add(id(ingredient.id())));
			json.add("ingredients", ingredients);
		}
		JsonObject result = new JsonObject();
		result.addProperty("id", id(recipe.result()));
		result.addProperty("count", recipe.resultCount());
		json.add("result", result);
		json.addProperty("show_notification", false);
		return json;
	}

	private static String id(String id) {
		return id.contains(":") ? id : "civilcraft:" + id;
	}

	/** Drops empty rows and columns round the edge, which vanilla patterns cannot have. */
	private static List<String> trim(List<String> rows) {
		int top = rows.size(), bottom = -1, left = Recipe.SIZE, right = -1;
		for (int y = 0; y < rows.size(); y++) {
			for (int x = 0; x < Recipe.SIZE; x++) {
				if (rows.get(y).charAt(x) != ' ') {
					top = Math.min(top, y);
					bottom = Math.max(bottom, y);
					left = Math.min(left, x);
					right = Math.max(right, x);
				}
			}
		}
		List<String> out = new ArrayList<>();
		for (int y = top; y <= bottom; y++) {
			out.add(rows.get(y).substring(left, right + 1));
		}
		return out;
	}
}
