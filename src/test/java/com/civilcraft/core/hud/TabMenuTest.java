package com.civilcraft.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import org.junit.jupiter.api.Test;

class TabMenuTest {
	@Test
	void columnsJoinSoManyToALineAndKeepTheRest() {
		assertEquals(List.of("a   b", "c   d", "e"), TabMenu.columns(List.of("a", "b", "c", "d", "e"), 2));
		assertEquals(List.of(), TabMenu.columns(List.of(), 3));
	}
}