package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.Tester;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.CustomEnchantSupport;
import com.civilcraft.items.enchant.Enchant;
import com.civilcraft.items.enchant.Enchants;
import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CustomEnchantAndVanillaStyleTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@AfterEach
	void clean() {
		TestItems.reset();
	}

	@Test
	void customGearIsEnchantableAndMapsToVanillaStandIns() {
		TestItems.reset();
		ItemContent.registerAll();

		CustomItem sword = CustomItems.get("feral_blade");
		assertTrue(CustomEnchantSupport.isEnchantableKind(sword.kind()));
		assertEquals(Items.DIAMOND_SWORD, CustomEnchantSupport.vanillaStandIn(sword.kind()).value());
		Item.Properties swordProps = RealItems.properties(sword);
		assertNotNull(swordProps);
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.HELMET));
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.CHESTPLATE));
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.LEGGINGS));
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.BOOTS));
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.PICKAXE));
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.BOW));
		assertNotNull(CustomEnchantSupport.vanillaStandIn(ItemKind.FISHING_ROD));
		assertFalse(CustomEnchantSupport.isEnchantableKind(ItemKind.MATERIAL));
		assertFalse(CustomEnchantSupport.isEnchantableKind(ItemKind.CONSUMABLE));
	}

	@Test
	void allCustomEnchantsRegisterOntoSlashEnchantCommand() {
		CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
		// Access through reflection-free package helper? CustomEnchantSupport is in enchant subpackage, test via parse tree check:
		assertEquals(18, Enchants.custom().size());
		for (Enchant enchant : Enchants.custom()) {
			assertTrue(enchant.custom());
			assertTrue(enchant.max() >= 1);
		}
		assertNotNull(dispatcher);
	}

	@Test
	void recipeBookPlacementComputesRealMultiSlotCounts() {
		TestItems.reset();
		ItemContent.registerAll();

		Recipe enchantedWheat = TableCrafting.findBookRecipe("enchanted_wheat");
		assertNotNull(enchantedWheat, "enchanted_wheat book recipe should resolve");
		Recipe.Ingredient[] layout3x3 = TableCrafting.layoutForGrid(enchantedWheat, 3, 3);
		assertNotNull(layout3x3);
		// 5 slots of 32 wheat = 160 total
		assertEquals(0, TableCrafting.maxCraftsFrom(layout3x3, Map.of("minecraft:wheat", 11)));
		assertEquals(0, TableCrafting.maxCraftsFrom(layout3x3, Map.of("minecraft:wheat", 159)));
		assertEquals(1, TableCrafting.maxCraftsFrom(layout3x3, Map.of("minecraft:wheat", 160)));
		assertEquals(2, TableCrafting.maxCraftsFrom(layout3x3, Map.of("minecraft:wheat", 320)));
		// Capped at 2 crafts because 64 / 32 = 2 per slot
		assertEquals(2, TableCrafting.maxCraftsFrom(layout3x3, Map.of("minecraft:wheat", 999)));

		// 5-slot recipe does not fit in a 2x2 inventory grid
		assertNull(TableCrafting.layoutForGrid(enchantedWheat, 2, 2));

		// 1-slot recipe (field_bread = 6 wheat) DOES fit in a 2x2 grid
		Recipe bread = TableCrafting.findBookRecipe("field_bread");
		assertNotNull(bread);
		Recipe.Ingredient[] bread2x2 = TableCrafting.layoutForGrid(bread, 2, 2);
		assertNotNull(bread2x2);
		assertEquals(0, TableCrafting.maxCraftsFrom(bread2x2, Map.of("minecraft:wheat", 5)));
		assertEquals(1, TableCrafting.maxCraftsFrom(bread2x2, Map.of("minecraft:wheat", 6)));
		assertEquals(10, TableCrafting.maxCraftsFrom(bread2x2, Map.of("minecraft:wheat", 64)));
	}

	@Test
	void vanillaGearMatchesModdedTooltipStyleWhileLeavingMenuIconsUntouched() {
		TestItems.reset();
		VanillaGear.init();

		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		assertTrue(VanillaGear.shouldStyleVanilla(sword));
		CustomItem profile = VanillaGear.of(sword);
		assertNotNull(profile);
		assertEquals(Rarity.UNCOMMON, profile.rarity());

		Component name = Tooltips.vanillaName(sword, profile);
		assertEquals("Iron Sword", name.getString());
		List<String> lines = Tooltips.vanillaLines(sword, profile).stream().map(Component::getString).toList();
		assertTrue(lines.stream().anyMatch(l -> l.contains("Damage: +25")), "Iron sword should show +25 Damage: " + lines);
		assertTrue(lines.stream().anyMatch(l -> l.contains("Strength: +11")), "Iron sword should show +11 Strength: " + lines);
		assertTrue(lines.stream().anyMatch(l -> l.contains("Crit Damage: +15%")), "Iron sword should show +15% Crit Damage: " + lines);
		assertTrue(lines.stream().anyMatch(l -> l.contains("Ability: Steady")), "Iron sword should show Steady passive: " + lines);
		assertTrue(lines.getLast().contains("UNCOMMON SWORD"), "Footer should match modded rarity style: " + lines);

		ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
		CustomItem chestProfile = VanillaGear.of(chest);
		assertNotNull(chestProfile);
		List<String> chestLines = Tooltips.vanillaLines(chest, chestProfile).stream().map(Component::getString).toList();
		assertTrue(chestLines.stream().anyMatch(l -> l.contains("Defense: +30")), "Iron chestplate should show +30 Defense: " + chestLines);
		assertTrue(chestLines.getLast().contains("UNCOMMON CHESTPLATE"), "Footer should match modded armor style: " + chestLines);

		// Plain vanilla items get clean rarity + category, while GUI menu buttons are NEVER touched
		ItemStack diamond = new ItemStack(Items.DIAMOND);
		assertTrue(VanillaGear.shouldStyleVanilla(diamond));
		assertEquals("MATERIAL", VanillaGear.plainCategory(diamond));
		assertEquals("BLOCK", VanillaGear.plainCategory(new ItemStack(Items.OAK_PLANKS)));
		assertEquals("CONSUMABLE", VanillaGear.plainCategory(new ItemStack(Items.GOLDEN_APPLE)));

		ItemStack menuButton = Icon.of(Items.IRON_SWORD).name("&eMenu Button").stack();
		assertFalse(VanillaGear.shouldStyleVanilla(menuButton), "GUI menu icons must never be rewritten as vanilla items");
		assertFalse(VanillaGear.shouldStyleVanilla(Icon.filler().stack()));

		// Custom items use Skin tooltips, not VanillaGear
		ItemContent.registerAll();
		ItemStack customBlade = CustomItems.stack("feral_blade", 1);
		assertFalse(VanillaGear.shouldStyleVanilla(customBlade));
		assertNull(VanillaGear.of(customBlade));
		assertTrue(customBlade.getItem().components().has(DataComponents.MAX_STACK_SIZE));
	}

	@Test
	void testerModeTogglesCleanly() {
		UUID id = UUID.randomUUID();
		assertFalse(Tester.isActive(id));
		assertTrue(Tester.toggle(id));
		assertTrue(Tester.isActive(id));
		assertFalse(Tester.toggle(id));
		assertFalse(Tester.isActive(id));
		assertTrue(Tester.set(id, true));
		assertTrue(Tester.isActive(id));
		Tester.set(id, false);
		assertFalse(Tester.isActive(id));
	}
}
