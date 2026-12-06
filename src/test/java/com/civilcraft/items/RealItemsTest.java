package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The item registry is frozen in tests, so this only covers building the properties of every kind. */
class RealItemsTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		TestItems.reset();
	}

	@Test
	void everyKindBuildsItsProperties() {
		for (ItemKind kind : ItemKind.values()) {
			Look look = Look.of(Items.IRON_SWORD);
			if (kind.isArmor()) {
				look = look.armor(ArmorLook.IRON, 0x336699);
			}
			CustomItem def = CustomItem.of("test_" + kind.name().toLowerCase(), "Test", kind, Rarity.COMMON).look(look).tier(2);
			Item.Properties properties = RealItems.properties(def);
			assertNotNull(properties);
		}
	}
}
