package com.civilcraft.world.protect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.world.protect.Protection.Action;
import com.civilcraft.world.protect.Protection.Query;
import com.civilcraft.world.protect.Protection.Verdict;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProtectionTest {
	private static final Query BREAK = new Query(Action.BREAK, null, null, null, null, null);

	@BeforeEach
	@AfterEach
	void clean() {
		Protection.clearRules();
	}

	@Test
	void noRulesMeansAllowed() {
		assertEquals(Verdict.ALLOW, Protection.evaluate(BREAK));
	}

	@Test
	void lowerPriorityIsAskedFirstAndFirstAnswerWins() {
		Protection.addRule(10, q -> Verdict.deny("late"));
		Protection.addRule(-5, q -> Verdict.ALLOW);
		assertEquals(Verdict.ALLOW, Protection.evaluate(BREAK));

		Protection.clearRules();
		Protection.addRule(Protection.DEFAULT, q -> Verdict.ALLOW);
		Protection.addRule(Protection.FIRST, q -> Verdict.deny("first"));
		Verdict verdict = Protection.evaluate(BREAK);
		assertTrue(verdict.denied());
		assertEquals("first", verdict.reason());
	}

	@Test
	void samePriorityKeepsRegistrationOrder() {
		List<String> asked = new ArrayList<>();
		Protection.addRule(q -> {
			asked.add("a");
			return Verdict.PASS;
		});
		Protection.addRule(q -> {
			asked.add("b");
			return Verdict.PASS;
		});
		Protection.addRule(-1, q -> {
			asked.add("early");
			return Verdict.PASS;
		});
		Protection.addRule(q -> {
			asked.add("c");
			return Verdict.deny("c");
		});
		Protection.addRule(q -> {
			asked.add("never");
			return Verdict.deny("never");
		});
		assertEquals("c", Protection.evaluate(BREAK).reason());
		assertEquals(List.of("early", "a", "b", "c"), asked);
	}

	@Test
	void passingRulesFallThroughToAllow() {
		Protection.addRule(q -> Verdict.PASS);
		Protection.addRule(q -> q.action() == Action.PLACE ? Verdict.deny("no placing") : Verdict.PASS);
		assertFalse(Protection.evaluate(BREAK).denied());
		assertTrue(Protection.evaluate(new Query(Action.PLACE, null, null, null, null, null)).denied());
	}

	@Test
	void rulesSeeWhichActionAndOrigin() {
		Protection.addRule(q -> q.action() == Action.MACHINE && q.origin() != null ? Verdict.deny("piston") : Verdict.PASS);
		assertTrue(Protection.evaluate(new Query(Action.MACHINE, null, null, null, null, net.minecraft.core.BlockPos.ZERO)).denied());
		assertFalse(Protection.evaluate(new Query(Action.EXPLOSION, null, null, null, null, null)).denied());
	}
}
