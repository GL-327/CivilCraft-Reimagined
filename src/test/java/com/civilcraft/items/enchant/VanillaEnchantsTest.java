package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.civilcraft.items.ItemKind;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VanillaEnchantsTest {
	@Test
	void damagePercentsMatchTheTable() {
		assertEquals(10, VanillaEnchants.sharpness(5), 1e-9);
		assertEquals(25, VanillaEnchants.specialist(5), 1e-9);
		assertEquals(10, VanillaEnchants.power(5), 1e-9);
	}

	@Test
	void protectionAddsAShareOfThePiecesDefense() {
		assertEquals(12, VanillaEnchants.protection(4, 100), 1e-9);
		assertEquals(0, VanillaEnchants.protection(0, 100), 1e-9);
		StatMap chest = VanillaEnchants.stats(EnumSet.of(ItemKind.CHESTPLATE), Map.of("protection", 4), 120);
		assertEquals(14.4, chest.get(Stat.DEFENSE), 1e-9);
	}

	@Test
	void reductionsScalePerLevel() {
		assertEquals(0.92, VanillaEnchants.reduced(VanillaEnchants.elemental(4)), 1e-9);
		assertEquals(0.68, VanillaEnchants.reduced(VanillaEnchants.featherFalling(4)), 1e-9);
		assertEquals(0, VanillaEnchants.reduced(150), 1e-9);
	}

	@Test
	void toolAndRodEnchantsBecomeStats() {
		StatMap pick = VanillaEnchants.stats(EnumSet.of(ItemKind.PICKAXE), Map.of("efficiency", 5, "fortune", 3), 0);
		assertEquals(30, pick.get(Stat.MINING_SPEED));
		assertEquals(15, pick.get(Stat.MINING_FORTUNE));
		assertEquals(15, VanillaEnchants.stats(EnumSet.of(ItemKind.HOE), Map.of("fortune", 3), 0).get(Stat.FARMING_FORTUNE));
		assertEquals(15, VanillaEnchants.stats(EnumSet.of(ItemKind.TOOL_AXE), Map.of("fortune", 3), 0).get(Stat.FORAGING_FORTUNE));
		assertEquals(9, VanillaEnchants.stats(EnumSet.of(ItemKind.SWORD), Map.of("looting", 3), 0).get(Stat.MAGIC_FIND));
		StatMap rod = VanillaEnchants.stats(EnumSet.of(ItemKind.FISHING_ROD), Map.of("luck_of_the_sea", 3, "lure", 3), 0);
		assertEquals(3, rod.get(Stat.SEA_CREATURE_CHANCE));
		assertEquals(15, rod.get(Stat.FISHING_SPEED));
		assertEquals(0, VanillaEnchants.stats(EnumSet.of(ItemKind.BOW), Map.of("looting", 3, "efficiency", 5), 0).get(Stat.MAGIC_FIND));
	}
}
