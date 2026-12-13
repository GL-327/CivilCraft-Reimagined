package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.ItemKind;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VanillaEnchantsTest {
	@Test
	void sharpnessAndPowerBuffBaseWeaponStats() {
		StatMap sword = VanillaEnchants.stats(EnumSet.of(ItemKind.SWORD), Map.of("sharpness", 5), 40, 0);
		assertEquals(35, sword.get(Stat.DAMAGE), 1e-9);
		assertEquals(15, sword.get(Stat.STRENGTH), 1e-9);

		StatMap spear = VanillaEnchants.stats(EnumSet.of(ItemKind.SPEAR), Map.of("sharpness", 3, "lunge", 2), 30, 0);
		assertEquals(15 + 4.5 + 8, spear.get(Stat.DAMAGE), 1e-9);
		assertEquals(9, spear.get(Stat.STRENGTH), 1e-9);
		assertEquals(8, spear.get(Stat.SPEED), 1e-9);

		StatMap bow = VanillaEnchants.stats(EnumSet.of(ItemKind.BOW), Map.of("power", 5), 20, 0);
		assertEquals(30, bow.get(Stat.DAMAGE), 1e-9);
		assertEquals(15, bow.get(Stat.STRENGTH), 1e-9);
	}

	@Test
	void protectionAddsFlatAndScaledDefense() {
		assertEquals(44, VanillaEnchants.protection(4, 100), 1e-9);
		assertEquals(0, VanillaEnchants.protection(0, 100), 1e-9);
		StatMap chest = VanillaEnchants.stats(EnumSet.of(ItemKind.CHESTPLATE), Map.of("protection", 4), 0, 120);
		assertEquals(48, chest.get(Stat.DEFENSE), 1e-9);
	}

	@Test
	void reductionsScalePerLevel() {
		assertEquals(0.68, VanillaEnchants.reduced(VanillaEnchants.elemental(4)), 1e-9);
		assertEquals(0.52, VanillaEnchants.reduced(VanillaEnchants.featherFalling(4)), 1e-9);
		assertEquals(0, VanillaEnchants.reduced(150), 1e-9);
		assertTrue(VanillaEnchants.specialist(5) >= 50);
	}

	@Test
	void toolAndRodEnchantsBecomeStats() {
		StatMap pick = VanillaEnchants.stats(EnumSet.of(ItemKind.PICKAXE), Map.of("efficiency", 5, "fortune", 3), 0, 0);
		assertEquals(60, pick.get(Stat.MINING_SPEED));
		assertEquals(24, pick.get(Stat.MINING_FORTUNE));
		assertEquals(24, VanillaEnchants.stats(EnumSet.of(ItemKind.HOE), Map.of("fortune", 3), 0, 0).get(Stat.FARMING_FORTUNE));
		assertEquals(24, VanillaEnchants.stats(EnumSet.of(ItemKind.TOOL_AXE), Map.of("fortune", 3), 0, 0).get(Stat.FORAGING_FORTUNE));
		assertEquals(12, VanillaEnchants.stats(EnumSet.of(ItemKind.SWORD), Map.of("looting", 3), 0, 0).get(Stat.MAGIC_FIND));
		assertEquals(12, VanillaEnchants.stats(EnumSet.of(ItemKind.SPEAR), Map.of("looting", 3), 0, 0).get(Stat.MAGIC_FIND));
		StatMap rod = VanillaEnchants.stats(EnumSet.of(ItemKind.FISHING_ROD), Map.of("luck_of_the_sea", 3, "lure", 3), 0, 0);
		assertEquals(6, rod.get(Stat.SEA_CREATURE_CHANCE));
		assertEquals(24, rod.get(Stat.FISHING_SPEED));
		assertEquals(0, VanillaEnchants.stats(EnumSet.of(ItemKind.BOW), Map.of("looting", 3, "efficiency", 5), 0, 0).get(Stat.MAGIC_FIND));
	}
}
