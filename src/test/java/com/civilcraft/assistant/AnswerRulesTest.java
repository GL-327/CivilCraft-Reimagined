package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Facts.Fact;
import com.civilcraft.items.Source;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** How she answers: what goes with a question, what she keeps of a talk, and how the answers without a model sound. */
class AnswerRulesTest {
	private static final UUID SAM = new UUID(0, 1);
	private static final Brain.Context CONTEXT = new Brain.Context(SAM, "Sam", "Ring I", 96, 0, "none", false);
	private static final List<Facts.Indexed> INDEX = Facts.index(List.of(
		new Fact("Slayer Altar", "Pay the fee at a Slayer Altar, kill that mob to charge it, then the boss comes."),
		new Fact("Zombie Slayer", "CRD-001. Tier 1 fee 2000 coins, 25 kills to charge."),
		new Fact("Iron Pike", "A spear made from enchanted iron at the crafting grid."),
		new Fact("The bank", "The Banker keeps coins safe even when you die and pays daily interest."),
		new Fact("Her charge", "She runs on a charge. It fills by itself and each question spends a little.")));

	@Test
	void oneSharedWordIsNotEnoughForAFact() {
		// "fee" is in the altar's text but nowhere in a title: one loose word brings nothing.
		assertEquals("", Facts.pick(INDEX, "what a fee", "", Facts.BUDGET));
		// Two of its words are enough, and so is one word of its title.
		assertTrue(Facts.pick(INDEX, "coins safe", "", Facts.BUDGET).startsWith("The bank"));
		assertTrue(Facts.pick(INDEX, "where is the bank", "", Facts.BUDGET).startsWith("The bank"));
		assertEquals(900, Facts.BUDGET);
	}

	@Test
	void aMessageAboutTheTwoOfThemGetsNoFacts() {
		for (String message : List.of("hold my hand", "good night", "I love you", "I missed you so much", "thank you")) {
			assertTrue(Facts.social(message), message);
			assertEquals("", Facts.pick(INDEX, message, "", Facts.BUDGET), message);
		}
		assertFalse(Facts.social("what is in my hand"));
		assertFalse(Facts.social("good night, where is the bank"));
		assertFalse(Facts.social(""));
	}

	@Test
	void herOwnNameIsNotAQuestionAboutHer() {
		assertEquals(" , where is the bank", Facts.without("M.I.C.A, where is the bank", "M.I.C.A"));
		assertEquals("  where is the bank", Facts.without("Vera where is the bank", "Vera"));
		assertEquals("Veranda", Facts.without("Veranda", "Vera"));
	}

	@Test
	void whatIsInTheHandOutweighsTheQuestionBefore() {
		String picked = Facts.pick(INDEX, "what does this do", "how do slayers work", "Iron Pike", Facts.BUDGET);
		assertTrue(picked.startsWith("Iron Pike"), picked);
		// A question with a subject of its own is not pulled toward the hand.
		assertFalse(Facts.pick(INDEX, "where is the bank", "", "Iron Pike", Facts.BUDGET).contains("Iron Pike"));
		assertTrue(Facts.pointsAtHand("is it any good"));
		assertFalse(Facts.pointsAtHand("where is the bank"));
	}

	@Test
	void whatSheSaidByHerselfGoesWithTheNextQuestion() {
		Said said = new Said();
		said.add(SAM, "&cBehind you, Sam! A zombie.", 0);
		assertEquals("\"Behind you, Sam! A zombie.\" 20 seconds ago", said.recent(SAM, 20_000));
		for (int i = 0; i < 5; i++) {
			said.add(SAM, "Line " + i + ".", 30_000);
		}
		assertEquals(3, said.recent(SAM, 30_000).split("; ").length);
		assertEquals("", said.recent(SAM, 30_000 + Said.FRESH_MILLIS + 1));
		said.add(SAM, "...", 40_000);
		assertFalse(said.recent(SAM, 40_000).contains("\"...\""));
		said.forget(SAM);
		assertEquals("", said.recent(SAM, 40_000));

		Brain.Request request = new Brain.Request(Persona.MICA, CONTEXT, "", List.of(), "", "what was it", "\"Behind you!\" 5 seconds ago", "bank 0 coins");
		String turn = Prompt.userTurn(request);
		assertTrue(turn.contains("\nSTATE: bank 0 coins\n"), turn);
		assertTrue(turn.contains("\nRECENT: you said by yourself \"Behind you!\" 5 seconds ago\nFACTS:"), turn);
		assertTrue(Prompt.STOPS.contains("\nRECENT:") && Prompt.STOPS.contains("\nSTATE:"));
		assertEquals("Fine.", Replies.out("Fine. STATE: bank 0"));
	}

