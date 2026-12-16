package com.civilcraft.world.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class StructureLootTest {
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
	void everyReferencedItemExistsAndIsEarly() {
		for (StructureLoot.Rule rule : StructureLoot.RULES) {
			assertTrue(rule.percent() >= 8 && rule.percent() <= 25, rule.match());
			for (StructureLoot.Line line : rule.parsed()) {
				CustomItem item = CustomItems.find(line.item());
				assertNotNull(item, line.item() + " in " + rule.match());
				assertTrue(item.tier() <= 2, line.item() + " is tier " + item.tier());
				assertTrue(item.rarity().ordinal() <= Rarity.RARE.ordinal(), line.item());
			}
		}
	}

	@Test
	void tablesAreMatchedByPath() {
		assertEquals("chests/village/village_toolsmith", StructureLoot.ruleFor("chests/village/village_toolsmith").match());
		assertEquals("chests/village/village_", StructureLoot.ruleFor("chests/village/village_mason").match());
		assertEquals("chests/shipwreck_", StructureLoot.ruleFor("chests/shipwreck_map").match());
		assertNull(StructureLoot.ruleFor("chests/end_city_treasure"));
	}

	@Test
	void emptyWeightGivesTheShare() {
		assertEquals(9, StructureLoot.emptyWeight(1, 10));
		assertEquals(3, StructureLoot.emptyWeight(1, 25));
	}
}
