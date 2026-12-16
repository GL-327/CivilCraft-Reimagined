package com.civilcraft.core.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.civilcraft.core.data.Json;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AwayTest {
	private final Away.State state = new Away.State();
	private final UUID player = UUID.randomUUID();

	@Test
	void aDeathStaysUntilItIsSettled() {
		assertNull(Away.pending(state, player));
		Away.mark(state, player, "Ash", "Zombie", false, 5);
		Away.Gone gone = Away.pending(state, player);
		assertNotNull(gone);
		assertEquals("Zombie", gone.by);
		assertEquals("Zombie", Away.pending(state, player).by);
		Away.settle(state, player);
		assertNull(Away.pending(state, player));
	}

	@Test
	void aSecondDeathBeforeTheFirstIsSettledChangesNothing() {
		Away.Gone first = Away.mark(state, player, "Ash", "Zombie", false, 5);
		assertSame(first, Away.mark(state, player, "Ash", "Skeleton", true, 9));
		assertEquals("Zombie", Away.pending(state, player).by);
	}

	@Test
	void theRecordSurvivesTheFile() {
		Away.mark(state, player, "Ash", "Zombie", true, 5);
		Away.State read = Json.GSON.fromJson(Json.GSON.toJson(state), Away.State.class);
		Away.Gone gone = Away.pending(read, player);
		assertNotNull(gone);
		assertEquals("Ash", gone.name);
		assertEquals(true, gone.keep);
	}
}
