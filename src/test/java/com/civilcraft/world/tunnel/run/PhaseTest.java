package com.civilcraft.world.tunnel.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PhaseTest {
	@Test
	void aRunWalksBuildingExploringKeeperOpen() {
		assertTrue(Phase.BUILDING.canGo(Phase.EXPLORING));
		assertTrue(Phase.EXPLORING.canGo(Phase.KEEPER));
		assertTrue(Phase.KEEPER.canGo(Phase.OPEN));
	}

	@Test
	void continuingGoesBackToBuilding() {
		assertTrue(Phase.OPEN.canGo(Phase.BUILDING));
		assertFalse(Phase.KEEPER.canGo(Phase.BUILDING));
		assertFalse(Phase.EXPLORING.canGo(Phase.BUILDING));
	}

	@Test
	void anAdminSkipJumpsFromExploringToOpen() {
		assertTrue(Phase.EXPLORING.canGo(Phase.OPEN));
		assertFalse(Phase.BUILDING.canGo(Phase.OPEN));
	}

	@Test
	void anythingCanEndAndNothingFollowsTheEnd() {
		for (Phase phase : Phase.values()) {
			assertEquals(phase != Phase.ENDED, phase.canGo(Phase.ENDED));
			assertFalse(Phase.ENDED.canGo(phase));
		}
	}

	@Test
	void noPhaseSkipsTheKeeperExceptOnSkip() {
		assertFalse(Phase.OPEN.canGo(Phase.KEEPER));
		assertFalse(Phase.OPEN.canGo(Phase.EXPLORING));
		assertFalse(Phase.KEEPER.canGo(Phase.EXPLORING));
	}
}
