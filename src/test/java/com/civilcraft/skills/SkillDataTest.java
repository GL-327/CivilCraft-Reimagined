package com.civilcraft.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.Json;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SkillDataTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void aGainThatCrossesSeveralLevelsReportsTheLevelItStartedAt() {
		SkillData data = new SkillData();
		assertEquals(1, data.level(Skill.MINING));
		int before = data.addXp(Skill.MINING, 7_450);
		assertEquals(1, before);
		assertEquals(5, data.level(Skill.MINING));
		assertEquals(5, data.addXp(Skill.MINING, 1));
		assertEquals(1, data.level(Skill.COMBAT));
	}

	@Test
	void setLevelPutsTheSkillAtTheStartOfTheLevel() {
		SkillData data = new SkillData();
		data.setLevel(Skill.FARMING, 30);
		assertEquals(30, data.level(Skill.FARMING));
		assertEquals(SkillMath.total(30), data.xp(Skill.FARMING));
	}

	@Test
	void levelStatsMatchTheCatalogAtLevelFifty() {
		SkillData data = new SkillData();
		for (Skill skill : Skill.values()) {
			data.setLevel(skill, 50);
		}
		StatMap stats = data.levelStats();
		assertEquals(15 + 10, stats.get(Stat.STRENGTH), 1e-9);
		assertEquals(5, stats.get(Stat.CRIT_CHANCE), 1e-9);
		assertEquals(20, stats.get(Stat.CRIT_DAMAGE), 1e-9);
		assertEquals(30, stats.get(Stat.DEFENSE), 1e-9);
		assertEquals(50, stats.get(Stat.MINING_FORTUNE), 1e-9);
		assertEquals(50 + 40, stats.get(Stat.HEALTH), 1e-9);
		assertEquals(50, stats.get(Stat.FARMING_FORTUNE), 1e-9);
		assertEquals(50, stats.get(Stat.FORAGING_FORTUNE), 1e-9);
		assertEquals(5, stats.get(Stat.SEA_CREATURE_CHANCE), 1e-9);
		assertEquals(25, stats.get(Stat.FISHING_SPEED), 1e-9);
		assertEquals(25 + 25, stats.get(Stat.INTELLIGENCE), 1e-9);
		assertEquals(5, stats.get(Stat.ABILITY_DAMAGE), 1e-9);
	}

	@Test
	void levelStatsAtOtherLevelsAddUpPerSkill() {
		SkillData data = new SkillData();
		data.setLevel(Skill.MINING, 10);
		data.setLevel(Skill.COMBAT, 20);
		StatMap stats = data.levelStats();
		assertEquals(6, stats.get(Stat.DEFENSE), 1e-9);
		assertEquals(10, stats.get(Stat.MINING_FORTUNE), 1e-9);
		assertEquals(6.2, stats.get(Stat.STRENGTH), 1e-9, "combat 20 plus the first foraging level");
		assertEquals(8, stats.get(Stat.CRIT_DAMAGE), 1e-9);
		// Level 1 skills still count their first level; the cache follows XP gains.
		data.addXp(Skill.MINING, 10_000_000);
		assertEquals(30, data.levelStats().get(Stat.DEFENSE), 1e-9);
	}

	@Test
	void everyMilestoneOfEverySkillHasExactlyTwoPerksAndIdsAreUnique() {
		Set<String> ids = new HashSet<>();
		for (Skill skill : Skill.values()) {
			for (int milestone : Perk.MILESTONES) {
				var options = Perk.at(skill, milestone);
				assertEquals(2, options.size(), skill + " " + milestone);
				assertEquals(0, options.get(0).option);
				assertEquals(1, options.get(1).option);
			}
		}
		for (Perk perk : Perk.all()) {
			assertTrue(ids.add(perk.id), "duplicate perk id " + perk.id);
			assertEquals(perk, Perk.byId(perk.id));
		}
		assertEquals(140, Perk.all().size());
		// What reads only the levels, such as her cheer, reads the very same ones.
		assertSame(SkillMath.PERK_LEVELS, Perk.MILESTONES);
	}

	@Test
	void aPerkNeedsItsLevelAndOnlyOnePerMilestone() {
		SkillData data = new SkillData();
		assertFalse(data.choose(Perk.GEM_SENSE));
		data.setLevel(Skill.MINING, 20);
		assertTrue(data.canChoose(Perk.GEM_SENSE));
		assertTrue(data.choose(Perk.GEM_SENSE));
		assertTrue(data.has(Perk.GEM_SENSE));
		assertFalse(data.choose(Perk.OBSIDIAN_HANDS));
		assertFalse(data.has(Perk.OBSIDIAN_HANDS));
		assertEquals(Perk.GEM_SENSE, data.chosenAt(Skill.MINING, 20));
		assertNull(data.chosenAt(Skill.MINING, 25));
	}

	@Test
	void respecClearsOneSkillAndTheFreeOneWaitsForItsInterval() {
		SkillData data = new SkillData();
		data.setLevel(Skill.MINING, 25);
		data.setLevel(Skill.COMBAT, 5);
		data.choose(Perk.SEAMFINDER);
		data.choose(Perk.SECOND_BREATH);
		assertTrue(data.freeRespecAvailable(100, 30));

		data.respec(Skill.MINING, true, 100);

		assertFalse(data.has(Perk.SEAMFINDER));
		assertTrue(data.has(Perk.SECOND_BREATH));
		assertFalse(data.freeRespecAvailable(120, 30));
		assertTrue(data.freeRespecAvailable(130, 30));
		assertTrue(data.choose(Perk.CAVE_LEGS));

		data.respec(Skill.MINING, false, 125);
		assertFalse(data.freeRespecAvailable(126, 30), "a paid respec must not reset the free timer");
	}

	@Test
	void choicesAndCountersSurviveSaving() {
		SkillData data = new SkillData();
		data.setLevel(Skill.FORAGING, 30);
		data.addXp(Skill.COMBAT, 1_234.5);
		data.choose(Perk.SWING_STRENGTH);
		data.pockets.put("enchanted_oak", 42);
		data.brewedOn.put("swiftness", 20_000L);
		data.freeRespecDay = 19_999;

		SkillData loaded = Json.GSON.fromJson(Json.GSON.toJson(data), SkillData.class);

		assertEquals(30, loaded.level(Skill.FORAGING));
		assertEquals(1_234.5, loaded.xp(Skill.COMBAT), 1e-9);
		assertTrue(loaded.has(Perk.SWING_STRENGTH));
		assertEquals(42, loaded.pockets.get("enchanted_oak"));
		assertEquals(20_000L, loaded.brewedOn.get("swiftness"));
		assertEquals(19_999, loaded.freeRespecDay);
		assertEquals(data.levelStats().get(Stat.STRENGTH), loaded.levelStats().get(Stat.STRENGTH), 1e-9);
	}

	@Test
	void aSavedChoiceIsIgnoredIfTheLevelIsNoLongerReached() {
		SkillData data = new SkillData();
		data.perks.put("mining:50", Perk.MASTER_MINER.id);
		assertFalse(data.has(Perk.MASTER_MINER));
		data.setLevel(Skill.MINING, 50);
		data.invalidate();
		assertTrue(data.has(Perk.MASTER_MINER));
	}
}
