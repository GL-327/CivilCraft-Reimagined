package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.Enchants.Outcome;
import com.civilcraft.slayer.Slayers;
import com.mojang.brigadier.CommandDispatcher;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EnchantsTest {
	private static final Set<ItemKind> SWORD = EnumSet.of(ItemKind.SWORD);

	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void customTableMatchesTheCatalog() {
		assertEquals(18, Enchants.custom().size());
		Enchant ember = Enchants.get("ember_edge");
		assertEquals(5, ember.max());
		assertEquals(3, ember.shopMax());
		assertEquals(45_000, ember.price(3));
		assertEquals(0, ember.price(4));
		assertEquals(12, ember.value(5));
		assertEquals(4, Enchants.get("executioner").shopMax());
		assertEquals(110_000, Enchants.get("giants_bane").price(4));
		assertEquals(8_000, Enchants.get("thunderclap").price(1));
		assertEquals(4, Enchants.get("thunderclap").max());
		assertEquals(20_000, Enchants.get("smelters_touch").price(1));
		assertEquals(1, Enchants.get("smelters_touch").max());
		assertEquals(35, Enchants.get("frostbite").extra(5));
		assertEquals(3, Enchants.get("treasure_lure").max());
		assertTrue(Enchants.get("brambleguard").fits(ItemKind.CHESTPLATE));
		assertFalse(Enchants.get("brambleguard").fits(ItemKind.HELMET));
		assertTrue(Enchants.get("seeker").fits(ItemKind.BOW));
		assertTrue(Enchants.get("executioner").fits(ItemKind.BOW) && Enchants.get("executioner").fits(ItemKind.DAGGER));
		assertEquals("Ember Edge III", Enchants.label("ember_edge", 3));
		assertEquals("Smelter's Touch I", Enchants.label("smelters_touch", 1));
		assertTrue(Enchants.get("ember_edge").describe(2).contains("6%"));
	}

	@Test
	void vanillaShopPricesMatchTheCatalog() {
		assertEquals(25_000, Enchants.get("sharpness").price(5));
		assertEquals(12_000, Enchants.get("blast_protection").price(4));
		assertEquals(4, Enchants.get("protection").max());
		assertEquals(15_000, Enchants.get("efficiency").price(5));
		assertEquals(30_000, Enchants.get("looting").price(3));
		assertEquals(12_000, Enchants.get("lure").price(3));
		assertEquals(8_000, Enchants.get("feather_falling").price(4));
		assertEquals(20_000, Enchants.get("mending").price(1));
		assertEquals(5_000, Enchants.get("silk_touch").price(1));
		assertEquals(3_000, Enchants.get("unbreaking").price(3));
		assertEquals(2_000, Enchants.get("fire_aspect").price(2));
	}

	@Test
	void conflictsAndFitAreEnforced() {
		assertEquals(Outcome.CONFLICT, Enchants.plan(SWORD, Map.of("frostbite", 2), "ember_edge", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(SWORD, Map.of("ember_edge", 2), "frostbite", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(SWORD, Map.of("sweeping_edge", 3), "crescent", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(SWORD, Map.of("sharpness", 5), "smite", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(EnumSet.of(ItemKind.PICKAXE), Map.of("silk_touch", 1), "smelters_touch", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(EnumSet.of(ItemKind.CHESTPLATE), Map.of("grudgekeeper", 1), "brambleguard", 1).outcome());
		assertEquals(Outcome.CONFLICT, Enchants.plan(EnumSet.of(ItemKind.HELMET), Map.of("protection", 4), "blast_protection", 1).outcome());
		assertEquals(Outcome.WRONG_ITEM, Enchants.plan(EnumSet.of(ItemKind.BOOTS), Map.of(), "crescent", 1).outcome());
		assertEquals(Outcome.WRONG_ITEM, Enchants.plan(SWORD, Map.of(), "power", 1).outcome());
		assertEquals(Outcome.UNKNOWN, Enchants.plan(SWORD, Map.of(), "nope", 1).outcome());
		assertTrue(Enchants.plan(SWORD, Map.of("sharpness", 5), "ember_edge", 1).ok());
		assertTrue(Enchants.plan(SWORD, Map.of("ember_edge", 5), "leeching", 3).ok());
	}

	@Test
	void levelsRiseLikeVanillaAndStopAtTheMaximum() {
		assertEquals(3, Enchants.plan(SWORD, Map.of(), "ember_edge", 3).level());
		assertEquals(4, Enchants.plan(SWORD, Map.of("ember_edge", 3), "ember_edge", 3).level());
		assertEquals(3, Enchants.plan(SWORD, Map.of("ember_edge", 1), "ember_edge", 3).level());
		assertEquals(Outcome.NOT_BETTER, Enchants.plan(SWORD, Map.of("ember_edge", 3), "ember_edge", 2).outcome());
		assertEquals(Outcome.NOT_BETTER, Enchants.plan(SWORD, Map.of("ember_edge", 5), "ember_edge", 5).outcome());
		assertEquals(Outcome.UNKNOWN, Enchants.plan(SWORD, Map.of(), "ember_edge", 6).outcome());
		assertEquals(Outcome.UNKNOWN, Enchants.plan(SWORD, Map.of(), "ember_edge", 0).outcome());
	}

	@Test
	void booksCombineOnlyAsFarAsTheShopSells() {
		assertEquals(3, Enchants.combined("ember_edge", 2));
		assertEquals(0, Enchants.combined("ember_edge", 3));
		assertEquals(0, Enchants.combined("executioner", 4));
		assertEquals(4, Enchants.combined("executioner", 3));
		assertEquals(0, Enchants.combined("smelters_touch", 1));
		assertEquals(0, Enchants.combined("nope", 1));
	}

	@Test
	void feesAndShelfPrices() {
		assertEquals(1_000, Enchants.fee(1, 0));
		assertEquals(4_000, Enchants.fee(2, 0));
		assertEquals(9_000, Enchants.fee(3, 0));
		assertEquals(3_800, Enchants.fee(2, 5));
		assertEquals(0, Enchants.fee(3, 100));
		assertEquals(15_000, Enchants.shopPrice("ember_edge", 2, 0));
		assertEquals(14_250, Enchants.shopPrice("ember_edge", 2, 5));
		assertEquals(0, Enchants.shopPrice("ember_edge", 4, 0));
		assertEquals(0, Enchants.shopPrice("nope", 1, 0));
	}

	@Test
	void booksCarryOneEnchantAndResolveFromLootIds() {
		ItemStack book = EnchantBooks.of("leeching", 3);
		assertEquals("enchant_book", CustomItems.of(book).id());
		EnchantBooks.Contents contents = EnchantBooks.read(book);
		assertNotNull(contents);
		assertEquals("leeching", contents.id());
		assertEquals(3, contents.level());
		assertNull(EnchantBooks.read(new ItemStack(Items.BOOK)));

		ItemStack resolved = EnchantBooks.resolve("enchant_book:ember_edge:5");
		assertEquals(5, ItemData.of(resolved).enchant("ember_edge"));
		assertEquals(1, EnchantBooks.read(EnchantBooks.resolve(Slayers.book("smelters_touch", 1))).level());
		assertEquals("sharpness", EnchantBooks.read(EnchantBooks.resolve("enchant_book:sharpness:5")).id());

		assertNull(EnchantBooks.resolve("enchant_book:leeching:4"));
		assertNull(EnchantBooks.resolve("enchant_book:leeching:0"));
		assertNull(EnchantBooks.resolve("enchant_book:nope:1"));
		assertNull(EnchantBooks.resolve("enchant_book:leeching"));
		assertNull(EnchantBooks.resolve("enchant_book:leeching:x"));
		assertNull(EnchantBooks.resolve("feral_blade"));
	}

	@Test
	void stacksReportTheirKindsAndEnchants() {
		ItemStack sword = CustomItems.stack("feral_blade", 1);
		assertEquals(EnumSet.of(ItemKind.SWORD), StackEnchants.kinds(sword));
		ItemData.setEnchant(sword, "ember_edge", 2);
		assertEquals(Map.of("ember_edge", 2), StackEnchants.of(sword));
		assertEquals(2, StackEnchants.level(sword, "ember_edge"));
		assertEquals(0, StackEnchants.level(sword, "sharpness"));
		assertEquals(0, StackEnchants.level(ItemStack.EMPTY, "ember_edge"));
	}

	@Test
	void customEnchantsMergeCleanlyIntoSlashEnchantDispatcher() {
		CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
		CustomEnchantSupport.registerCustomEnchants(dispatcher);
		var enchantRoot = dispatcher.getRoot().getChild("enchant");
		assertNotNull(enchantRoot);
		var targets = enchantRoot.getChild("targets");
		assertNotNull(targets);
		for (Enchant enchant : Enchants.custom()) {
			assertNotNull(targets.getChild("civilcraft:" + enchant.id()), "missing civilcraft:" + enchant.id());
			assertNotNull(targets.getChild(enchant.id()), "missing " + enchant.id());
		}
	}
}
