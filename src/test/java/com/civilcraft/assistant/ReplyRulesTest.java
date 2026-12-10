package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Facts.Fact;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/** What the model writes is not what the player reads: these are the rules in between, and the ones that keep a broken brain from showing. */
class ReplyRulesTest {
	private static final Brain.Request REQUEST = new Brain.Request(Persona.MICA, new Brain.Context(new UUID(0, 1), "Sam", "Ring I", 96, 0, "none", false), "", List.of(), "",
		"hello");

	@Test
	void thinkingIsNeverShown() {
		assertEquals("The bank is at the Capitol.", Replies.out("<think>They want the bank.\nKeep it short.</think>\nThe bank is at the Capitol."));
		assertEquals("", Replies.out("<think>I ran out of tokens before I could ans"));
		assertEquals("Hi.", Replies.out("<THINKING>hm</THINKING> Hi."));
	}

	@Test
	void aModelThatStartsTheNextTurnIsStoppedThere() {
		assertEquals("Try the Banker.", Replies.out("Try the Banker.\nQUESTION: and where is he\nHe is at the Capitol."));
		assertEquals("Try the Banker.", Replies.out("Try the Banker. PLAYER: Sam, Ring I"));
		assertEquals("I have a question: where are you?", Replies.out("I have a question: where are you?"));
	}

	@Test
	void labelsQuotesAndHexColoursComeOff() {
		assertEquals("Hello Sam.", Replies.out("M.I.C.A: Hello Sam.", "M.I.C.A"));
		assertEquals("Hello Sam.", Replies.out("mica: Hello Sam.", "M.I.C.A"));
		assertEquals("Hello Sam.", Replies.out("Answer: Hello Sam."));
		assertEquals("Caravans leave from the Factor.", Replies.out("Caravans leave from the Factor.", "M.I.C.A"));
		assertEquals("Hello Sam.", Replies.out("\"Hello Sam.\""));
		assertEquals("\"Stay\" is all he said.", Replies.out("\"Stay\" is all he said."));
		assertEquals("Red text", Replies.out("&#ff0000Red &ltext"));
		// Non-BMP emojis and dingbat symbols render as mojibake in Minecraft's chat font and must be stripped.
		assertEquals("Just you and me, Sam.", Replies.out("Just you and me, Sam. \uD83D\uDE09\u2764\uFE0F"));
	}

	@Test
	void aReplyThatIsTooLongEndsOnAWholeSentence() {
		String sentence = "The Banker keeps your coins safe when you die. ";
		String out = Replies.out(sentence.repeat(12));
		assertTrue(out.length() <= Replies.MAX_OUT, "length " + out.length());
		assertTrue(out.endsWith("die."), out);
		assertEquals("One whole sentence is here for you. And a second one!", Replies.wholeSentences("One whole sentence is here for you. And a second one! Then it tra"));
		assertEquals("Version 2.5 is the newest one you can get here.", Replies.wholeSentences("Version 2.5 is the newest one you can get here. It costs 1.5"));
		// Nothing to fall back to, or nothing cut: leave it.
		assertEquals("Short. Then it tra", Replies.wholeSentences("Short. Then it tra"));
		assertEquals("Try /bal", Replies.wholeSentences("Try /bal"));
		assertEquals("All of this is one finished sentence, nothing follows.", Replies.wholeSentences("All of this is one finished sentence, nothing follows."));
	}

	@Test
	void whatComesAfterTheCutMarkerIsNeverSaid() {
		Replies.Parsed parsed = Replies.parse("The door is gone. [CUT] It was closed on purpose and here is everything else.", "M.I.C.A");
		assertTrue(parsed.marked());
		assertEquals("The door is gone.", parsed.text());
		assertTrue(Replies.parse("The door is gone. [cut]", "M.I.C.A").marked());
		assertTrue(Replies.parse("The door is gone. [ Cut ]", "M.I.C.A").marked());
		assertFalse(Replies.parse("I cut the rope.", "M.I.C.A").marked());
		Replies.Parsed only = Replies.parse("[CUT]", "M.I.C.A");
		assertTrue(only.marked());
		assertEquals("", only.text());
		assertEquals(4, CutOff.markerAt("One [CUT]"));
		assertEquals(-1, CutOff.markerAt("One"));
	}

