package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.skills.SkillMath;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CheerTest {
	@Test
	void aBiggerThingGetsABiggerCheer() {
		assertEquals(Cheer.Size.SMALL, Cheer.skillSize(2, 3));
		// A level that brings a perk choice, even one skipped over on the way.
		assertEquals(Cheer.Size.MEDIUM, Cheer.skillSize(4, 5));
		assertEquals(Cheer.Size.MEDIUM, Cheer.skillSize(8, 11));
		assertEquals(Cheer.Size.BIG, Cheer.skillSize(SkillMath.MAX_LEVEL - 1, SkillMath.MAX_LEVEL));
		assertEquals(Cheer.Size.MEDIUM, Cheer.slayerSize(1));
		assertEquals(Cheer.Size.BIG, Cheer.slayerSize(4));
	}

	@Test
	void aPerkLevelIsWhereverTheSkillsSayItIs() {
		// Every level that brings a perk choice is a bigger cheer, and every level that does not is a small one.
		for (int level = 2; level < SkillMath.MAX_LEVEL; level++) {
			int to = level;
			boolean perk = java.util.Arrays.stream(SkillMath.PERK_LEVELS).anyMatch(each -> each == to);
			assertEquals(perk ? Cheer.Size.MEDIUM : Cheer.Size.SMALL, Cheer.skillSize(level - 1, level), "level " + level);
		}
		assertTrue(SkillMath.perkBetween(3, 7));
		assertFalse(SkillMath.perkBetween(5, 9));
	}

	@Test
	void smallThingsWaitTheirTurnAndBigOnesNever() {
		Map<Cheer.Size, Long> last = new EnumMap<>(Cheer.Size.class);
		assertTrue(Cheer.due(Cheer.Size.SMALL, 100, last));
		last.put(Cheer.Size.SMALL, 100L);
		assertFalse(Cheer.due(Cheer.Size.SMALL, 100 + Cheer.SMALL_GAP_TICKS - 1, last));
		assertTrue(Cheer.due(Cheer.Size.SMALL, 100 + Cheer.SMALL_GAP_TICKS, last));
		last.put(Cheer.Size.MEDIUM, 200L);
		assertFalse(Cheer.due(Cheer.Size.MEDIUM, 200 + Cheer.MEDIUM_GAP_TICKS - 1, last));
		// Just after a bigger cheer a small one would only be noise.
		assertFalse(Cheer.due(Cheer.Size.SMALL, 200 + Cheer.MEDIUM_GAP_TICKS, last));
		last.put(Cheer.Size.BIG, 300L);
		assertTrue(Cheer.due(Cheer.Size.BIG, 301, last));
	}

	@Test
	void sheStepsOutForAnythingButTheSmallest() {
		assertNull(Cheer.direction(Cheer.Size.SMALL).place());
		assertEquals(Direction.Place.OUT, Cheer.direction(Cheer.Size.MEDIUM).place());
		assertEquals("hop", Cheer.direction(Cheer.Size.MEDIUM).move());
		assertEquals("twirl", Cheer.direction(Cheer.Size.BIG).move());
		for (Cheer.Size size : Cheer.Size.values()) {
			assertEquals("cheer", Cheer.direction(size).arms());
		}
	}

	@Test
	void everyLineIsFilledIn() {
		for (List<String> lines : List.of(Cheer.SKILL_SMALL, Cheer.SKILL_MEDIUM, Cheer.SKILL_BIG, Cheer.SLAYER, Cheer.SLAYER_BIG, Cheer.WORLD)) {
			assertTrue(lines.size() >= 2);
			for (String line : lines) {
				String said = Lines.fill(line, "name", "Sam", "skill", "mining", "level", "12", "boss", "The Stone Colossus");
				assertFalse(said.contains("{"), said);
			}
		}
		assertEquals("Mining 12. Look at you, Sam.", Lines.fill(Cheer.SKILL_SMALL.getFirst(), "name", "Sam", "skill", "mining", "level", "12"));
	}

	@Test
	void aSlayerBossIsNeverLostBehindTheLevelItBrought() {
		Cheer.Pending skill = new Cheer.Pending(Cheer.Size.MEDIUM, "Combat 15!", null);
		Cheer.Pending slayer = new Cheer.Pending(Cheer.Size.MEDIUM, "Boss boxed!", Cheer.LOGGED);
		// The same size either way round: the slayer's own line wins.
		assertEquals("Boss boxed!", skill.with(slayer).cheer());
		assertEquals("Boss boxed!", slayer.with(skill).cheer());
		// A bigger skill level wins, and the slayer's line that must be said comes after it.
		Cheer.Pending top = new Cheer.Pending(Cheer.Size.BIG, "Combat 60!", null);
		assertEquals("Combat 60! " + Cheer.LOGGED, slayer.with(top).cheer());
		assertEquals("Combat 60! " + Cheer.LOGGED, top.with(slayer).cheer());
		assertEquals(Cheer.LOGGED, top.with(slayer).fallback());
		// Two skill levels: the bigger, and nothing more.
		assertEquals("Combat 60!", skill.with(top).cheer());
		assertEquals("Combat 15!", skill.with(new Cheer.Pending(Cheer.Size.SMALL, "Mining 3.", null)).cheer());
	}
}
