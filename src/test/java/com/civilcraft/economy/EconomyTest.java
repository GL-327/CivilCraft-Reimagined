package com.civilcraft.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EconomyTest {
	private static final long DAY = 24L * 60 * 60 * 1000;

	@TempDir
	Path dir;

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		// Static stores register themselves when their class initialises.
		Class.forName(Coins.class.getName());
		Class.forName(Treasury.class.getName());
		Class.forName(Ledger.class.getName());
	}

	@BeforeEach
	void start() {
		Config.get().startingPurse = 1000;
		Ledger.clock = () -> 1_800_000_000_000L;
		JsonStore.loadAll(dir);
		Ledger.start(dir);
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
		Ledger.clock = System::currentTimeMillis;
	}

	private static long createdMinusDestroyed() {
		long net = 0;
		for (Reason reason : Reason.values()) {
			net += Ledger.created(reason, 7) - Ledger.destroyed(reason, 7);
		}
		return net;
	}

	private static void assertConserved() {
		long accounts = Coins.sum() + Treasury.sum();
		assertEquals(accounts, Ledger.supply());
		assertEquals(accounts, createdMinusDestroyed());
	}

	@Test
	void newPlayersStartWithTheConfiguredPurse() {
		UUID a = UUID.randomUUID();
		assertFalse(Coins.exists(a));
		assertEquals(0, Coins.purse(a));
		Coins.ensure(a);
		assertEquals(1000, Coins.purse(a));
		assertEquals(0, Coins.bank(a));
		assertEquals(1000, Ledger.created(Reason.STARTING_PURSE, 1));
		Coins.ensure(a);
		assertEquals(1000, Coins.purse(a));
		assertConserved();
	}

	@Test
	void takeFailsWithoutChangeWhenShort() {
		UUID a = UUID.randomUUID();
		Coins.ensure(a);
		assertFalse(Coins.take(a, 1001, Reason.REFORGE, ""));
		assertEquals(1000, Coins.purse(a));
		assertTrue(Coins.take(a, 1000, Reason.REFORGE, "anvil"));
		assertEquals(0, Coins.purse(a));
		assertEquals(1000, Ledger.destroyed(Reason.REFORGE, 1));
		assertConserved();
	}

	@Test
	void transferMovesCoinsAndFailsWhenShort() {
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		Coins.ensure(a);
		Coins.ensure(b);
		assertTrue(Coins.transfer(a, b, 400, Reason.PAY, "hi"));
		assertFalse(Coins.transfer(a, b, 601, Reason.PAY, "too much"));
		assertEquals(600, Coins.purse(a));
		assertEquals(1400, Coins.purse(b));
		assertEquals(2, Ledger.recent(a, 10).size());
		assertEquals("hi", Ledger.recent(b, 1).get(0).note());
		assertConserved();
	}

	@Test
	void bankDepositAndWithdraw() {
		UUID a = UUID.randomUUID();
		Coins.ensure(a);
		assertTrue(Coins.deposit(a, 700));
		assertFalse(Coins.deposit(a, 301));
		assertEquals(300, Coins.purse(a));
		assertEquals(700, Coins.bank(a));
		assertTrue(Coins.withdraw(a, 200));
		assertFalse(Coins.withdraw(a, 501));
		assertEquals(500, Coins.purse(a));
		assertEquals(500, Coins.bank(a));
		assertConserved();
	}

	@Test
	void invalidAmountsAndReasonsAreRejected() {
		UUID a = UUID.randomUUID();
		Coins.ensure(a);
		assertThrows(IllegalArgumentException.class, () -> Coins.give(a, -1, Reason.MOB_KILL, ""));
		assertThrows(IllegalArgumentException.class, () -> Coins.take(a, -1, Reason.REFORGE, ""));
		assertThrows(IllegalArgumentException.class, () -> Coins.deposit(a, -5));
		assertThrows(IllegalArgumentException.class, () -> Coins.give(a, Long.MAX_VALUE, Reason.MOB_KILL, ""));
		assertThrows(IllegalArgumentException.class, () -> Coins.give(a, 10, Reason.REFORGE, ""));
		assertThrows(IllegalArgumentException.class, () -> Coins.take(a, 10, Reason.MOB_KILL, ""));
		assertThrows(IllegalArgumentException.class, () -> Coins.transfer(a, a, 10, Reason.MOB_KILL, ""));
		assertFalse(Coins.take(a, Long.MAX_VALUE, Reason.REFORGE, ""));
		assertEquals(1000, Coins.purse(a));
		assertTrue(Coins.take(a, 1, Reason.ADMIN, "admin may do all three"));
		Coins.give(a, 1, Reason.ADMIN, "");
		assertConserved();
	}

	@Test
	void transferNeverOverflowsTheReceiver() {
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		Coins.give(a, Coins.MAX_BALANCE - 1000, Reason.ADMIN, "");
		Coins.ensure(b);
		assertFalse(Coins.transfer(b, a, 1000, Reason.PAY, ""));
		assertEquals(1000, Coins.purse(b));
		assertEquals(Coins.MAX_BALANCE, Coins.purse(a));
		assertConserved();
	}

	@Test
	void treasuryMovesCoinsToAndFromPlayers() {
		UUID a = UUID.randomUUID();
		Coins.ensure(a);
		Treasury national = Treasury.national();
		assertTrue(national.collectFrom(a, 300, Reason.TAX, "income"));
		assertFalse(national.collectFrom(a, 701, Reason.TAX, "too much"));
		assertEquals(300, national.balance());
		assertFalse(national.payTo(a, 301, Reason.BANK_INTEREST, ""));
		assertTrue(national.payTo(a, 100, Reason.BANK_INTEREST, ""));
		Treasury pool = Treasury.account("trader:ore");
		assertTrue(national.transferTo(pool, 150, Reason.POLITICS, ""));
		assertFalse(pool.take(151, Reason.UPKEEP, ""));
		assertTrue(pool.take(50, Reason.UPKEEP, ""));
		pool.give(25, Reason.SLAYER_REWARD, "");
		assertEquals(50, national.balance());
		assertEquals(125, pool.balance());
		assertEquals(1000 - 300 + 100, Coins.purse(a));
		assertConserved();
	}

	@Test
	void randomOperationsConserveCoins() {
		Random random = new Random(42);
		List<UUID> players = new ArrayList<>();
		for (int i = 0; i < 12; i++) {
			players.add(UUID.randomUUID());
		}
		List<Treasury> treasuries = List.of(Treasury.national(), Treasury.account("a"), Treasury.account("b"));
		Reason[] sources = {Reason.MOB_KILL, Reason.SHOP_SALE, Reason.SLAYER_REWARD, Reason.CARAVAN, Reason.ADMIN};
		Reason[] sinks = {Reason.SHOP_PURCHASE, Reason.REFORGE, Reason.DEATH, Reason.UPKEEP, Reason.ADMIN};
		Reason[] transfers = {Reason.PAY, Reason.TAX, Reason.BAZAAR, Reason.AUCTION, Reason.POLITICS, Reason.OTHER};

		for (int i = 0; i < 20_000; i++) {
			UUID p = players.get(random.nextInt(players.size()));
			UUID q = players.get(random.nextInt(players.size()));
			Treasury t = treasuries.get(random.nextInt(treasuries.size()));
			Treasury u = treasuries.get(random.nextInt(treasuries.size()));
			long amount = random.nextInt(4) == 0 ? random.nextInt(50_000) : random.nextInt(800);
			long supplyBefore = Ledger.supply();
			switch (random.nextInt(11)) {
				case 0 -> Coins.give(p, amount, sources[random.nextInt(sources.length)], "");
				case 1 -> Coins.take(p, amount, sinks[random.nextInt(sinks.length)], "");
				case 2 -> Coins.transfer(p, q, amount, transfers[random.nextInt(transfers.length)], "");
				case 3 -> Coins.deposit(p, amount);
				case 4 -> Coins.withdraw(p, amount);
				case 5 -> t.give(amount, sources[random.nextInt(sources.length)], "");
				case 6 -> t.take(amount, sinks[random.nextInt(sinks.length)], "");
				case 7 -> t.payTo(p, amount, transfers[random.nextInt(transfers.length)], "");
				case 8 -> t.collectFrom(p, amount, transfers[random.nextInt(transfers.length)], "");
				case 9 -> t.transferTo(u, amount, transfers[random.nextInt(transfers.length)], "");
				default -> Coins.transfer(p, p, amount, Reason.OTHER, "");
			}
			assertTrue(Coins.sum() + Treasury.sum() == Ledger.supply(), "step " + i);
			assertTrue(supplyBefore >= 0 && Ledger.supply() >= 0);
		}
		assertConserved();
		for (UUID id : players) {
			assertTrue(Coins.purse(id) >= 0 && Coins.bank(id) >= 0);
		}
	}

	@Test
	void totalsCoverTheLastSevenDays() {
		UUID a = UUID.randomUUID();
		long start = Ledger.clock.getAsLong();
		for (int day = 0; day < 10; day++) {
			long now = start + day * DAY;
			Ledger.clock = () -> now;
			Coins.give(a, 100, Reason.MOB_KILL, "");
		}
		assertEquals(100, Ledger.created(Reason.MOB_KILL, 1));
		assertEquals(700, Ledger.created(Reason.MOB_KILL, 7));
		assertEquals(0, Ledger.destroyed(Reason.MOB_KILL, 7));
	}

	@Test
	void everythingSurvivesARestart() throws IOException {
		UUID a = UUID.randomUUID();
		Coins.ensure(a);
		Coins.deposit(a, 250);
		Coins.take(a, 100, Reason.SLAYER_FEE, "fee");
		Treasury.account("town").give(77, Reason.CARAVAN, "");
		long supply = Ledger.supply();
		Ledger.flush();
		JsonStore.saveAll();
		stop();

		start();
		assertEquals(650, Coins.purse(a));
		assertEquals(250, Coins.bank(a));
		assertEquals(77, Treasury.account("town").balance());
		assertEquals(supply, Ledger.supply());
		assertEquals(100, Ledger.destroyed(Reason.SLAYER_FEE, 1));
		assertEquals("fee", Ledger.recent(a, 1).get(0).note());
		try (var files = Files.list(dir.resolve("ledger"))) {
			assertEquals(1, files.count());
		}
		assertConserved();
	}
}
