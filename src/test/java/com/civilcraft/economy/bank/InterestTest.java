package com.civilcraft.economy.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Ledger;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InterestTest {
	@TempDir
	Path dir;

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		Class.forName(Coins.class.getName());
		Class.forName(Treasury.class.getName());
		Class.forName(Ledger.class.getName());
	}

	@BeforeEach
	void start() {
		Config.get().startingPurse = 0;
		JsonStore.loadAll(dir);
		Ledger.start(dir);
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
	}

	@Test
	void interestIsASeventhOfTheWeeklyRateOnTheCappedBalance() {
		assertEquals(7, Interest.due(10_000, 50_000, 0.005));
		assertEquals(Interest.due(50_000, 50_000, 0.005), Interest.due(9_000_000, 50_000, 0.005));
		assertEquals(0, Interest.due(1_000, 50_000, 0));
	}

	@Test
	void fullPaymentWhenTheTreasuryCovers() {
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		Map<UUID, Long> due = new LinkedHashMap<>();
		due.put(a, 100L);
		due.put(b, 50L);
		assertEquals(due, Interest.scale(due, 150));
	}

	@Test
	void shortfallScalesEveryoneAlikeAndNeverOverpays() {
		Map<UUID, Long> due = new LinkedHashMap<>();
		for (int i = 0; i < 7; i++) {
			due.put(UUID.randomUUID(), 1_000L + i * 333);
		}
		Map<UUID, Long> paid = Interest.scale(due, 3_001);
		long sum = paid.values().stream().mapToLong(Long::longValue).sum();
		assertTrue(sum <= 3_001 && sum >= 2_990);
		long total = due.values().stream().mapToLong(Long::longValue).sum();
		due.forEach((id, owed) -> assertEquals(owed * 3_001.0 / total, paid.get(id), 1.0));
		assertEquals(Map.of(), Interest.scale(Map.of(), 0));
	}

	@Test
	void payingFromTheTreasuryConservesTheSupply() {
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		Coins.give(a, 40_000, Reason.ADMIN, "test");
		Coins.give(b, 20_000, Reason.ADMIN, "test");
		Treasury.national().give(100, Reason.ADMIN, "test");
		Map<UUID, Long> due = new LinkedHashMap<>();
		due.put(a, 200L);
		due.put(b, 100L);
		for (Map.Entry<UUID, Long> entry : Interest.scale(due, Treasury.national().balance()).entrySet()) {
			Treasury.national().payTo(entry.getKey(), entry.getValue(), Reason.BANK_INTEREST, "interest");
		}
		assertTrue(Treasury.national().balance() <= 1);
		assertEquals(60_100, Coins.total(a) + Coins.total(b) + Treasury.national().balance());
		assertEquals(60_100, Ledger.supply());
	}
}
