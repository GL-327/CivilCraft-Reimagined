package com.civilcraft.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WoodTest {
	@Test
	void aLogNeedTakesEveryOverworldSpecies() {
		for (String species : new String[] {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak"}) {
			assertTrue(Wood.matches("minecraft:oak_log", "minecraft:" + species + "_log"), species);
		}
	}

	@Test
	void eachKindOnlyTakesItself() {
		assertFalse(Wood.matches("minecraft:oak_log", "minecraft:oak_planks"));
		assertFalse(Wood.matches("minecraft:oak_log", "minecraft:oak_wood"));
		assertFalse(Wood.matches("minecraft:oak_log", "minecraft:stripped_oak_log"));
		assertFalse(Wood.matches("minecraft:stripped_oak_log", "minecraft:birch_log"));
		assertTrue(Wood.matches("minecraft:stripped_oak_log", "minecraft:stripped_birch_log"));
		assertTrue(Wood.matches("minecraft:oak_wood", "minecraft:spruce_wood"));
		assertTrue(Wood.matches("minecraft:oak_planks", "minecraft:bamboo_planks"));
		assertFalse(Wood.matches("minecraft:oak_planks", "minecraft:oak_log"));
	}

	@Test
	void otherItemsNeedTheExactItem() {
		assertNull(Wood.of("minecraft:cobblestone"));
		assertNull(Wood.of("minecraft:apple"));
		assertNull(Wood.of("enchanted_iron"));
		assertNull(Wood.of("minecraft:log"));
		assertTrue(Wood.matches("minecraft:cobblestone", "minecraft:cobblestone"));
		assertFalse(Wood.matches("minecraft:cobblestone", "minecraft:andesite"));
		assertFalse(Wood.matches("minecraft:oak_log", "civilcraft_log"));
	}

	@Test
	void theLabelNamesTheKind() {
		assertEquals("Any log", Wood.label("minecraft:oak_log"));
		assertEquals("Any planks", Wood.label("minecraft:spruce_planks"));
		assertEquals("Any stripped log", Wood.label("minecraft:stripped_acacia_log"));
		assertEquals("Any wood", Wood.label("minecraft:birch_wood"));
		assertNull(Wood.label("minecraft:stick"));
	}
}
