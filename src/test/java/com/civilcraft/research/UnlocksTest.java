package com.civilcraft.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** How what a node opens is sorted into sets and columns, and cut into pages. */
class UnlocksTest {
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

	private static List<CustomItem> items(String... ids) {
		List<CustomItem> out = new ArrayList<>();
		for (String id : ids) {
			out.add(CustomItems.get(id));
		}
		return out;
	}

	private static Unlocks.Line set(Unlocks.Sorted sorted, String key) {
		return sorted.sets().stream().filter(line -> line.key().equals(key)).findFirst().orElseThrow();
	}

	@Test
	void aSetTakesItsArmourAndWhatIsMadeOfTheSameStuff() {
		Unlocks.Sorted sorted = Unlocks.sort(items("warpstride_helmet", "warpstride_chestplate", "warpstride_leggings", "warpstride_boots", "warp_fang",
			"warp_javelin", "soulwick_staff", "coolant_coil"));
		assertEquals(1, sorted.sets().size());
		Unlocks.Line warpstride = set(sorted, "warpstride");
		assertEquals(List.of("warpstride_helmet", "warpstride_chestplate", "warpstride_leggings", "warpstride_boots"), warpstride.armour().stream().map(CustomItem::id).toList());
		assertEquals(Set.of("warp_fang", "warp_javelin"), new HashSet<>(warpstride.weapons().stream().map(CustomItem::id).toList()));
		// The staff is made of another set's ash and the coil is no weapon: both stand alone.
		assertEquals(List.of(CustomItems.get("soulwick_staff")), sorted.loose().get(Unlocks.Group.WEAPONS));
		assertEquals(List.of(CustomItems.get("coolant_coil")), sorted.loose().get(Unlocks.Group.TALISMANS));
	}

	@Test
	void aBowThatOnlyTakesALittleStringDoesNotJoinAStringSet() {
		Unlocks.Sorted sorted = Unlocks.sort(items("rawhide_helmet", "rawhide_chestplate", "rawhide_leggings", "rawhide_boots", "drawthread_bow"));
		assertTrue(set(sorted, "rawhide").weapons().isEmpty());
		assertEquals(List.of(CustomItems.get("drawthread_bow")), sorted.loose().get(Unlocks.Group.WEAPONS));
	}

	@Test
	void toolsThatShareANameButNoArmourAreNotASet() {
		Unlocks.Sorted sorted = Unlocks.sort(items("kettle_axe", "kettle_hoe"));
		assertTrue(sorted.sets().isEmpty());
		assertEquals(1, sorted.loose().get(Unlocks.Group.WEAPONS).size());
		assertEquals(1, sorted.loose().get(Unlocks.Group.TOOLS).size());
	}

	@Test
	void everyKindOfItemHasAGroupAndNothingIsLeftOver() {
		for (ResearchNode node : ResearchTree.all()) {
			List<CustomItem> unlocks = ResearchTree.unlocksFor(node.id());
			Unlocks.Sorted sorted = Unlocks.sort(unlocks);
			int placed = sorted.sets().stream().mapToInt(line -> line.items().size()).sum() + sorted.loose().values().stream().mapToInt(List::size).sum();
			assertEquals(unlocks.size(), placed, node.id());
			int shown = 0;
			for (Unlocks.Page page : sorted.pages()) {
				assertTrue(page.sets().size() <= Unlocks.ROWS && page.columns().size() <= Unlocks.WIDE, node.id());
				if (!page.columns().isEmpty()) {
					assertTrue(page.sets().size() + 1 + page.columnRows() <= Unlocks.ROWS, node.id() + " runs off the page");
					assertTrue(page.columnRows() >= Unlocks.LEAST, node.id());
				}
				for (Unlocks.Column column : page.columns()) {
					assertFalse(column.items().isEmpty());
					assertTrue(column.items().size() <= page.columnRows(), node.id());
					shown += column.items().size();
				}
				for (Unlocks.Line line : page.sets()) {
					shown += line.items().size();
					assertFalse(line.armour().isEmpty(), line.key() + " is a set with nothing to wear");
				}
			}
			assertEquals(unlocks.size(), shown, node.id());
		}
		assertEquals(Unlocks.Group.ENCHANTED, Unlocks.Group.of(CustomItems.get("enchanted_iron")));
		assertEquals(Unlocks.Group.PARTS, Unlocks.Group.of(CustomItems.get("tunnel_lint")));
		assertEquals(Unlocks.Group.ARTIFACTS, Unlocks.Group.of(CustomItems.get("laser_drill")));
		assertEquals(Unlocks.Group.ARMOUR, Unlocks.Group.of(CustomItems.get("hermes_shoes")));
	}

	@Test
	void columnsGoUnderTheSetsWhenTheyFitAndOnTheirOwnPageWhenTheyDoNot() {
		Unlocks.Line line = new Unlocks.Line("x", "X", items("ironbark_helmet", "ironbark_boots"));
		Map<Unlocks.Group, List<CustomItem>> few = new EnumMap<>(Unlocks.Group.class);
		few.put(Unlocks.Group.WEAPONS, items("feral_blade", "ashwood_bow", "boot_knife"));
		few.put(Unlocks.Group.PARTS, items("tunnel_lint"));

		List<Unlocks.Page> under = Unlocks.pages(List.of(line, line), few);
		assertEquals(1, under.size());
		assertEquals(2, under.getFirst().headingRow());
		assertEquals(6, under.getFirst().columnRows());
		assertEquals(2, under.getFirst().columns().size());

		// Seven sets leave one row under the headings, which is too few.
		List<Unlocks.Page> apart = Unlocks.pages(List.of(line, line, line, line, line, line, line), few);
		assertEquals(2, apart.size());
		assertEquals(Unlocks.ROWS, apart.get(0).headingRow());
		assertEquals(0, apart.get(1).headingRow());
		assertEquals(8, apart.get(1).columnRows());

		// A group with more than a column holds takes the next column too, under the same heading.
		Map<Unlocks.Group, List<CustomItem>> many = new EnumMap<>(Unlocks.Group.class);
		many.put(Unlocks.Group.WEAPONS, items("feral_blade", "ashwood_bow", "boot_knife", "bone_club", "flint_knife", "reed_spear", "greenwood_bow",
			"fieldstone_hammer", "knotted_staff"));
		List<Unlocks.Page> wide = Unlocks.pages(List.of(), many);
		assertEquals(2, wide.getFirst().columns().size());
		assertEquals(8, wide.getFirst().columns().get(0).items().size());
		assertEquals(1, wide.getFirst().columns().get(1).items().size());

		// Ten sets are a full page of nine and then one more with the columns under it.
		List<Unlocks.Line> ten = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			ten.add(line);
		}
		List<Unlocks.Page> pages = Unlocks.pages(ten, few);
		assertEquals(2, pages.size());
		assertEquals(9, pages.get(0).sets().size());
		assertEquals(1, pages.get(1).sets().size());
		assertEquals(1, pages.get(1).headingRow());
	}
}