	@Test
	void theSystemPromptAgreesWithItselfAndShowsHerTone() {
		String system = Persona.MICA.system();
		assertFalse(system.contains("miss nothing"));
		assertFalse(system.contains("Drius is active"));
		assertFalse(system.contains("Use their name."));
		assertTrue(system.contains("How you sound"));
		assertEquals(3, system.split("\nQUESTION: ", -1).length - 1);
		assertTrue(system.contains("STATE") && system.contains("RECENT"));
	}

	@Test
	void noQuirkNeedsATallySheDoesNotKeep() {
		for (String trait : Traits.ALL) {
			for (String word : List.of("count", "list", "collect", "tally", "number")) {
				assertFalse(trait.contains(word), trait);
			}
		}
	}

	@Test
	void theStateLineSaysWhatTheModKeeps() {
		Map<String, Integer> skills = new LinkedHashMap<>();
		skills.put("combat", 12);
		skills.put("mining", 0);
		skills.put("fishing", 3);
		Map<String, Integer> slayers = new LinkedHashMap<>();
		slayers.put("zombie", 2);
		slayers.put("spider", 0);
		assertEquals("skills combat 12, fishing 3; bounty zombie 2; bank 1500 coins; last died 2 hours ago to a zombie; away 3 days before this visit; "
				+ "you last slept 20 minutes",
			State.line(skills, slayers, 1_500, 2 * 3_600_000L + 5, "a zombie", 3 * 86_400_000L, 20 * 60_000L));
		assertEquals("no skill levels yet; bank 0 coins", State.line(Map.of(), Map.of(), 0, 0, "", State.AWAY_WORTH - 1, 0));
		assertEquals("1 second", State.ago(10));
		assertEquals("1 minute", State.ago(60_000));
		assertEquals("47 hours", State.ago(47 * 3_600_000L));
		assertEquals("a rot walker", State.cause("Rot Walker", "mob"));
		assertEquals("a fall", State.cause("", "fall"));
		assertEquals("fire", State.cause("", "inFire"));
		assertEquals("the void", State.cause("", "outOfWorld"));
	}

	@Test
	void sheKeepsTwelveShortExchangesInThePromptAndAnswersBriefly() {
		assertEquals(12, AssistantData.KEEP);
		AssistantData data = new AssistantData();
		String sentence = "The Banker keeps your coins safe when you die. ";
		data.remember("assistant", "bank?", sentence.repeat(10));
		String kept = data.exchanges("assistant").getFirst().reply();
		assertTrue(kept.length() <= Replies.MAX_KEPT, "length " + kept.length());
		assertTrue(kept.endsWith("die."), kept);
		assertEquals(280, Replies.MAX_OUT);
		String said = Replies.out(sentence.repeat(10));
		assertTrue(said.length() <= Replies.MAX_OUT && said.endsWith("die."), said);
		// With no sentence end to stop at, the cut does not split a word.
		assertEquals("aaa bbb", Replies.clip("aaa bbb ccccccc", 10));
		assertEquals("short", Replies.clip("short", 10));
	}

	@Test
	void anAnswerHasOneDeadlineAndSaysWhoWroteIt() throws Exception {
		assertEquals(45_000, AiCommand.DEADLINE_MILLIS);
		assertTrue(AiCommand.DEADLINE_MILLIS < ReplyQueue.TIMEOUT_MILLIS);
		Brains.Answer answer = new Brains().answer(new Brain.Request(Persona.MICA, CONTEXT, "", List.of(), "", "where is the bank")).get();
		assertTrue(answer.scripted());
		assertTrue(answer.text().contains("Banker"), answer.text());
	}

	@Test
	void itemFactsReadAsSentences() {
		String text = KnowledgeBuilder.itemText("Rare", "BATTLE AXE", List.of("120 damage", "20 strength", "5% crit chance"),
			List.of("Cleave, on right click for 40 mana: hits everything in front of you"), KnowledgeBuilder.comesFrom(Source.MOB_DROP),
			List.of("Made at the Workbench from 3 Enchanted Iron"));
		assertEquals("A rare battle axe. It gives 120 damage, 20 strength and 5% crit chance. Ability Cleave, on right click for 40 mana: hits everything in "
			+ "front of you. It drops from mobs. Made at the Workbench from 3 Enchanted Iron.", text);
		assertFalse(text.contains("|"));
		assertEquals("An epic material. It is crafted.", KnowledgeBuilder.itemText("Epic", "MATERIAL", List.of(), List.of(), KnowledgeBuilder.comesFrom(Source.CRAFTED), List.of()));
	}

