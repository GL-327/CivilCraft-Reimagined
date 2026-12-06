package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ItemDataTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("test_ore", "Test Ore", ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_axe", "Test Axe", ItemKind.AXE, Rarity.RARE).look(Look.of(Items.IRON_AXE))
			.upgraded("Ascended", com.civilcraft.stats.StatMap.of()).register();
	}

	@Test
	void everythingRoundTrips() {
		ItemStack stack = TestItems.stack("test_axe");
		ItemData.setReforge(stack, "keen");
		ItemData.setEnchant(stack, "sharpness", 5);
		ItemData.setEnchant(stack, "luck", 2);
		ItemData.setStars(stack, 3);
		ItemData.addKills(stack, 40);
		ItemData.addKills(stack, 2);
		ItemData.setUpgraded(stack, true);
		ItemData.editExtra(stack, extra -> extra.putInt("charges", 7));

		ItemData data = ItemData.of(stack);
		assertEquals("keen", data.reforge());
		assertEquals(Map.of("luck", 2, "sharpness", 5), data.enchants());
		assertEquals(5, data.enchant("sharpness"));
		assertEquals(3, data.stars());
		assertEquals(42, data.kills());
		assertTrue(data.upgraded());
		assertEquals(7, data.extra().getIntOr("charges", 0));
	}

	@Test
	void survivesACopy() {
		ItemStack stack = TestItems.stack("test_axe");
		ItemData.setReforge(stack, "keen");
		assertEquals("keen", ItemData.of(stack.copy()).reforge());
	}

	@Test
	void clearingEverythingRemovesTheComponent() {
		ItemStack stack = TestItems.stack("test_axe");
		ItemData.setReforge(stack, "keen");
		ItemData.setEnchant(stack, "luck", 2);
		ItemData.setStars(stack, 1);
		ItemData.addKills(stack, 5);
		ItemData.setUpgraded(stack, true);
		ItemData.editExtra(stack, extra -> extra.putBoolean("x", true));
		assertTrue(stack.has(DataComponents.CUSTOM_DATA));

		ItemData.setReforge(stack, null);
		ItemData.setEnchant(stack, "luck", 0);
		ItemData.setStars(stack, 0);
		ItemData.addKills(stack, -5);
		ItemData.setUpgraded(stack, false);
		ItemData.editExtra(stack, extra -> extra.remove("x"));
		assertFalse(stack.has(DataComponents.CUSTOM_DATA));
		assertNull(ItemData.of(stack).reforge());
		assertTrue(ItemStack.isSameItemSameComponents(stack, TestItems.stack("test_axe")));
	}

	@Test
	void identicalMaterialsMerge() {
		assertTrue(ItemStack.isSameItemSameComponents(TestItems.stack("test_ore"), TestItems.stack("test_ore")));
	}

	@Test
	void differentStateNeverMerges() {
		ItemStack plain = TestItems.stack("test_axe");
		ItemStack reforged = TestItems.stack("test_axe");
		ItemData.setReforge(reforged, "keen");
		ItemStack upgraded = TestItems.stack("test_axe");
		ItemData.setUpgraded(upgraded, true);
		ItemStack enchanted = TestItems.stack("test_axe");
		ItemData.setEnchant(enchanted, "luck", 1);
		ItemStack otherEnchant = TestItems.stack("test_axe");
		ItemData.setEnchant(otherEnchant, "luck", 2);

		assertFalse(ItemStack.isSameItemSameComponents(plain, reforged));
		assertFalse(ItemStack.isSameItemSameComponents(plain, upgraded));
		assertFalse(ItemStack.isSameItemSameComponents(upgraded, reforged));
		assertFalse(ItemStack.isSameItemSameComponents(enchanted, otherEnchant));
		ItemStack sameUpgrade = TestItems.stack("test_axe");
		ItemData.setUpgraded(sameUpgrade, true);
		assertTrue(ItemStack.isSameItemSameComponents(upgraded, sameUpgrade));
	}

	@Test
	void upgradedFlagOnlyCountsForItemsWithAnUpgradedForm() {
		ItemStack ore = TestItems.stack("test_ore");
		ItemData.setUpgraded(ore, true);
		assertFalse(CustomItems.get("test_ore").isUpgraded(ore));
		ItemStack axe = TestItems.stack("test_axe");
		ItemData.setUpgraded(axe, true);
		assertTrue(CustomItems.get("test_axe").isUpgraded(axe));
	}
}
