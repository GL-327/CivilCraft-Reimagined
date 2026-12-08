package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ItemTagsTest {
	@BeforeAll
	static void content() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void everyItemHasATagOrIsListedAsUntagged() {
		for (CustomItem item : CustomItems.all()) {
			String tag = ItemTags.line(item, false);
			if (ItemTags.UNTAGGED.contains(item.id())) {
				assertNull(tag, item.id());
			} else {
				assertNotNull(tag, item.id() + " has no tag");
				assertTrue(tag.startsWith("&8[MFLUX") && tag.endsWith("]"), tag);
				assertTrue(!tag.contains("\u2014"), tag);
			}
		}
	}

	@Test
	void slayerGearTagFollowsTheUpgrade() {
		CustomItem helmet = CustomItems.get("broodsilk_helmet");
		assertEquals("&8[MFLUX: Field-tested containment gear | CRD-002]", ItemTags.line(helmet, false));
		assertEquals("&8[MFLUX: Upgraded containment gear | CRD-002-T2]", ItemTags.line(helmet, true));
	}

	@Test
	void groupsPickTheirClass() {
		assertEquals("&8[MFLUX: Specimen residue | CRD-006]", ItemTags.line(CustomItems.get("deep_residue"), false));
		assertEquals("&8[MFLUX: Processed site material | Grade III]", ItemTags.line(CustomItems.get("refined_gold"), false));
		assertEquals("&8[MFLUX: Mk.IV prototype | Research Division]", ItemTags.line(CustomItems.get("hpebm_mk4"), false));
		assertEquals("&8[MFLUX: Contractor issue | Forestry detail]", ItemTags.line(CustomItems.get("canopy_boots"), false));
		assertEquals("&8[MFLUX: No matching record]", ItemTags.line(CustomItems.get("sovereign_edge"), false));
	}
}
