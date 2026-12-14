package com.civilcraft.items.compare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompareTest {
	@Test
	void rowsListEveryStatEitherItemHasAndNoOthers() {
		StatMap left = StatMap.of(Stat.DAMAGE, 40, Stat.STRENGTH, 10);
		StatMap right = StatMap.of(Stat.DAMAGE, 55, Stat.CRIT_CHANCE, 5);
		List<StatDiff.Row> rows = StatDiff.rows(left, right);
		assertEquals(List.of(Stat.DAMAGE, Stat.STRENGTH, Stat.CRIT_CHANCE), rows.stream().map(StatDiff.Row::stat).toList());
	}

	@Test
	void betterAndWorseAreJudgedForTheRightItem() {
		List<StatDiff.Row> rows = StatDiff.rows(StatMap.of(Stat.DAMAGE, 40, Stat.STRENGTH, 10, Stat.DEFENSE, 7),
			StatMap.of(Stat.DAMAGE, 55, Stat.STRENGTH, 4, Stat.DEFENSE, 7));
		assertEquals(StatDiff.Side.RIGHT, rows.get(0).better());
		assertEquals(15, rows.get(0).delta());
		assertEquals(Stat.DEFENSE, rows.get(1).stat());
		assertEquals(StatDiff.Side.SAME, rows.get(1).better());
		assertEquals(StatDiff.Side.LEFT, rows.get(2).better());
		assertEquals(-6, rows.get(2).delta());
		assertEquals(1, StatDiff.wins(rows, StatDiff.Side.RIGHT));
		assertEquals(1, StatDiff.wins(rows, StatDiff.Side.LEFT));
	}

	@Test
	void anItemAgainstNothingWinsEveryStatItHas() {
		List<StatDiff.Row> rows = StatDiff.rows(new StatMap(), StatMap.of(Stat.HEALTH, 30));
		assertEquals(1, rows.size());
		assertEquals(StatDiff.Side.RIGHT, rows.get(0).better());
	}

	@Test
	void numbersReadPlainly() {
		assertEquals("12", StatDiff.number(12));
		assertEquals("12.5", StatDiff.number(12.5));
		assertEquals("+15", StatDiff.signed(15));
		assertEquals("-3.5", StatDiff.signed(-3.5));
		assertEquals("0", StatDiff.signed(0));
		assertEquals("45%", StatDiff.value(Stat.CRIT_CHANCE, 45));
	}

	@Test
	void powerCountsPercentStatsMore() {
		assertTrue(StatDiff.power(StatMap.of(Stat.CRIT_CHANCE, 10)) > StatDiff.power(StatMap.of(Stat.DAMAGE, 10)));
		assertTrue(StatDiff.power(StatMap.of(Stat.DAMAGE, 20)) > StatDiff.power(StatMap.of(Stat.HEALTH, 20)));
	}

	@Test
	void ladderOffersTheNextStepsAndSkipsTheBest() {
		List<Ladder.Entry<String>> pool = List.of(new Ladder.Entry<>("wood", 10), new Ladder.Entry<>("stone", 20), new Ladder.Entry<>("stone2", 20.1),
			new Ladder.Entry<>("iron", 40), new Ladder.Entry<>("diamond", 80), new Ladder.Entry<>("netherite", 160));
		List<String> steps = Ladder.above(20, pool, 2).stream().map(Ladder.Entry::value).toList();
		assertEquals(List.of("iron", "diamond"), steps);
		assertEquals(List.of("diamond", "netherite"), Ladder.above(40, pool, 3).stream().map(Ladder.Entry::value).toList());
		assertTrue(Ladder.above(160, pool, 3).isEmpty());
	}

	@Test
	void ladderStartersAreTheWeakestUsefulPieces() {
		List<Ladder.Entry<String>> pool = List.of(new Ladder.Entry<>("blank", 0), new Ladder.Entry<>("wood", 10),
			new Ladder.Entry<>("stone", 20), new Ladder.Entry<>("iron", 40), new Ladder.Entry<>("diamond", 80));
		assertEquals(List.of("wood", "stone", "iron"), Ladder.starters(pool, 3).stream().map(Ladder.Entry::value).toList());
	}

	@Test
	void abilityFactsAreReadFromTheDescription() {
		AbilityNotes.Facts facts = AbilityNotes.facts("Beam", false, 45, 0.75,
			"A beam 20 blocks long hits for 900 base ability damage and 2.5x weapon damage, then chains 5 blocks.");
		assertEquals(2.5, facts.multiplier());
		assertEquals(900, facts.damage());
		assertEquals(20, facts.range());
	}

	@Test
	void abilityProsAndConsComeFromTheNumbers() {
		AbilityNotes.Facts cheapFast = AbilityNotes.facts("Dart", false, 20, 1, "Hits for 1.5x weapon damage 10 blocks away.");
		AbilityNotes.Facts dearSlow = AbilityNotes.facts("Slam", false, 90, 20, "Hits for 3x weapon damage 4 blocks away.");
		AbilityNotes.Verdict dart = AbilityNotes.judge(cheapFast, List.of(dearSlow));
		assertTrue(dart.pros().stream().anyMatch(line -> line.contains("Cheaper")));
		assertTrue(dart.pros().stream().anyMatch(line -> line.contains("sooner")));
		assertTrue(dart.pros().stream().anyMatch(line -> line.contains("Longer reach")));
		assertTrue(dart.cons().stream().anyMatch(line -> line.contains("softer")));
		AbilityNotes.Verdict slam = AbilityNotes.judge(dearSlow, List.of(cheapFast));
		assertTrue(slam.cons().stream().anyMatch(line -> line.contains("Dearer")));
		assertTrue(slam.cons().stream().anyMatch(line -> line.contains("Slower")));
		assertTrue(slam.pros().stream().anyMatch(line -> line.contains("harder")));
	}

	@Test
	void whatTheOtherItemLacksIsNamed() {
		AbilityNotes.Facts passive = AbilityNotes.facts("Glow", true, 0, 0, "+10% damage to burning targets.");
		assertTrue(AbilityNotes.judge(passive, List.of()).pros().stream().anyMatch(line -> line.startsWith("Always on")));
		AbilityNotes.Facts active = AbilityNotes.facts("Blink", false, 40, 6, "Teleport 8 blocks ahead.");
		AbilityNotes.Verdict verdict = AbilityNotes.judge(active, List.of(passive));
		assertTrue(verdict.cons().stream().anyMatch(line -> line.contains("never asks")));
		assertTrue(AbilityNotes.judge(active, List.of()).pros().stream().anyMatch(line -> line.contains("no ability")));
	}

	@Test
	void wrapKeepsWordsWhole() {
		List<String> lines = AbilityNotes.wrap("one two three four five six", 10);
		assertEquals(List.of("one two", "three four", "five six"), lines);
	}
}
