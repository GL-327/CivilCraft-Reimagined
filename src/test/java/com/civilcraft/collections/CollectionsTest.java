package com.civilcraft.collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Gates;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Sets;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.Enchants;
import com.civilcraft.skills.Skill;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CollectionsTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void content() {
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void thirtyThreeCollectionsWithTheCatalogLadders() {
		assertEquals(33, CollectionTable.all().size());
		assertEquals(9, CollectionTable.of(Skill.MINING).size());
		assertEquals(7, CollectionTable.of(Skill.FARMING).size());
		assertEquals(4, CollectionTable.of(Skill.FORAGING).size());
		assertEquals(5, CollectionTable.of(Skill.FISHING).size());
		assertEquals(8, CollectionTable.of(Skill.COMBAT).size());
		assertEquals(150_000, CollectionTable.byKey("cobblestone").threshold(7));
		assertEquals(80_000, CollectionTable.byKey("iron").threshold(7));
		assertEquals(35_000, CollectionTable.byKey("diamond").threshold(7));
		assertEquals(6_000, CollectionTable.byKey("brine_scale").threshold(7));
		assertEquals(10, CollectionTable.byKey("feral_essence").threshold(1));
	}

	@Test
	void tiersFollowTheThresholds() {
		Collection iron = CollectionTable.byKey("iron");
		assertEquals(0, iron.tierOf(49));
		assertEquals(1, iron.tierOf(50));
		assertEquals(2, iron.tierOf(250));
		assertEquals(4, iron.tierOf(5_000));
		assertEquals(7, iron.tierOf(1_000_000));
	}

	/** Gear from the gathering, tool and fishing catalogs that is still to be built; this list must shrink, never grow. */
	private static final Set<String> NOT_BUILT_YET = Set.of(
		"set:prospector", "tempered_pickaxe", "the_gavel", "seismic_pickaxe", "daniels_pickaxe", "hpebm_mk1", "hpebm_mk2", "hpebm_mk3", "hpebm_mk4",
		"set:deepdelver", "set:colossus", "furrow_hoe", "garden_heart_overalls", "set:tiller", "set:harvestwarden", "bountiful_hoe", "hermes_shoes",
		"splitting_axe", "harveys_stick", "timberfall_axe", "set:canopy", "riverglass_rod", "set:angler", "tidecaller_rod", "set:tideborn",
		"magmaweave_rod", "galeshear_bow", "ender_phase_helmet", "emberline_rod", "riftbinder_staff");

	private static boolean real(String unlock) {
		String[] parts = unlock.split(":");
		return switch (parts[0]) {
			case "set" -> Sets.find(parts[1]) != null;
			case "book" -> Enchants.get(parts[1]) != null && Enchants.get(parts[1]).max() >= Integer.parseInt(parts[2]);
			default -> CustomItems.exists(unlock);
		};
	}

	@Test
	void everyUnlockIsARealItemSetOrBookOrOnTheNotBuiltYetList() {
		List<String> missing = new ArrayList<>();
		List<String> builtAfterAll = new ArrayList<>();
		for (Collection collection : CollectionTable.all()) {
			for (int tier = 1; tier <= Collection.MAX_TIER; tier++) {
				for (String unlock : collection.unlocksAt(tier)) {
					if (!real(unlock) && !NOT_BUILT_YET.contains(unlock)) {
						missing.add(collection.key() + " " + tier + ": " + unlock);
					}
					if (real(unlock) && NOT_BUILT_YET.contains(unlock)) {
						builtAfterAll.add(unlock);
					}
				}
			}
		}
		assertTrue(missing.isEmpty(), "Unlocks that nothing provides: " + missing);
		assertTrue(builtAfterAll.isEmpty(), "Built now, remove from NOT_BUILT_YET: " + builtAfterAll);
	}

	@Test
	void everyCollectionGateInTheRecipesNamesARealTier() {
		Set<String> seen = new java.util.HashSet<>();
		for (Recipe recipe : Recipes.all()) {
			for (Recipe.Gate gate : recipe.gates()) {
				if (gate.type().equals("collection")) {
					String[] parts = gate.arg().split(":");
					Collection collection = CollectionTable.byKey(parts[0]);
					assertNotNull(collection, gate.arg());
					int tier = Integer.parseInt(parts[1]);
					assertTrue(tier >= 1 && tier <= Collection.MAX_TIER, gate.arg());
					seen.add(gate.arg());
				}
			}
		}
		assertFalse(seen.isEmpty());
	}

	@Test
	void gateProviderOpensAtTheTierAndSaysWhatItNeeds() {
		Collecting.registerGate();
		assertTrue(Gates.describe(new Recipe.Gate("collection", "iron:3")).contains("Iron Ingot Collection III"));
		assertTrue(Collecting.reached(key -> 3, "iron:3"));
		assertFalse(Collecting.reached(key -> key.equals("iron") ? 2 : 7, "iron:3"));
		assertTrue(Collecting.reached(key -> key.equals("iron") ? 4 : 0, "iron:2"));
	}

	@Test
	void rawItemsMapToTheirCollection() {
		assertEquals("iron", CollectionTable.byItem("minecraft:raw_iron").key());
		assertEquals("iron", CollectionTable.byItem("minecraft:iron_ingot").key());
		assertEquals("oak", CollectionTable.byItem("minecraft:oak_log").key());
		assertEquals("brine_scale", CollectionTable.byItem("brine_scale").key());
		assertEquals("feral_essence", CollectionTable.byItem("feral_essence").key());
		assertNull(CollectionTable.byItem("enchanted_iron"));
		assertNull(CollectionTable.byItem("minecraft:dirt"));
	}

	@Test
	void aCustomItemThatLooksLikeARawItemDoesNotCount() {
		CustomItem.of("test_lookalike", "Lookalike", ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.IRON_INGOT)).register();
		ItemStack stack = CustomItems.stack("test_lookalike", 5);
		assertEquals("test_lookalike", CustomItems.idOf(stack));
		assertNull(CollectionTable.byItem(CustomItems.idOf(stack)));
	}
}
