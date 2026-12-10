package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Rules every item has to keep, whichever content class declares it. Nothing here names an item or counts them, so a new batch of
 * content is checked the moment its {@code register()} line is in {@link ItemContent}.
 */
class ContentRulesTest {
	/** Items from before every item had to bring a model. Nothing new belongs in this file. */
	private static final Set<String> BEFORE_MODELS = new HashSet<>();
	private static final int LEAST_PAINT = 8;

	@BeforeAll
	static void content() throws IOException {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		CustomItems.validate();
		try (InputStream in = ContentRulesTest.class.getResourceAsStream("/items_without_models.txt")) {
			assertNotNull(in);
			new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().map(String::strip).filter(line -> !line.isEmpty()).forEach(BEFORE_MODELS::add);
		}
	}

	@AfterAll
	static void clean() {
		TestItems.reset();
	}

	@Test
	void everyNewItemBringsAModel() {
		List<String> missing = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (item.look().model() == null && !BEFORE_MODELS.contains(item.id())) {
				missing.add(item.id());
			}
		}
		assertTrue(missing.isEmpty(), "no model from tools/models.py or icon from tools/flat.py for " + missing);
	}

	@Test
	void theListOfOldItemsOnlyNamesItemsThatStillHaveNoModel() {
		for (String id : BEFORE_MODELS) {
			CustomItem item = CustomItems.find(id);
			assertTrue(item == null || item.look().model() == null, id + " has a model now. Take it out of items_without_models.txt");
		}
	}

	/** No armour is plain vanilla armour: every piece is worn as its own textures, or on the head as its own model. */
	@Test
	void everyWornPieceIsPaintedWhereItSits() throws IOException {
		int checked = 0;
		for (CustomItem item : CustomItems.all()) {
			if (!item.kind().isArmor() || RealItems.wornAsModel(item)) {
				continue;
			}
			String worn = item.look().worn();
			assertNotNull(worn, item.id() + " has no worn textures from tools/armor.py");
			boolean leggings = item.kind() == ItemKind.LEGGINGS;
			BufferedImage sheet = sheet(leggings ? "humanoid_leggings" : "humanoid", worn);
			int paint = switch (item.kind()) {
				case HELMET -> paint(sheet, 0, 0, 32, 16);
				case CHESTPLATE -> paint(sheet, 16, 16, 40, 32);
				default -> paint(sheet, 0, 16, 16, 32) + (leggings ? paint(sheet, 16, 16, 40, 32) : 0);
			};
			assertTrue(paint >= LEAST_PAINT, item.id() + " is worn as " + worn + ", which has nothing painted for a " + item.kind().footer().toLowerCase());
			checked++;
		}
		assertTrue(checked > 0);
	}

	@Test
	void everyNewCraftedItemHasARecipeThatCanBeFilled() {
		for (CustomItem item : CustomItems.all()) {
			if (item.source() != Source.CRAFTED || BEFORE_MODELS.contains(item.id()) || item.look().model() == null) {
				continue;
			}
			List<Recipe> recipes = Recipes.byResult(item.id());
			assertFalse(recipes.isEmpty(), item.id() + " is marked as crafted and has no recipe");
			for (Recipe recipe : recipes) {
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					assertTrue(CustomItems.exists(ingredient.id()), item.id() + " needs unknown " + ingredient.id());
				}
			}
		}
	}

	/** The writing rules a machine can check: nothing in a tooltip uses an em dash or an en dash. */
	@Test
	void tooltipTextKeepsToPlainPunctuation() {
		for (CustomItem item : CustomItems.all()) {
			List<String> text = new ArrayList<>(List.of(item.name()));
			text.addAll(item.lore());
			item.abilities().forEach(ability -> text.add(ability.name() + " " + ability.description()));
			ArmorSet set = item.set() == null ? null : Sets.find(item.set());
			if (set != null) {
				set.bonuses().forEach(bonus -> text.add(bonus.description()));
			}
			for (String line : text) {
				assertFalse(line.contains("—") || line.contains("–"), item.id() + ": " + line);
			}
		}
	}

	private static BufferedImage sheet(String layer, String name) throws IOException {
		String path = "/assets/civilcraft/textures/entity/equipment/" + layer + "/" + name + ".png";
		try (InputStream in = ContentRulesTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing " + path);
			BufferedImage image = ImageIO.read(in);
			assertEquals(0, image.getWidth() % 64, path);
			assertEquals(image.getWidth() / 2, image.getHeight(), path);
			return image;
		}
	}

	/** How many 64 by 32 pixels of the box are painted, counted on a sheet of any multiple of that size. */
	private static int paint(BufferedImage sheet, int x0, int y0, int x1, int y1) {
		int scale = sheet.getWidth() / 64;
		int count = 0;
		for (int y = y0 * scale; y < y1 * scale; y++) {
			for (int x = x0 * scale; x < x1 * scale; x++) {
				if ((sheet.getRGB(x, y) >>> 24) > 0) {
					count++;
				}
			}
		}
		return count / (scale * scale);
	}
}