	private static final List<Facts.Indexed> INDEX = Facts.index(List.of(
		new Fact("Slayer Altar", "Pay the fee at a Slayer Altar, kill that mob to charge it, then the boss comes."),
		new Fact("Zombie Slayer", "CRD-001. Tier 1 fee 2000 coins, 25 kills to charge."),
		new Fact("Iron Pike", "A spear made from enchanted iron at the crafting grid.")));

	@Test
	void aFollowUpQuestionKeepsItsSubject() {
		assertEquals("", Facts.pick(INDEX, "how much does it cost", "", Facts.BUDGET));
		String followUp = Facts.pick(INDEX, "how much does it cost", "tell me about the zombie slayer", Facts.BUDGET);
		assertTrue(followUp.startsWith("Zombie Slayer"), followUp);
		assertTrue(Facts.leansBack("how much does it cost"));
		assertTrue(Facts.leansBack("and tier 2"));
		assertFalse(Facts.leansBack("what is the iron pike"));
	}

	@Test
	void aNewSubjectDoesNotDragTheOldOneAlong() {
		String fresh = Facts.pick(INDEX, "what is the iron pike", "tell me about the zombie slayer", Facts.BUDGET);
		assertTrue(fresh.startsWith("Iron Pike"), fresh);
		assertFalse(fresh.contains("Zombie"), fresh);
		// When both count, the question itself outweighs the one before it.
		String both = Facts.pick(INDEX, "is there an iron pike", "tell me about the zombie slayer", Facts.BUDGET);
		assertTrue(both.startsWith("Iron Pike"), both);
		assertTrue(both.contains("Zombie Slayer"), both);
	}

	@Test
	void theIndexGivesTheSameAnswersAsTheFacts() {
		List<Fact> facts = INDEX.stream().map(Facts.Indexed::fact).toList();
		for (String question : List.of("how do I start a slayer quest", "what is the iron pike", "who is the US president", "")) {
			assertEquals(Facts.pick(facts, question, Facts.BUDGET), Facts.pick(INDEX, question, "", Facts.BUDGET));
		}
		assertEquals(10, Facts.pick(INDEX, "iron pike", "", 10).length());
	}

	@Test
	void aBrainThatThrowsIsABrainThatFailed() throws Exception {
		Brain broken = request -> {
			throw new IllegalStateException("boom");
		};
		assertTrue(Brains.guarded(broken, REQUEST).isCompletedExceptionally());
		Brain fine = request -> CompletableFuture.completedFuture("Hi.");
		assertEquals("Hi.", Brains.guarded(fine, REQUEST).get());
	}

	@Test
	void theEndpointSendsItsKeyOnlyWhenThereIsOne() {
		HttpRequest keyed = EndpointBrain.request(" http://localhost:11434/v1/ ", "  sk-test ", "{}");
		assertEquals("http://localhost:11434/v1/chat/completions", keyed.uri().toString());
		assertEquals("Bearer sk-test", keyed.headers().firstValue("Authorization").orElse(""));
		assertTrue(EndpointBrain.request("http://localhost:11434/v1", "", "{}").headers().firstValue("Authorization").isEmpty());
		// An address without http:// must fail here, where the brain can catch it.
		assertThrows(IllegalArgumentException.class, () -> EndpointBrain.request("localhost:11434/v1", "", "{}"));
		assertThrows(IllegalArgumentException.class, () -> EndpointBrain.request("not a url", "", "{}"));
	}

	@Test
	void anEndpointReplyThatRanOutOfTokensLosesItsHalfSentence() {
		String json = "{\"choices\":[{\"finish_reason\":\"%s\",\"message\":{\"content\":\"The Banker keeps your coins safe when you die. He also len\"}}]}";
		assertEquals("The Banker keeps your coins safe when you die.", EndpointBrain.parse(json.formatted("length")));
		assertEquals("The Banker keeps your coins safe when you die. He also len", EndpointBrain.parse(json.formatted("stop")));
		String body = EndpointBrain.body(REQUEST, "m");
		assertTrue(body.contains("\"stop\":[\"\\nQUESTION:\""), body);
	}

