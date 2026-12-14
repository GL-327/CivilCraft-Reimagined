package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.mastery.WeaponType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WeaponTypeTest {
	@BeforeAll
	static void content() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		VanillaGear.init();
	}

	@AfterAll
	static void clean() {
		TestItems.reset();
	}

	@Test
	void everyWeaponHasAType() {
		List<String> missing = new ArrayList<>();
		int weapons = 0;
		List<CustomItem> all = new ArrayList<>(CustomItems.all());
		all.addAll(VanillaGear.profiles());
		for (CustomItem item : all) {
			boolean weapon = WeaponType.isWeapon(item.kind(), item.id());
			WeaponType type = WeaponType.of(item);
			if (weapon) {
				weapons++;
				if (type == null) {
					missing.add(item.id());
				}
			} else {
				assertNull(type, item.id());
			}
		}
		assertTrue(weapons > 40);
		assertTrue(missing.isEmpty(), "No weapon type: " + missing);
	}

	@Test
	void vanillaWeaponsGetTypes() {
		assertEquals(WeaponType.THROWN, WeaponType.of(VanillaGear.profiles().stream().filter(i -> i.id().equals("vanilla_trident")).findFirst().orElseThrow()));
		assertEquals(WeaponType.HAMMER, WeaponType.of(VanillaGear.profiles().stream().filter(i -> i.id().equals("vanilla_mace")).findFirst().orElseThrow()));
		assertEquals(WeaponType.CROSSBOW, WeaponType.of(VanillaGear.profiles().stream().filter(i -> i.id().equals("vanilla_crossbow")).findFirst().orElseThrow()));
		assertNotNull(WeaponType.of(VanillaGear.profiles().stream().filter(i -> i.id().equals("vanilla_iron_axe")).findFirst().orElseThrow()));
	}

	@Test
	void ruleUsesKindSpeedAndName() {
		assertEquals(WeaponType.DAGGER, WeaponType.of(ItemKind.DAGGER, 2.5, "x", "Anything"));
		assertEquals(WeaponType.LONGBOW, WeaponType.of(ItemKind.BOW, 4, "x", "The Abyssal Longbow"));
		assertEquals(WeaponType.SHORTBOW, WeaponType.of(ItemKind.BOW, 4, "x", "Ashwood Bow"));
		assertEquals(WeaponType.GREATSWORD, WeaponType.of(ItemKind.SWORD, 1.0, "x", "Heavy Blade"));
		assertEquals(WeaponType.SHORTSWORD, WeaponType.of(ItemKind.SWORD, 2.2, "x", "Quick Blade"));
		assertEquals(WeaponType.HAMMER, WeaponType.of(ItemKind.AXE, 1.0, "x", "Servo Maul"));
		assertNull(WeaponType.of(ItemKind.PICKAXE, 1.2, "x", "Pick"));
	}
}
