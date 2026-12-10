package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Facts.Fact;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BrainRulesTest {
	private static UUID id(int n) {
		return new UUID(0, n);
	}

	@Test
	void queueHoldsTwelveAndOneQuestionPerPlayer() {
		ReplyQueue<String> queue = new ReplyQueue<>();
		for (int i = 0; i < ReplyQueue.MAX_WAITING; i++) {
			assertEquals(ReplyQueue.Offer.ACCEPTED, queue.offer(id(i), "q" + i, 0));
		}
		assertEquals(ReplyQueue.Offer.FULL, queue.offer(id(99), "late", 0));
		assertEquals(ReplyQueue.Offer.BUSY, queue.offer(id(3), "again", 0));
		assertEquals(ReplyQueue.MAX_WAITING, queue.waiting());
	}

	@Test
	void aRunningQuestionStillBlocksTheSamePlayerUntilItFinishes() {
		ReplyQueue<String> queue = new ReplyQueue<>();
		queue.offer(id(1), "a", 0);
		ReplyQueue.Entry<String> running = queue.poll(10, new ArrayList<>());
		assertNotNull(running);
		assertEquals(ReplyQueue.Offer.BUSY, queue.offer(id(1), "b", 20));
		queue.finish(id(1));
		assertEquals(ReplyQueue.Offer.ACCEPTED, queue.offer(id(1), "b", 30));
	}

	@Test
	void aQuestionGivenUpOnWhileItRunsDoesNotBlockTheNextOne() {
		ReplyQueue<String> queue = new ReplyQueue<>();
		queue.offer(id(1), "a", 0);
		queue.poll(10, new ArrayList<>());
		// The deadline passed: the running question is flagged, and the worker has not noticed yet.
		assertNull(queue.drop(id(1)));
		assertEquals(ReplyQueue.Offer.ACCEPTED, queue.offer(id(1), "b", 20));
		assertEquals(ReplyQueue.Offer.BUSY, queue.offer(id(1), "c", 30));
		queue.finish(id(1));
		assertTrue(queue.has(id(1)));
		assertFalse(queue.abandoned(id(1)));
		assertEquals("b", queue.poll(40, new ArrayList<>()).job());
		queue.finish(id(1));
		assertFalse(queue.has(id(1)));
	}

	@Test
	void leavingDropsAWaitingQuestionAndFlagsARunningOne() {
		ReplyQueue<String> queue = new ReplyQueue<>();
		queue.offer(id(1), "a", 0);
		queue.offer(id(2), "b", 0);
		queue.poll(1, new ArrayList<>());
		assertNull(queue.drop(id(1)));
		assertTrue(queue.abandoned(id(1)));
		assertEquals("b", queue.drop(id(2)).job());
		assertFalse(queue.has(id(2)));
		assertEquals(0, queue.waiting());
	}

	@Test
	void questionsGiveUpAfterTwoMinutes() {
		ReplyQueue<String> queue = new ReplyQueue<>();
		queue.offer(id(1), "old", 0);
		queue.offer(id(2), "fresh", 100_000);
		List<ReplyQueue.Entry<String>> expired = new ArrayList<>();
		ReplyQueue.Entry<String> next = queue.poll(ReplyQueue.TIMEOUT_MILLIS, expired);
		assertEquals(1, expired.size());
		assertEquals("old", expired.getFirst().job());
		assertEquals("fresh", next.job());
		assertFalse(queue.has(id(1)));
	}

	@Test
	void resumeStartsWhereThePartFileEnds() {
		assertEquals(0, Downloader.resumeFrom(0, 1_000));
		assertEquals(400, Downloader.resumeFrom(400, 1_000));
		assertEquals(0, Downloader.resumeFrom(2_000, 1_000));
		assertEquals(400, Downloader.resumeFrom(400, -1));
		assertEquals("bytes=400-", Downloader.rangeHeader(400));
		assertEquals(1_000, Downloader.totalFromRange("bytes 400-999/1000"));
		assertEquals(-1, Downloader.totalFromRange("bytes */x"));
		assertEquals(-1, Downloader.totalFromRange(null));
	}

	@Test
	void progressLogsEveryFivePercent() {
		assertEquals(0, Downloader.milestone(49, 1_000, 5));
		assertEquals(5, Downloader.milestone(50, 1_000, 5));
		assertEquals(95, Downloader.milestone(999, 1_000, 5));
		assertEquals(100, Downloader.milestone(2_000, 1_000, 5));
		assertEquals(0, Downloader.milestone(10, 0, 5));
	}

	@Test
	void threadsAreHalfTheCoresWithAFloorOfTwo() {
		assertEquals(4, LocalBrain.threads(0, 8));
		assertEquals(2, LocalBrain.threads(0, 2));
		assertEquals(2, LocalBrain.threads(0, 1));
		assertEquals(7, LocalBrain.threads(7, 32));
	}

	private static final List<Fact> INDEX = List.of(
		new Fact("Slayer Altar", "Pay the fee at a Slayer Altar, kill that mob to charge it, then the boss comes."),
		new Fact("Zombie Slayer", "CRD-001. Tier 1 fee 2000 coins, 25 kills to charge."),
		new Fact("Iron Pike", "A spear made from enchanted iron at the crafting grid."),
		new Fact("Danger rings", "Ring I starts 400 blocks from spawn."),
		new Fact("The Way Out", "At the Capitol. Sign on, go through copies of the Capitol."));

	@Test
	void titlesCountMostWhenPickingFacts() {
		String picked = Facts.pick(INDEX, "how do I start a slayer quest", Facts.BUDGET);
		assertTrue(picked.startsWith("Slayer Altar") || picked.startsWith("Zombie Slayer"), picked);
		assertFalse(picked.contains("Iron Pike"));
		String pike = Facts.pick(INDEX, "what is the iron pike", Facts.BUDGET);
		assertTrue(pike.startsWith("Iron Pike"));
	}

	@Test
	void aWholeTitleInTheQuestionBeatsLooseWords() {
		String picked = Facts.pick(INDEX, "where is the way out", Facts.BUDGET);
		assertTrue(picked.startsWith("The Way Out"), picked);
		assertEquals(Facts.words("slayers"), Facts.words("slayer"));
	}

	@Test
	void nothingMatchingGivesNothing() {
		assertEquals("", Facts.pick(INDEX, "who is the US president", Facts.BUDGET));
		assertEquals("", Facts.pick(INDEX, "the and of", Facts.BUDGET));
	}

	@Test
	void factsStayInsideTheBudget() {
		List<Fact> many = new ArrayList<>();
		for (int i = 0; i < 50; i++) {
			many.add(new Fact("Slayer " + i, "slayer ".repeat(40)));
		}
		String picked = Facts.pick(many, "slayer", Facts.BUDGET);
		assertTrue(picked.length() <= Facts.BUDGET, "length " + picked.length());
		assertFalse(picked.isEmpty());
	}

	@Test
	void everyPlayerGetsTheSameThreeQuirksEveryTime() {
		UUID player = UUID.fromString("11111111-2222-3333-4444-555555555555");
		assertEquals(Traits.of(player), Traits.of(player));
		assertEquals(Traits.COUNT, new HashSet<>(Traits.of(player)).size());
		assertTrue(Traits.ALL.size() >= 24);
		Set<List<String>> seen = new HashSet<>();
		for (int i = 0; i < 40; i++) {
			List<String> traits = Traits.of(new UUID(i * 7919L, i * 104729L));
			assertTrue(Traits.ALL.containsAll(traits));
			seen.add(traits);
		}
		assertTrue(seen.size() > 20, "players should differ");
	}

	@Test
	void theCutOffRemovesTheMarkerAndEndsOnGlyphs() {
		CutOff cuts = new CutOff();
		CutOff.Result result = cuts.apply(id(1), "The door is gone. [CUT]", 1_000, 5);
		assertTrue(result.cut());
		assertFalse(result.text().contains("[CUT]"));
		assertTrue(result.text().startsWith("The door is gone."));
		assertTrue(result.text().matches(".* &k[A-Z]{3}$"), result.text());
	}

	@Test
	void aSecondCutWithinTwentyMinutesEndsTheReplyBeforeTheLeak() {
		CutOff cuts = new CutOff();
		assertTrue(cuts.apply(id(1), "One [CUT]", 0, 1).cut());
		CutOff.Result soon = cuts.apply(id(1), "Two [CUT]", CutOff.GAP_MILLIS - 1, 1);
		assertFalse(soon.cut());
		assertEquals("", soon.text());
		// Without the cut the true thing would simply be said, so it goes and what came before it stays.
		CutOff.Result kept = cuts.apply(id(1), "I want to tell you. The door is gone. [CUT]", CutOff.GAP_MILLIS - 1, 1);
		assertFalse(kept.cut());
		assertEquals("I want to tell you.", kept.text());
		assertTrue(cuts.apply(id(1), "Three [CUT]", CutOff.GAP_MILLIS, 1).cut());
		assertTrue(cuts.apply(id(2), "Other [CUT]", 5, 1).cut());
		assertEquals("No marker.", cuts.apply(id(1), "No marker.", 0, 1).text());
	}

	@Test
	void theCutOffScheduleIsOneSecondThenTwoMore() {
		assertEquals(20, CutOff.NOTICE_TICKS);
		assertEquals(60, CutOff.NOTICE_TICKS + CutOff.RECOVERY_TICKS);
		assertEquals("&8[Charadrius Protocol engaged]", CutOff.NOTICE);
		assertEquals("Sorry. Lost my thread. Where were we?", CutOff.recovery(0));
	}

	@Test
	void scriptedMicaLeaksOnlyOnTheRollAndOnlyOnSincereTopics() {
		String leak = ScriptedBrain.answer(Persona.MICA, "Sam", "how do I leave this place", "", 0.1, 0);
		assertEquals("The door is gone. [CUT]", leak);
		assertTrue(ScriptedBrain.answer(Persona.MICA, "Sam", "how do I leave this place", "", 0.2, 0).startsWith("Leave?"));
		assertEquals("It was closed on purpose. In 2025. [CUT]", ScriptedBrain.answer(Persona.MICA, "Sam", "why can't I remember", "", 0.0, 1));
		assertFalse(ScriptedBrain.answer(Persona.MICA, "Sam", "what happens when I die", "", 0.0, 0).contains("[CUT]"));
		assertFalse(ScriptedBrain.answer(Persona.MICA, "Sam", "where is the bank", "", 0.0, 0).contains("[CUT]"));
	}

	@Test
	void scriptedAnswersFallBackToFactsAndDriusIsFlat() {
		String facts = "Iron Pike: A spear made from enchanted iron. It hits hard.\nRight now: Highsun has 3 days left.";
		assertTrue(ScriptedBrain.answer(Persona.MICA, "Sam", "tell me about the pike", facts, 1, 0).contains("A spear made from enchanted iron"));
		assertEquals("No data.", ScriptedBrain.answer(Persona.DRIUS, "Sam", "xyzzy", "", 1, 0));
		assertTrue(ScriptedBrain.answer(Persona.DRIUS, "Sam", "how do I leave", "", 1, 0).contains("restricted"));
	}

	@Test
	void theSystemPromptNeverVariesAndTheUserTurnCarriesTheAsker() {
		assertEquals(Persona.fill("You are {name}. {name}!", "M.I.C.A"), Persona.fill("You are {name}. {name}!", "M.I.C.A"));
		Brain.Context context = new Brain.Context(id(1), "Sam", "Ring I", 96, 1_500, "zombie tier 2", false);
		Brain.Request request = new Brain.Request(Persona.MICA, context, "hums; teases", List.of(new Brain.Exchange("hi", "Hello Sam.")), "Slayer Altar: pay the fee.", "how do I start");
		String turn = Prompt.userTurn(request);
		assertEquals("YOU: hums; teases\nPLAYER: Sam, Ring I, fidelity 96%, purse 1500, contract zombie tier 2\n"
			+ "FACTS:\nSlayer Altar: pay the fee.\nQUESTION: how do I start", turn);
		List<Prompt.Message> messages = Prompt.messages(request);
		assertEquals(4, messages.size());
		assertEquals("system", messages.get(0).role());
		assertEquals("assistant", messages.get(2).role());
		assertEquals(turn, messages.get(3).content());
		Brain.Request other = new Brain.Request(Persona.MICA, new Brain.Context(id(2), "Kim", "Capitol Lands", 100, 0, "none", true), "sulks", List.of(), "", "hi");
		assertEquals(Prompt.messages(request).getFirst(), Prompt.messages(other).getFirst());
		// Drius listening never reaches a model, so the turn does not speak of him.
		assertTrue(Prompt.userTurn(other).contains("no active contract\n"));
		assertFalse(Prompt.userTurn(other).contains("Drius"));
		assertTrue(Prompt.userTurn(other).contains("FACTS:\n(none)"));
	}

	@Test
	void theTwoPersonasLoadFromTheJarWithTheNameFilledIn() {
		String mica = Persona.MICA.system();
		assertFalse(mica.contains("{name}"));
		assertTrue(mica.startsWith("You are M.I.C.A."));
		assertTrue(Persona.DRIUS.system().startsWith("You are Drius"));
		assertEquals("&9Drius &8» &f", Persona.DRIUS.prefix());
	}

	@Test
	void historyKeepsFortyAndPromptsTheLastTwelvePerPersona() {
		AssistantData data = new AssistantData();
		for (int i = 0; i < 50; i++) {
			data.remember("assistant", "q" + i, "a" + i);
		}
		data.remember("drius", "x", "y");
		assertEquals(AssistantData.STORED, data.history.get("assistant").size());
		assertEquals("q10", data.history.get("assistant").getFirst().user);
		assertEquals(AssistantData.KEEP, data.exchanges("assistant").size());
		assertEquals("q38", data.exchanges("assistant").getFirst().user());
		assertEquals(1, data.exchanges("drius").size());
	}

	@Test
	void endpointBodyAndReplyParse() {
		assertEquals("http://localhost:11434/v1/chat/completions", EndpointBrain.url("http://localhost:11434/v1/"));
		assertEquals("Hi there.", EndpointBrain.parse("{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\" Hi there. \"}}]}"));
		Brain.Request request = new Brain.Request(Persona.DRIUS, new Brain.Context(id(1), "Sam", "Ring I", 96, 0, "none", false), "", List.of(), "", "status");
		String body = EndpointBrain.body(request, "m");
		assertTrue(body.contains("\"max_tokens\":160") && body.contains("\"model\":\"m\"") && body.contains("QUESTION: status"));
	}

	@Test
	void whatHerNameStandsForIsLeftOutWhenItStandsForNothing() {
		String template = "You are {name}.\nShort for {title}.\nBye.";
		assertEquals("You are M.I.C.A.\nShort for MFLUX Intelligence & Coordination Assistant.\nBye.",
			Persona.fill(template, "M.I.C.A", "MFLUX Intelligence & Coordination Assistant"));
		assertEquals("You are Vera.\nBye.", Persona.fill(template, "Vera", ""));
		assertTrue(Persona.MICA.system().contains("short for MFLUX Intelligence & Coordination Assistant"));
		assertFalse(Persona.MICA.system().contains("{title}"));
	}

	@Test
	void whatIsAroundThemGoesWithTheQuestion() {
		Brain.Context context = new Brain.Context(id(1), "Sam", "Ring I", 96, 0, "none", false, "", "plains, day");
		String turn = Prompt.userTurn(new Brain.Request(Persona.MICA, context, "", List.of(), "", "where am i"));
		assertTrue(turn.contains("\nAROUND: plains, day\nFACTS:"));
		assertFalse(Prompt.userTurn(new Brain.Request(Persona.MICA, new Brain.Context(id(1), "Sam", "Ring I", 96, 0, "none", false), "", List.of(), "", "hi")).contains("AROUND"));
		// Without a model she still says what she can see when she is asked, and only then.
		assertEquals("We're in the plains, by day. Nothing hostile close, and I'm watching.", ScriptedBrain.answer(Persona.MICA, "Sam", "Is it safe here?", "", 1, 0, "plains, day"));
		assertFalse(ScriptedBrain.answer(Persona.MICA, "Sam", "how does the bank work", "", 1, 0, "plains, day").startsWith("We're"));
		assertFalse(ScriptedBrain.answer(Persona.MICA, "Sam", "is it safe here", "", 1, 0).startsWith("We're"));
		assertEquals("No data.", ScriptedBrain.answer(Persona.DRIUS, "Sam", "is it safe here", "", 1, 0, "plains, day"));
	}
}
