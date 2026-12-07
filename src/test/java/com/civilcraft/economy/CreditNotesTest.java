package com.civilcraft.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CreditNotesTest {
	@TempDir
	Path dir;

	private final UUID alice = UUID.randomUUID();
	private final UUID bob = UUID.randomUUID();

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		Class.forName(Coins.class.getName());
		Class.forName(Treasury.class.getName());
		Class.forName(Ledger.class.getName());
		Class.forName(CreditNotes.class.getName());
	}

	@BeforeEach
	void start() {
		Config.get().startingPurse = 10_000;
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		Coins.ensure(alice);
		Coins.ensure(bob);
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
	}

	private void assertConserved() {
		assertEquals(Coins.sum() + Treasury.sum(), Ledger.supply());
		assertEquals(CreditNotes.liveTotal(), CreditNotes.held());
	}

	@Test
	void ownNoteRedeemsInFullOnceOnly() {
		String id = CreditNotes.issue(alice, "Alice", 4_000, Reason.OTHER, "test", 0);
		assertNotNull(id);
		assertEquals(6_000, Coins.purse(alice));
		assertConserved();
		CreditNotes.Redemption first = CreditNotes.redeem(id, alice, 0);
		assertEquals(CreditNotes.Status.PAID, first.status());
		assertEquals(10_000, Coins.purse(alice));
		assertEquals(CreditNotes.Status.WORTHLESS, CreditNotes.redeem(id, alice, 0).status());
		assertEquals(CreditNotes.Status.WORTHLESS, CreditNotes.redeem(id, bob, 0).status());
		assertEquals(10_000, Coins.purse(alice));
		assertEquals(10_000, Coins.purse(bob));
		assertConserved();
	}

	@Test
	void strangerPaysTheFeeAndItIsDestroyed() {
		String id = CreditNotes.issue(alice, "Alice", 4_000, Reason.DEATH, "death", 0);
		CreditNotes.Redemption result = CreditNotes.redeem(id, bob, 0);
		assertEquals(200, result.fee());
		assertEquals(3_800, result.paid());
		assertEquals(13_800, Coins.purse(bob));
		assertEquals(200, Ledger.destroyed(Reason.DEATH, 1));
		assertConserved();
	}

	@Test
	void unknownIdsAreWorthless() {
		assertEquals(CreditNotes.Status.WORTHLESS, CreditNotes.redeem("forged", bob, 0).status());
		assertEquals(10_000, Coins.purse(bob));
	}

	@Test
	void shortPurseIssuesNothing() {
		assertNull(CreditNotes.issue(alice, "Alice", 10_001, Reason.OTHER, "test", 0));
		assertEquals(10_000, Coins.purse(alice));
		assertEquals(0, CreditNotes.held());
	}

	@Test
	void expiredNotesAreWorthlessAndTheirCoinsAreDestroyed() {
		String id = CreditNotes.issue(alice, "Alice", 2_500, Reason.DEATH, "death", 1_000);
		assertEquals(CreditNotes.Status.WORTHLESS, CreditNotes.redeem(id, alice, 1_000).status());
		assertEquals(0, CreditNotes.expire(999).size());
		assertEquals(1, CreditNotes.expire(1_000).size());
		assertEquals(2_500, Ledger.destroyed(Reason.DEATH, 1));
		assertEquals(0, CreditNotes.held());
		assertConserved();
	}

	@Test
	void deathShareRoundsDown() {
		assertEquals(250, DeathPenalty.share(1_000, 25));
		assertEquals(0, DeathPenalty.share(3, 25));
		assertEquals(199, DeathPenalty.share(999, 20));
	}
}
