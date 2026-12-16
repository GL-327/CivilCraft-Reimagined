package com.civilcraft.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.enchant.CustomEnchantsMenu;
import com.civilcraft.items.enchant.Enchant;
import com.civilcraft.items.enchant.Enchants;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ResearchAndEnchantsCodexTest {
	@BeforeAll
	static void setup() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void freshPlayersStartWithVanillaRecipesOnlyAndEveryCustomRecipeMapsToANode() {
		assertEquals(0, ResearchTree.STARTER_ITEMS.size());
		assertEquals("first_steps", ResearchTree.nodeForItem("flint_pick").id());
		int starterRecipes = 0;
		int gatedRecipes = 0;
		for (Recipe recipe : Recipes.all()) {
			ResearchNode node = ResearchTree.nodeFor(recipe);
			if (node == null) {
				assertTrue(ResearchTree.STARTER_ITEMS.contains(recipe.result()) || ResearchTree.isFree(recipe.result()) || recipe.result().startsWith("minecraft:"),
					"Unexpected ungated recipe: " + recipe.result());
				// Refining a copy's ore is free on purpose: its tunnel asks for it.
				starterRecipes += ResearchTree.isFree(recipe.result()) ? 0 : 1;
			} else {
				assertNotNull(ResearchTree.get(node.id()), "Unknown node " + node.id());
				gatedRecipes++;
			}
		}
		assertTrue(starterRecipes <= 6, "Expected very few starter recipes, got " + starterRecipes);
		assertTrue(gatedRecipes >= 1000, "Expected 1000+ custom recipes gated behind Research Tree, got " + gatedRecipes);
	}

	@Test
	void researchTreeIsAValidAcyclicGraphWithValidItemRequirements() {
		assertTrue(ResearchTree.all().size() >= 29, "The tree is the shared spine, six branches and the three End nodes");
		for (ResearchNode node : ResearchTree.all()) {
			for (String parentId : node.parents()) {
				assertNotNull(ResearchTree.get(parentId), node.id() + " references missing parent " + parentId);
			}
			// Acyclic check via DFS
			Set<String> visiting = new HashSet<>();
			checkAcyclic(node.id(), visiting);

			// Every requirement item (and optional alternative) must exist in Minecraft or CivilCraft!
			for (ResearchNode.Req req : node.requirements()) {
				assertTrue(CustomItems.exists(req.itemId()), node.id() + " has unknown requirement item " + req.itemId());
				if (req.altItemId() != null) {
					assertTrue(CustomItems.exists(req.altItemId()), node.id() + " has unknown alt item " + req.altItemId());
				}
			}
		}
	}

	private static void checkAcyclic(String id, Set<String> visiting) {
		assertTrue(visiting.add(id), "Cycle detected at research node " + id);
		ResearchNode node = ResearchTree.get(id);
		if (node != null) {
			for (String parent : node.parents()) {
				checkAcyclic(parent, visiting);
			}
		}
		visiting.remove(id);
	}

	@Test
	void allEightSpecializationBranchesSplitFromBranchNexus() {
		int branches = 0;
		for (ResearchBranch branch : ResearchBranch.values()) {
			if (!branch.isSpecialization()) {
				continue;
			}
			branches++;
			var nodes = ResearchTree.byBranch(branch);
			assertFalse(nodes.isEmpty(), branch + " should have nodes");
			assertTrue(nodes.getFirst().parents().contains("branch_nexus"),
				branch + " Tier 1 should branch from branch_nexus");
		}
		assertEquals(8, branches);
		assertEquals("first_steps", ResearchTree.nodeForItem("flint_pick").id());
		assertNotNull(ResearchTree.nodeForItem("andesite_pickaxe"));
		assertNotNull(ResearchTree.nodeForItem("tempered_pickaxe"));
		assertNotNull(ResearchTree.nodeForItem("stormcaller_staff"));
	}

	@Test
	void customEnchantsCodexCoversEveryCustomRegistryAndVanillaEnchant() {
		int vanillaCount = 0;
		int customCount = 0;
		for (Enchant e : Enchants.all()) {
			if (e.origin() == Enchant.Origin.VANILLA) {
				vanillaCount++;
			} else {
				customCount++;
			}
			for (int lvl = 1; lvl <= e.max(); lvl++) {
				String desc = CustomEnchantsMenu.describe(e, lvl);
				assertNotNull(desc, e.id());
				assertFalse(desc.isBlank(), e.id() + " blank at level " + lvl);
				assertFalse(desc.contains("\u2014") || desc.contains("\u2013"), e.id() + " has banned dash");
			}
		}
		assertTrue(vanillaCount >= 35, "Expected 35+ vanilla enchants, got " + vanillaCount);
		assertTrue(customCount >= 50, "Expected 50+ custom/mod enchants, got " + customCount);

		// Spot check vanilla custom-stat explanations
		assertTrue(CustomEnchantsMenu.describeVanilla("sharpness", 5).contains("+25 Base Damage"));
		assertTrue(CustomEnchantsMenu.describeVanilla("protection", 4).contains("+24 Defense"));
		assertTrue(CustomEnchantsMenu.describeVanilla("efficiency", 5).contains("+60 Mining Speed"));
		assertTrue(CustomEnchantsMenu.describeVanilla("lunge", 3).contains("+12 Base Damage"));
		assertTrue(CustomEnchantsMenu.describeVanilla("unbreaking", 3).contains("30% chance an ability of this item costs no mana"));
		assertTrue(CustomEnchantsMenu.describeVanilla("mending", 1).contains("health and mana"));
	}

	@Test
	void everySideTreeIsARootAndTwoForksOfThree() {
		for (ResearchPerk.Section section : ResearchPerk.Section.values()) {
			for (ResearchBranch branch : ResearchPerks.BRANCHES) {
				var perks = ResearchPerks.of(section, branch);
				assertEquals(7, perks.size(), section + " " + branch);
				Set<Integer> slots = new HashSet<>();
				int roots = 0;
				for (ResearchPerk perk : perks) {
					assertTrue(slots.add(perk.slot()), perk.id() + " shares a slot");
					assertTrue(CustomItems.exists(perk.costItem()), perk.id() + " costs unknown " + perk.costItem());
					assertTrue(perk.costCount() >= 1 && perk.costCount() <= 64, perk.id());
					if (perk.parent() == null) {
						roots++;
					} else {
						ResearchPerk parent = ResearchPerks.get(perk.parent());
						assertNotNull(parent, perk.id() + " has no parent " + perk.parent());
						assertEquals(section, parent.section());
						assertEquals(branch, parent.branch());
					}
				}
				assertEquals(1, roots, section + " " + branch);
			}
		}
	}

	@Test
	void everySupplyNodeOpensSomethingTheShopBuysButDoesNotSell() {
		for (ResearchPerk perk : ResearchPerks.all()) {
			if (perk.effect() instanceof ResearchPerk.ShopUnlock unlock) {
				var entry = com.civilcraft.economy.shop.ShopCatalog.find(unlock.itemId());
				assertNotNull(entry, perk.id() + ": the shop does not know " + unlock.itemId());
				assertTrue(entry.sell() > 0 && !entry.sold(), perk.id() + ": " + unlock.itemId() + " is already sold or has no price");
				assertEquals(unlock.itemId(), perk.costItem(), perk.id() + " should cost what it opens");
			}
		}
	}

	@Test
	void everySupplyLineOpensItsOwnItemAndTheShopCanFindItsLine() {
		assertEquals(6, ResearchPerks.BRANCHES.size());
		Set<String> opened = new HashSet<>();
		for (ResearchPerk perk : ResearchPerks.all()) {
			if (perk.effect() instanceof ResearchPerk.ShopUnlock unlock) {
				assertTrue(opened.add(unlock.itemId()), unlock.itemId() + " is opened by two Supply Lines");
				assertEquals(perk, ResearchPerks.supplyFor(unlock.itemId()));
			}
		}
		assertEquals(42, opened.size());
		assertEquals(null, ResearchPerks.supplyFor("bedrock"));
	}

	@Test
	void whatANodeOpensIsWhatTheRecipesSayItOpens() {
		java.util.Map<String, Set<String>> expected = new java.util.HashMap<>();
		for (com.civilcraft.items.CustomItem item : CustomItems.all()) {
			boolean made = !Recipes.byResult(item.id()).isEmpty() || !Recipes.byBase(item.id()).isEmpty();
			ResearchNode node = made ? ResearchTree.nodeForItem(item.id()) : null;
			if (node != null) {
				expected.computeIfAbsent(node.id(), id -> new HashSet<>()).add(item.id());
			}
		}
		for (ResearchNode node : ResearchTree.all()) {
			Set<String> kept = new HashSet<>();
			ResearchTree.unlocksFor(node.id()).forEach(item -> kept.add(item.id()));
			assertEquals(expected.getOrDefault(node.id(), Set.of()), kept, node.id());
		}
	}

	@Test
	void everyTunnelSalvageNodeOpensRecipes() {
		for (ResearchNode node : ResearchTree.byBranch(ResearchBranch.RIFT)) {
			assertFalse(ResearchTree.unlocksFor(node.id()).isEmpty(), node.id() + " opens nothing");
		}
		assertEquals("rift_4", ResearchTree.nodeForItem("lost_property_box").id());
	}

	@Test
	void theTreePageHasRoomForEveryBranchAndEveryNode() {
		assertTrue(ResearchBranch.values().length - 1 <= ResearchMenu.DOORS, "a branch has no door on the front page");
		assertTrue(ResearchTree.byBranch(ResearchBranch.TRUNK).size() <= ResearchMenu.TRUNK_ROOM, "the trunk has nodes the front page cannot show");
		for (ResearchBranch branch : ResearchBranch.values()) {
			assertTrue(ResearchTree.byBranch(branch).size() <= ResearchMenu.ROOM, branch + " has nodes its page cannot show");
		}
	}
}