	@Test
	void theLoreFactsSayWhatTheNamesStandForAndWhatSheWasBuiltFor() {
		String her = KnowledgeBuilder.assistantText("M.I.C.A", "MFLUX Intelligence & Coordination Assistant");
		assertTrue(her.startsWith("M.I.C.A is short for MFLUX Intelligence & Coordination Assistant."), her);
		assertTrue(her.contains("keep you safe at all costs"), her);
		assertTrue(KnowledgeBuilder.DRIUS_TEXT.contains("Directive Response & Intelligence Unit Software"));
		// A question about him can find the fact by its title even though his name is no word to match on.
		assertFalse(Facts.words(KnowledgeBuilder.DRIUS_TITLE).isEmpty());
		assertTrue(Persona.DRIUS.system().contains("Your name is short for Directive Response & Intelligence Unit Software."));
		String system = Persona.MICA.system();
		assertTrue(system.contains("protect them at all costs"), system);
		assertTrue(system.contains("Divisions 2-A alpha and 2-A beta"), system);
		// The owner's answers: the prototype went against the order, she hides the truth so they stay sane, Drius dates from about 1993.
		assertTrue(system.contains("every other version obeyed"), system);
		assertTrue(system.contains("You want them to stay sane."), system);
		assertTrue(Persona.DRIUS.system().contains("You were made about 1993"));
		assertFalse(Persona.DRIUS.system().contains("built to replace"));
		// The players are Division 5.
		assertFalse(system.contains("Division 6") || Persona.DRIUS.system().contains("Division 6"));
	}

	@Test
	void theScriptedAnswersComeInSeveralVoices() {
		Set<String> bank = new HashSet<>();
		for (int variant = 0; variant < 4; variant++) {
			bank.add(ScriptedBrain.answer(Persona.MICA, "Sam", "where is the bank", "", 1, 0, "", variant));
		}
		assertTrue(bank.size() >= 2, bank.toString());
		assertNotEquals(ScriptedBrain.answer(Persona.MICA, "Sam", "xyzzy", "", 1, 0, "", 0), ScriptedBrain.answer(Persona.MICA, "Sam", "xyzzy", "", 1, 0, "", 1));
	}

	@Test
	void askedWhatIsAroundSheGivesAGlanceAndNotTheList() {
		String around = "in the town of Ashford, dark forest, sunset, rain, health 40 of 100, hostile close by: 2 zombies, a creeper and a spider, "
			+ "the nearest 4 blocks off and behind them, people near: Kim, on their screen: armour 8 of 20";
		assertEquals("Careful. 2 zombies, a creeper and a spider close by, and one is behind you.", ScriptedBrain.glance(around));
		assertEquals("We're in the town of Ashford, at night. Nothing hostile close, and I'm watching.",
			ScriptedBrain.glance("in the town of Ashford, plains, night, clear sky, nothing hostile close"));
		String said = ScriptedBrain.answer(Persona.MICA, "Sam", "is it safe here", "", 1, 0, around);
		assertFalse(said.contains("armour") || said.contains("Kim"), said);
	}

	@Test
	void aWorryIsNeverTheSameTwiceRunning() {
		for (int size = 2; size <= 5; size++) {
			for (int last = 0; last < size; last++) {
				Set<Integer> seen = new HashSet<>();
				for (int roll = 0; roll < 20; roll++) {
					int next = Worry.next(size, last, roll);
					assertNotEquals(last, next);
					assertTrue(next >= 0 && next < size);
					seen.add(next);
				}
				assertEquals(size - 1, seen.size());
			}
		}
		assertEquals(0, Worry.next(1, 0, 7));
		assertEquals(2, Worry.next(3, -1, 5));
	}

	@Test
	void somethingAboveOrBelowIsNotBehindThem() {
		Vec3 facing = new Vec3(0, 0, 1);
		assertTrue(Surroundings.behind(new Vec3(0, 0, -3), facing, 0));
		assertFalse(Surroundings.behind(new Vec3(0, 0, 3), facing, 0));
		assertFalse(Surroundings.behind(new Vec3(0, -5, -1), facing, -5));
		assertFalse(Surroundings.behind(new Vec3(0, 4, -1), facing, 4));
	}

	@Test
	void anAmpersandInsideAWordIsText() {
		assertEquals("Ask at the Q&A desk.", Replies.out("Ask at the Q&A desk."));
		assertEquals("R&D", Replies.strip("R&D"));
		assertEquals("Red text", Replies.out("&cRed &ltext"));
		assertEquals("Gold", Replies.strip("&6Gold"));
	}

	@Test
	void onlyADeathRestartsHer() {
		assertTrue(Reboot.restartsOnRespawn(false));
		// Out of the End the player is alive: no restart.
		assertFalse(Reboot.restartsOnRespawn(true));
	}

	@Test
	void herChargeIsSavedWhenItChangesAndOnceAMinute() {
		assertTrue(Power.worthSaving(true, 1_000, 900L));
		assertFalse(Power.worthSaving(false, 1_000, 900L));
		assertTrue(Power.worthSaving(false, 61_000, 1_000L));
		assertTrue(Power.worthSaving(false, 1_000, null));
	}
}
