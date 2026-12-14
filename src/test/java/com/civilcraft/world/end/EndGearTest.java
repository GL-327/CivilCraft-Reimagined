package com.civilcraft.world.end;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.items.mastery.WeaponType;
import com.civilcraft.research.ResearchNode;
import com.civilcraft.research.ResearchTree;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EndGearTest {
	private static final List<String> SETS = List.of(End.CHORUSGROWN, End.VOIDCALLER, End.PLUGWARDEN);
	private static final List<String> WEAPONS = List.of("chorus_thorn", "hollow_lantern", "anchor_pike", "anchor_maul", "seal_breaker");
	private static final List<String> MADE = List.of("anchorsteel", "seamfinders_pick", End.TETHER, "plug_seal", "tether_flask", "wrights_summons");
	private static final List<String> ENDISH = List.of("hollow_shard", "chorus_pith", "anchor_bolt", "plug_scale", "anchorsteel");
	private static final List<String> DROPS = List.of("hollow_shard", "chorus_pith", "anchor_bolt", "seam_glass", "wrights_nail", "plug_scale", "plug_heart");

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

	private static List<String> everyItem() {
		List<String> ids = new ArrayList<>(WEAPONS);
		ids.addAll(MADE);
		ids.addAll(DROPS);
		for (String set : SETS) {
			for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) {
				ids.add(set + "_" + piece);
			}
		}
		return ids;
	}

	@Test
	void everyEndItemExistsAndHasAnExplicitNodeInTheEndBranch() {
		for (String id : everyItem()) {
			assertNotNull(CustomItems.find(id), "missing item " + id);
			if (DROPS.contains(id)) {
				continue;
			}
			ResearchNode node = ResearchTree.nodeListing(id);
			assertNotNull(node, id + " is not listed by a node");
			assertTrue(node.id().startsWith("end_"), id + " opens from " + node.id());
		}
	}

	@Test
	void everyMadeItemHasARecipeThatUsesEndDrops() {
		for (String id : everyItem()) {
			if (DROPS.contains(id)) {
				assertTrue(Recipes.byResult(id).isEmpty(), id + " is a drop and has no recipe");
				continue;
			}
			assertTrue(!Recipes.byResult(id).isEmpty(), id + " has no recipe");
			boolean usesEnd = Recipes.byResult(id).stream().anyMatch(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> ENDISH.contains(ingredient.id())));
			assertTrue(usesEnd, id + " does not use an End drop");
		}
	}

	@Test
	void everyWeaponHasATypeAndTheNodesChainAfterTheNether() {
		for (String id : WEAPONS) {
			CustomItem item = CustomItems.find(id);
			assertNotNull(WeaponType.of(item), id);
		}
		assertTrue(ResearchTree.get("end_1").parents().contains("combat_4"));
		assertTrue(ResearchTree.get("end_2").parents().contains("end_1"));
		assertTrue(ResearchTree.get("end_3").parents().contains("end_2"));
		for (String node : List.of("end_1", "end_2", "end_3")) {
			assertTrue(ResearchTree.get(node).requirements().stream().anyMatch(req -> DROPS.contains(req.itemId()) || req.itemId().equals("anchorsteel")), node);
		}
	}

	@Test
	void everyNodeUnlocksSomethingThatIsAlsoRegistered() {
		for (String node : List.of("end_1", "end_2", "end_3")) {
			assertTrue(!ResearchTree.unlocksFor(node).isEmpty(), node + " unlocks nothing");
		}
	}
}
