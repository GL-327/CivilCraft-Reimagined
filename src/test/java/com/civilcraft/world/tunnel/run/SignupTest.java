package com.civilcraft.world.tunnel.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SignupTest {
	@Test
	void theFirstToSignOnStartsTheCount() {
		Signup signup = new Signup();
		assertEquals(20, signup.secondsLeft(500));
		assertTrue(signup.join(UUID.randomUUID(), 1_000));
		assertEquals(20, signup.secondsLeft(1_000));
		assertEquals(10, signup.secondsLeft(1_200));
		assertEquals(1, signup.secondsLeft(1_381));
		assertFalse(signup.over(1_399));
		assertTrue(signup.over(1_400));
		assertEquals(0, signup.secondsLeft(5_000));
	}

	@Test
	void anyoneWhoSignsOnInTimeJoinsUpToFour() {
		Signup signup = new Signup();
		for (int i = 0; i < 4; i++) {
			assertTrue(signup.join(UUID.randomUUID(), 100 + i * 50));
		}
		assertFalse(signup.join(UUID.randomUUID(), 300));
		assertEquals(4, signup.members().size());
	}

	@Test
	void nobodyJoinsOnceTheCountIsOver() {
		Signup signup = new Signup();
		signup.join(UUID.randomUUID(), 0);
		assertFalse(signup.join(UUID.randomUUID(), 400));
		assertEquals(1, signup.members().size());
	}

	@Test
	void aContractorCannotSignOnTwice() {
		Signup signup = new Signup();
		UUID id = UUID.randomUUID();
		assertTrue(signup.join(id, 0));
		assertFalse(signup.join(id, 10));
	}

	@Test
	void theCountRestartsWhenEveryoneLeaves() {
		Signup signup = new Signup();
		UUID id = UUID.randomUUID();
		signup.join(id, 0);
		assertTrue(signup.leave(id));
		assertTrue(signup.isEmpty());
		assertTrue(signup.join(UUID.randomUUID(), 3_000));
		assertEquals(20, signup.secondsLeft(3_000));
	}

	@Test
	void theCountGoesOnWhileSomeoneIsLeft() {
		Signup signup = new Signup();
		UUID first = UUID.randomUUID();
		signup.join(first, 0);
		signup.join(UUID.randomUUID(), 100);
		signup.leave(first);
		assertTrue(signup.over(400));
	}
}
