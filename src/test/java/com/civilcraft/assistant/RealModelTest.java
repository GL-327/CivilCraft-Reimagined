package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.civilcraft.assistant.Facts.Fact;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Runs the real model through LocalBrain's own path. Skipped unless {@code -PllmModel=<file.gguf>} is given to gradle. */
class RealModelTest {
	private static final List<Fact> INDEX = List.of(
		new Fact("Slayer quests", "Start one at a Slayer Altar: pay the fee, kill that family of mob to charge the altar, then the boss comes. /slayer lists the families. Tier 2 and up need slayer level 3 in that family."),
		new Fact("Zombie Slayer", "CRD-001, folk name Zombie Slayer, boss Revenant. Tier 1: fee 2000 coins, 25 kills to charge."),
		new Fact("Slayer Altar", "A station you walk up to and use (Start a quest)."),
		new Fact("The Way Out", "At the Capitol. Sign on for 2500 coins. Up to four go through copies of the Capitol, each open 12 minutes, collect a sample case and can signal for recovery at any tunnel."));

	@Test
	void threeQuestionsThroughTheRealModel() throws Exception {
		String model = System.getProperty("civilcraft.llm.model");
		assumeTrue(model != null && !model.isBlank(), "civilcraft.llm.model is not set");
		Path file = Path.of(model);
		assumeTrue(Files.isRegularFile(file), "no model file at " + file);
		LocalBrain brain = new LocalBrain();
		long loadStart = System.nanoTime();
		brain.loadFrom(file);
		System.out.printf("LLM loaded in %.1f s%n", (System.nanoTime() - loadStart) / 1e9);
		try {
			UUID who = UUID.fromString("11111111-2222-3333-4444-555555555555");
			for (String question : List.of("how do I start a slayer quest", "who is the US president", "how do I get out of here")) {
				Brain.Context context = new Brain.Context(who, "Sam", "Ring I", 96, 4_200, "none", false);
				Brain.Request request = new Brain.Request(Persona.CARA, context, Traits.line(who), List.of(), Facts.pick(INDEX, question, Facts.BUDGET), question);
				long start = System.nanoTime();
				String reply = brain.reply(request).get(10, TimeUnit.MINUTES);
				System.out.println("PROMPT>>>" + System.lineSeparator() + LocalBrain.lastPrompt + System.lineSeparator() + "<<<PROMPT");
				System.out.printf("%nQ: %s%nFACTS: %s%nA: %s%n(%.1f s, %.1f tokens per second, %d chars)%n", question, request.facts().replace('\n', '/'), reply,
					(System.nanoTime() - start) / 1e9, brain.tokensPerSecond(), reply.length());
			}
		} finally {
			brain.close();
		}
	}
}