	@Test
	void forgettingClearsOnePersonaAndKnowsTheLastQuestion() {
		AssistantData data = new AssistantData();
		assertEquals("", data.recentQuestions("assistant"));
		assertFalse(data.forget("assistant"));
		data.remember("assistant", "where is the bank", "At the Capitol.");
		data.remember("assistant", "and the altar", "Next to it.");
		data.remember("drius", "status", "Nominal.");
		assertEquals("where is the bank and the altar", data.recentQuestions("assistant"));
		data.remember("assistant", "what about tier 2", "Level 3 first.");
		assertEquals("and the altar what about tier 2", data.recentQuestions("assistant"));
		assertTrue(data.forget("assistant"));
		assertTrue(data.exchanges("assistant").isEmpty());
		assertEquals(1, data.exchanges("drius").size());
	}

	@Test
	void whatIsInTheHandGivesThisASubject() {
		Brain.Context context = new Brain.Context(new UUID(0, 1), "Sam", "Ring I", 96, 0, "none", false, "Iron Pike");
		Brain.Request request = new Brain.Request(Persona.MICA, context, "", List.of(), "", "what does this do");
		assertTrue(Prompt.userTurn(request).contains("no active contract, holding Iron Pike\n"), Prompt.userTurn(request));
		assertFalse(Prompt.userTurn(REQUEST).contains("holding"));
		String picked = Facts.pick(INDEX, "what does this do", "Iron Pike", Facts.BUDGET);
		assertTrue(picked.startsWith("Iron Pike"), picked);
		// A question with its own subject is not pulled toward the hand.
		assertFalse(Facts.pick(INDEX, "how do I start a slayer quest", "Iron Pike", Facts.BUDGET).contains("Iron Pike"));
	}

	@Test
	void herNameInFrontOfALineGoesWithOrWithoutItsDots() {
		assertEquals("Hello Sam.", Replies.out("MICA: Hello Sam.", "M.I.C.A"));
		assertEquals("Hello Sam.", Replies.out("Mica: Hello Sam.", "M.I.C.A"));
		assertEquals("Hello Sam.", Replies.out("M.I.C.A.: Hello Sam.", "M.I.C.A"));
		assertEquals("Mica is a mineral.", Replies.out("Mica is a mineral.", "M.I.C.A"));
		assertEquals(List.of("Vera"), Replies.labels("Vera"));
		assertEquals(List.of(), Replies.labels(""));
		// A model that goes on to write the next turn's line about the surroundings is stopped there.
		assertEquals("I can see a creeper.", Replies.out("I can see a creeper. AROUND: plains, day", "M.I.C.A"));
	}

	@Test
	void theNotesAndTheTruthAreNotEchoedEither() {
		assertEquals("Sure.", Replies.out("Sure. NOTES: they asked you to remember 1) the oak", "M.I.C.A"));
		assertEquals("Sure.", Replies.out("Sure. TRUTH: The door is gone.", "M.I.C.A"));
		for (String stop : Prompt.STOPS) {
			assertEquals("Hi.", Replies.out("Hi. " + stop.strip() + " more", "M.I.C.A"), stop);
		}
	}

	@Test
	void aSlowEndpointLeavesTheLocalModelTimeBeforeTheDeadline() {
		HttpRequest http = EndpointBrain.request("http://localhost:11434/v1", "", "{}");
		assertEquals(Brains.ENDPOINT_MILLIS, http.timeout().orElseThrow().toMillis());
		assertTrue(AiCommand.DEADLINE_MILLIS - Brains.ENDPOINT_MILLIS >= 20_000);
	}

	@Test
	void anAmpersandInHerWordsIsNotAColourCode() {
		assertEquals(-1, CutOff.glitchAt("Ask me in the Q&A."));
		assertEquals(-1, CutOff.glitchAt("R&D is upstairs &k"));
		String cut = "The door is " + CutOff.glitch(7);
		assertEquals("The door is ".length(), CutOff.glitchAt(cut));
	}
}
