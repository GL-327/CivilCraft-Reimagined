package com.civilcraft.items.gate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.research.ResearchTree;
import com.civilcraft.skills.Skill;
import com.civilcraft.skills.SkillMath;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GateTest {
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

	@Test
	void tierZeroAsksForNothingAndTheCurveRisesEvenly() {
		assertEquals(0, Gate.skillLevelFor(0));
		int previous = 0;
		for (int tier = 1; tier <= Gate.TOP_TIER; tier++) {
			int level = Gate.skillLevelFor(tier);
			assertTrue(level > previous, "tier " + tier);
			previous = level;
		}
		assertEquals(SkillMath.MAX_LEVEL * 6 / 10, Gate.skillLevelFor(Gate.TOP_TIER));
	}

	@Test
	void aTierPastTheTopAsksWhatTheTopDoes() {
		assertEquals(Gate.skillLevelFor(Gate.TOP_TIER), Gate.skillLevelFor(9));
		assertEquals(0, Gate.skillLevelFor(-1));
	}

	@Test
	void everyKindOfGearHasASkillAndThingsThatAreNotGearHaveNone() {
		StatMap none = new StatMap();
		assertEquals(Skill.COMBAT, Gate.skillFor(ItemKind.SWORD, none));
		assertEquals(Skill.COMBAT, Gate.skillFor(ItemKind.BOW, none));
		assertEquals(Skill.MINING, Gate.skillFor(ItemKind.PICKAXE, none));
		assertEquals(Skill.FORAGING, Gate.skillFor(ItemKind.TOOL_AXE, none));
		assertEquals(Skill.FARMING, Gate.skillFor(ItemKind.HOE, none));
		assertEquals(Skill.FISHING, Gate.skillFor(ItemKind.FISHING_ROD, none));
		assertEquals(Skill.ENCHANTING, Gate.skillFor(ItemKind.STAFF, none));
		for (ItemKind kind : ItemKind.values()) {
			assertEquals(Gate.isGear(kind), Gate.skillFor(kind, none) != null, kind.name());
		}
	}

	@Test
	void armourIsForCombatUnlessItOnlyGathers() {
		assertEquals(Skill.COMBAT, Gate.armourSkill(StatMap.of(Stat.HEALTH, 100, Stat.DEFENSE, 50)));
		assertEquals(Skill.COMBAT, Gate.armourSkill(StatMap.of(Stat.MINING_FORTUNE, 40, Stat.STRENGTH, 5)));
		assertEquals(Skill.MINING, Gate.armourSkill(StatMap.of(Stat.HEALTH, 100, Stat.MINING_FORTUNE, 40)));
		assertEquals(Skill.FARMING, Gate.armourSkill(StatMap.of(Stat.DEFENSE, 100, Stat.FARMING_FORTUNE, 40)));
		assertEquals(Skill.FISHING, Gate.armourSkill(StatMap.of(Stat.DEFENSE, 100, Stat.SEA_CREATURE_CHANCE, 4)));
	}

	@Test
	void theWordsNameResearchBeforeSkill() {
		assertEquals("Not cleared: research Ironworks", Gate.verdict("Ironworks", false, Skill.MINING, 1, 12));
		assertEquals("Not cleared: Mining 12", Gate.verdict("Ironworks", true, Skill.MINING, 11, 12));
		assertNull(Gate.verdict("Ironworks", true, Skill.MINING, 12, 12));
		assertNull(Gate.verdict(null, false, null, 0, 0));
	}

	@Test
	void everyItemANodeListsAsksForThatNode() {
		int listed = 0;
		for (CustomItem item : CustomItems.all()) {
			if (ResearchTree.nodeListing(item.id()) != null) {
				listed++;
				assertEquals(ResearchTree.nodeListing(item.id()), Gate.needOf(item).node(), item.id());
			}
		}
		assertTrue(listed > 20, "Only " + listed + " items are listed by a node");
	}

	@Test
	void everyPieceOfGearGetsASkillAndALevelWithinTheCap() {
		for (CustomItem item : CustomItems.all()) {
			Gate.Need need = Gate.needOf(item);
			if (Gate.isGear(item.kind())) {
				assertTrue(need.skill() != null && need.level() <= SkillMath.MAX_LEVEL, item.id());
			} else {
				assertNull(need.skill(), item.id());
			}
		}
	}

	@Test
	void combatAndFishingAskLessForTheLowTiersAndTheSameAtTheTop() {
		assertEquals(2, Gate.skillLevelFor(1, com.civilcraft.skills.Skill.COMBAT));
		assertEquals(5, Gate.skillLevelFor(2, com.civilcraft.skills.Skill.FISHING));
		assertEquals(Gate.skillLevelFor(Gate.TOP_TIER), Gate.skillLevelFor(Gate.TOP_TIER, com.civilcraft.skills.Skill.COMBAT));
		assertEquals(Gate.skillLevelFor(2), Gate.skillLevelFor(2, com.civilcraft.skills.Skill.MINING));
		for (int tier = 0; tier <= Gate.TOP_TIER; tier++) {
			assertTrue(Gate.skillLevelFor(tier, com.civilcraft.skills.Skill.COMBAT) <= Gate.skillLevelFor(tier));
		}
	}
}
