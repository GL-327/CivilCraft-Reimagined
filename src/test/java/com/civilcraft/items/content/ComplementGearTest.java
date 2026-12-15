package com.civilcraft.items.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Families;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.mastery.WeaponType;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.research.ResearchTree;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The pieces that fill in a line: each has to land in the line it was made for. */
class ComplementGearTest {
	/** Each new weapon, the armour set it goes with and the material they share. */
	private static final String[][] PAIRS = {
		{"sporecap_mace", "sporecap", "minecraft:red_mushroom"}, {"ironbark_mace", "ironbark", "enchanted_oak"},
		{"gourd_pike", "gourd", "enchanted_pumpkin"}, {"wildstalker_crossbow", "wildstalker", "feral_essence"},
		{"soulwick_censer", "soulwick", "soul_ash"}, {"warp_javelin", "warpstride", "warp_filament"},
		{"magmaweave_harpoon", "magmaweave", "magma_scale"}};

	@BeforeAll
	static void content() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
	}

	@AfterAll
	static void clean() {
		TestItems.reset();
	}

	private static boolean uses(String item, String material) {
		for (Recipe recipe : Recipes.byResult(item)) {
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				if (ingredient.id().equals(material)) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	void everyNewWeaponIsMadeOfItsSetsMaterialAndOpensWithIt() {
		for (String[] pair : PAIRS) {
			assertTrue(uses(pair[0], pair[2]), pair[0] + " is not made of " + pair[2]);
			assertTrue(uses(pair[1] + "_chestplate", pair[2]), pair[1] + " is not made of " + pair[2]);
			ResearchNode weapon = ResearchTree.nodeForItem(pair[0]);
			ResearchNode armour = ResearchTree.nodeForItem(pair[1] + "_chestplate");
			assertNotNull(weapon, pair[0]);
			assertEquals(armour, weapon, pair[0] + " opens at another node than " + pair[1]);
		}
	}

	@Test
	void theNewSetsAreWholeAndOpenWithTheirLines() {
		for (String set : new String[] {ComplementGear.MAGMAWEAVE, ComplementGear.LINTWOVEN}) {
			for (String piece : new String[] {"helmet", "chestplate", "leggings", "boots"}) {
				CustomItem item = CustomItems.find(set + "_" + piece);
				assertNotNull(item, set + " " + piece);
				assertEquals(set, item.set());
				assertFalse(Recipes.byResult(item.id()).isEmpty(), item.id() + " has no recipe");
			}
		}
		assertEquals(ResearchTree.nodeForItem("magmaweave_rod"), ResearchTree.nodeForItem("magmaweave_chestplate"));
		assertEquals("rift_3", ResearchTree.nodeForItem("lintwoven_helmet").id());
	}

	@Test
	void aSetAndItsWeaponAreOneFamily() {
		List<CustomItem> items = List.of(CustomItems.get("ironbark_helmet"), CustomItems.get("ironbark_chestplate"), CustomItems.get("ironbark_mace"),
			CustomItems.get("magmaweave_boots"), CustomItems.get("magmaweave_harpoon"), CustomItems.get("magmaweave_rod"));
		List<Families.Family> families = Families.of(items);
		assertEquals(2, families.size());
		assertEquals(3, families.get(0).items().size());
		assertEquals(3, families.get(1).items().size());
	}

	@Test
	void theWeaponsAreOfTheKindsThatWereMissing() {
		Map<String, WeaponType> types = Map.of("sporecap_mace", WeaponType.HAMMER, "ironbark_mace", WeaponType.HAMMER, "soulwick_censer", WeaponType.HAMMER,
			"gourd_pike", WeaponType.SPEAR, "magmaweave_harpoon", WeaponType.SPEAR, "warp_javelin", WeaponType.THROWN,
			"wildstalker_crossbow", WeaponType.CROSSBOW);
		types.forEach((id, type) -> assertEquals(type, WeaponType.of(CustomItems.get(id)), id));
		assertEquals(ItemKind.MACE, CustomItems.get("ironbark_mace").kind());
		assertEquals(net.minecraft.world.item.Items.CROSSBOW, CustomItems.get("wildstalker_crossbow").look().base());
	}
}
