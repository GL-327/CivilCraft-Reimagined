package com.civilcraft.items.pet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.skills.Skill;
import com.civilcraft.stats.Stat;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PetsTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void theFirstTwelvePetsAsItems() {
		assertTrue(PetTable.all().size() >= 12 + 30);
		Map<Rarity, Integer> counts = new EnumMap<>(Rarity.class);
		for (Pet pet : PetTable.all().subList(0, 12)) {
			counts.merge(pet.rarity(), 1, Integer::sum);
			CustomItem item = CustomItems.get(pet.id());
			assertEquals(ItemKind.PET, item.kind());
			assertEquals(3, pet.perks().length);
			assertEquals(1, item.abilities().size());
		}
		assertEquals(Map.of(Rarity.RARE, 5, Rarity.EPIC, 6, Rarity.LEGENDARY, 1), counts);
		assertEquals(0.35f, PetTable.find("pet_cinder_drakeling").scale());
		assertEquals(Items.DRAGON_HEAD, PetTable.find("pet_cinder_drakeling").shown());
		assertEquals(Items.ROOTED_DIRT, PetTable.find("pet_burrow_mole").shown());
		assertNull(PetTable.find("pet_nothing"));
	}

	@Test
	void roleSkillsFollowTheCatalog() {
		assertEquals(Skill.MINING, PetTable.find("pet_burrow_mole").skill());
		assertEquals(Skill.FISHING, PetTable.find("pet_rivertail_otter").skill());
		assertEquals(Skill.FISHING, PetTable.find("pet_ember_newt").skill());
		assertEquals(Skill.ENCHANTING, PetTable.find("pet_lantern_wisp").skill());
		assertEquals(Skill.COMBAT, PetTable.find("pet_ashen_pup").skill());
		assertNull(PetTable.find("pet_caravan_tortoise").skill());
	}

	@Test
	void xpCurveMatchesTheCatalog() {
		assertEquals(10, PetMath.toNext(1));
		assertEquals(1_860, PetMath.xpFor(10));
		assertEquals(22_020, PetMath.xpFor(25));
		assertEquals(137_120, PetMath.xpFor(50));
		assertEquals(396_960, PetMath.xpFor(75));
		assertEquals(842_350, PetMath.xpFor(100));
		assertEquals(1, PetMath.level(0));
		assertEquals(1, PetMath.level(9));
		assertEquals(2, PetMath.level(10));
		assertEquals(9, PetMath.level(1_850));
		assertEquals(10, PetMath.level(1_860));
		assertEquals(25, PetMath.level(22_020));
		assertEquals(24, PetMath.level(22_019));
		assertEquals(100, PetMath.level(842_350));
		assertEquals(100, PetMath.level(10_000_000));
	}

	@Test
	void shareOfSkillXp() {
		assertEquals(300, PetMath.xpFrom(1_000, true), 1e-9);
		assertEquals(50, PetMath.xpFrom(1_000, false), 1e-9);
	}

	@Test
	void statsHitTheTableAtEveryAnchor() {
		Pet mole = PetTable.find("pet_burrow_mole");
		Pet.StatRow fortune = mole.stats()[0];
		assertEquals(Stat.MINING_FORTUNE, fortune.stat());
		assertEquals(1, fortune.at(1));
		assertEquals(10, fortune.at(25));
		assertEquals(20, fortune.at(50));
		assertEquals(40, fortune.at(100));
		assertEquals(15, fortune.at(37));
		Pet otter = PetTable.find("pet_rivertail_otter");
		assertEquals(8, otter.stats()[0].at(25));
		assertEquals(1, otter.stats()[1].at(25));
		assertEquals(3, otter.stats()[1].at(100));
		Pet drake = PetTable.find("pet_cinder_drakeling");
		assertEquals(3, drake.stats().length);
		assertEquals(15, drake.stats()[2].at(50));
		assertTrue(PetTable.find("pet_ember_newt").stats()[0].lavaOnly());
		assertEquals(80, PetTable.find("pet_pebble_golem").stats()[0].at(100));
		assertEquals(1, PetTable.find("pet_ashen_pup").stats()[1].at(1));
		assertEquals(1, PetMath.stat(0, 1, 5, 9, 20));
	}

	@Test
	void everyAnchorIsTheCatalogsOrTheRuleRoundedUp() {
		for (Pet pet : PetTable.all()) {
			for (Pet.StatRow row : pet.stats()) {
				assertEquals(Math.max(1, row.at100()), row.at(100));
				assertEquals(Math.max(1, row.at1()), row.at(1));
				for (int level : new int[] {25, 50}) {
					int anchor = level == 25 ? row.at25() : row.at50();
					assertEquals(anchor, row.at(level), pet.id());
					double rule = Math.max(1, Math.round(row.at100() * level / 100.0));
					assertTrue(Math.abs(rule - anchor) <= 1, pet.id() + " " + level);
				}
			}
		}
	}

	@Test
	void perksUnlockAtTwentyFiveFiftyAndAHundred() {
		assertEquals(0, PetMath.perkTier(24));
		assertEquals(1, PetMath.perkTier(25));
		assertEquals(1, PetMath.perkTier(49));
		assertEquals(2, PetMath.perkTier(50));
		assertEquals(2, PetMath.perkTier(99));
		assertEquals(3, PetMath.perkTier(100));
		assertEquals(25, PetMath.nextPerkLevel(1));
		assertEquals(50, PetMath.nextPerkLevel(25));
		assertEquals(100, PetMath.nextPerkLevel(99));
		assertNull(PetMath.nextPerkLevel(100));
		Pet pup = PetTable.find("pet_ashen_pup");
		assertEquals("Pack Bite", pup.perks()[1].name());
		List<String> low = Pets.describe(pup, 24, 0);
		List<String> high = Pets.describe(pup, 50, 0);
		assertTrue(low.stream().noneMatch(line -> line.startsWith("&aLv")));
		assertEquals(2, high.stream().filter(line -> line.startsWith("&aLv")).count());
	}

	@Test
	void petsKeepTheirXpInTheItem() {
		ItemStack pet = Pets.stack("pet_burrow_mole", 22_020);
		assertNotNull(CustomItems.of(pet));
		assertEquals(22_020, ItemData.of(pet).extra().getLongOr("petxp", 0));
		assertTrue(ItemData.of(Pets.stack("pet_burrow_mole", 0)).extra().isEmpty());
	}

	@Test
	void entriesCacheTheirLevel() {
		Pets.Entry entry = new Pets.Entry("pet_burrow_mole", 22_020);
		assertEquals(25, entry.level());
		entry.xp = 137_120;
		assertEquals(50, entry.level());
	}
}
