package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class TableCustomsTest {
	@Test
	void theEnchantingMenuLoadsWithItsMixin() {
		assertDoesNotThrow(() -> Class.forName("net.minecraft.world.inventory.EnchantmentMenu"));
	}

	@Test
	void levelsClimbWithTheCostAndStayInRange() {
		Random random = new Random(1);
		for (int i = 0; i < 200; i++) {
			int low = TableCustoms.levelFor(5, 1, random);
			int high = TableCustoms.levelFor(5, LevelCaps.MAX_COST, random);
			assertEquals(1, low);
			assertTrue(high >= 4 && high <= 5, "level " + high);
		}
	}
}
