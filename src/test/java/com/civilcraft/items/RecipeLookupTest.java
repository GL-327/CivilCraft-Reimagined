package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import java.util.List;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RecipeLookupTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@AfterEach
	void teardown() {
		RecipeLookup.clearCache();
		TestItems.reset();
	}

	private static SlotDisplay item(net.minecraft.world.item.Item item) {
		return new SlotDisplay.ItemSlotDisplay(item.builtInRegistryHolder());
	}

	@Test
	void findsCustomRecipesAndHighlightsPlacement() {
		TestItems.reset();
		ItemContent.registerAll();
		RecipeLookup.Result mk1 = RecipeLookup.inspectDisplays("hpebm_mk1", List.of(), ContextMap.EMPTY);
		assertTrue(mk1.custom());
		assertFalse(mk1.craft().isEmpty(), "HPEBM Mk1 should have its own crafting recipe");
		assertTrue(mk1.usedIn().stream().anyMatch(e -> e.resultId().equals("hpebm_mk2")),
			"HPEBM Mk1 should show up as used in HPEBM Mk2");
		RecipeLookup.Entry mk2Entry = mk1.usedIn().stream().filter(e -> e.resultId().equals("hpebm_mk2")).findFirst().orElseThrow();
		assertTrue(mk2Entry.targetSlotCount() >= 1);
		assertTrue(mk2Entry.grid().stream().anyMatch(s -> s != null && s.matchesTarget() && s.id().equals("hpebm_mk1")));

		// Altar upgrade places base item in the centre slot (4)
		RecipeLookup.Result helm = RecipeLookup.inspectDisplays("cinderscale_helmet", List.of(), ContextMap.EMPTY);
		RecipeLookup.Entry upgrade = helm.usedIn().stream().filter(RecipeLookup.Entry::upgrade).findFirst().orElseThrow();
		RecipeLookup.Slot centre = upgrade.grid().get(4);
		assertNotNull(centre);
		assertTrue(centre.matchesTarget());
		assertEquals("cinderscale_helmet", centre.id());
		assertEquals("Center Upgrade Slot", centre.role());
	}

	@Test
	void findsVanillaShapedShapelessFurnaceStonecutterAndSmithingRecipes() {
		// Real servers register custom items under civilcraft:*; reset stand-ins so vanilla items keep their minecraft:* ids.
		TestItems.reset();
		SlotDisplay planks = new SlotDisplay.Composite(List.of(item(Items.OAK_PLANKS), item(Items.SPRUCE_PLANKS)));
		RecipeDisplay stickRecipe = new ShapedCraftingRecipeDisplay(
			1, 2,
			List.of(planks, planks),
			new SlotDisplay.ItemStackSlotDisplay(new net.minecraft.world.item.ItemStackTemplate(Items.STICK, 4)),
			item(Items.CRAFTING_TABLE));
		RecipeDisplay planksFromLog = new ShapelessCraftingRecipeDisplay(
			List.of(item(Items.OAK_LOG)),
			new SlotDisplay.ItemStackSlotDisplay(new net.minecraft.world.item.ItemStackTemplate(Items.OAK_PLANKS, 4)),
			item(Items.CRAFTING_TABLE));
		RecipeDisplay charcoal = new FurnaceRecipeDisplay(
			item(Items.OAK_LOG), item(Items.COAL), item(Items.CHARCOAL), item(Items.FURNACE), 200, 0.15f);
		RecipeDisplay stoneSlab = new StonecutterRecipeDisplay(
			item(Items.STONE), item(Items.STONE_SLAB), item(Items.STONECUTTER));
		RecipeDisplay netheriteSword = new SmithingRecipeDisplay(
			item(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), item(Items.DIAMOND_SWORD), item(Items.NETHERITE_INGOT),
			item(Items.NETHERITE_SWORD), item(Items.SMITHING_TABLE));

		List<RecipeDisplay> vanilla = List.of(stickRecipe, planksFromLog, charcoal, stoneSlab, netheriteSword);

		// Oak Planks: own recipe (from Oak Log) + used in Stick (highlighting BOTH composite tag slots with Oak Planks!)
		RecipeLookup.Result oakPlanks = RecipeLookup.inspectDisplays("minecraft:oak_planks", vanilla, ContextMap.EMPTY);
		assertFalse(oakPlanks.custom());
		assertTrue(oakPlanks.craft().stream().anyMatch(e -> e.resultId().equals("minecraft:oak_planks")));
		RecipeLookup.Entry stickEntry = oakPlanks.usedIn().stream().filter(e -> e.resultId().equals("minecraft:stick")).findFirst().orElseThrow();
		assertEquals(2, stickEntry.targetSlotCount());
		assertNotNull(stickEntry.grid().get(0));
		assertNotNull(stickEntry.grid().get(3));
		assertTrue(stickEntry.grid().get(0).matchesTarget());
		assertEquals("minecraft:oak_planks", stickEntry.grid().get(0).id());
		assertEquals(2, stickEntry.grid().get(0).alternatives());
		assertEquals("Row 1, Col 1", stickEntry.grid().get(0).role());
		assertEquals("Row 2, Col 1", stickEntry.grid().get(3).role());

		// Furnace fuel (Coal) must NOT match smelting recipes as an ingredient
		RecipeLookup.Result coal = RecipeLookup.inspectDisplays("minecraft:coal", vanilla, ContextMap.EMPTY);
		assertTrue(coal.usedIn().stream().noneMatch(e -> e.resultId().equals("minecraft:charcoal")),
			"Coal as furnace fuel must not flood used-in recipes");

		// Furnace input (Oak Log) DOES match charcoal in Top Smelting Input (slot 1)
		RecipeLookup.Result oakLog = RecipeLookup.inspectDisplays("minecraft:oak_log", vanilla, ContextMap.EMPTY);
		RecipeLookup.Entry smeltEntry = oakLog.usedIn().stream().filter(e -> e.resultId().equals("minecraft:charcoal")).findFirst().orElseThrow();
		assertNotNull(smeltEntry.grid().get(1));
		assertTrue(smeltEntry.grid().get(1).matchesTarget());
		assertEquals("Top Smelting Input", smeltEntry.grid().get(1).role());

		// Stonecutter
		RecipeLookup.Result stone = RecipeLookup.inspectDisplays("minecraft:stone", vanilla, ContextMap.EMPTY);
		RecipeLookup.Entry cutEntry = stone.usedIn().stream().filter(e -> e.resultId().equals("minecraft:stone_slab")).findFirst().orElseThrow();
		assertNotNull(cutEntry.grid().get(4));
		assertTrue(cutEntry.grid().get(4).matchesTarget());

		// Smithing Table
		RecipeLookup.Result netherite = RecipeLookup.inspectDisplays("minecraft:netherite_ingot", vanilla, ContextMap.EMPTY);
		RecipeLookup.Entry smithEntry = netherite.usedIn().stream().filter(e -> e.resultId().equals("minecraft:netherite_sword")).findFirst().orElseThrow();
		assertNotNull(smithEntry.grid().get(5));
		assertTrue(smithEntry.grid().get(5).matchesTarget());
		assertEquals("Addition Slot (Right)", smithEntry.grid().get(5).role());
	}

	@Test
	void resolvesVanillaAndCustomIdsAndMapsInventorySlots() {
		TestItems.reset();
		ItemContent.registerAll();
		assertEquals("minecraft:diamond", RecipeLookup.resolveId("diamond"));
		assertEquals("minecraft:oak_planks", RecipeLookup.resolveId("minecraft:oak_planks"));
		assertEquals("hpebm_mk1", RecipeLookup.resolveId("hpebm_mk1"));
		assertEquals("hpebm_mk1", RecipeLookup.resolveId("HPEBM Mk1"));
		assertNull(RecipeLookup.resolveId("definitely_not_a_real_item_xyz"));

		// Menu size 54: slots 0..53 are GUI, 54..80 are main inventory 9..35, 81..89 are hotbar 0..8
		assertEquals(-1, CheckRecipeMenu.inventorySlot(0, 54));
		assertEquals(-1, CheckRecipeMenu.inventorySlot(53, 54));
		assertEquals(9, CheckRecipeMenu.inventorySlot(54, 54));
		assertEquals(35, CheckRecipeMenu.inventorySlot(80, 54));
		assertEquals(0, CheckRecipeMenu.inventorySlot(81, 54));
		assertEquals(8, CheckRecipeMenu.inventorySlot(89, 54));
		assertEquals(-1, CheckRecipeMenu.inventorySlot(90, 54));
	}
}
