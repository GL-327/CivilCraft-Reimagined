package com.civilcraft.economy.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Ledger;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.auction.Underground.Circle;
import com.civilcraft.economy.auction.Underground.Lot;
import com.civilcraft.economy.auction.Underground.Session;
import com.civilcraft.economy.market.CollectorLot;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A whole Underground Auction session on a fake clock, with scripted player bids. */
class UndergroundTest {
	private static final long START = 1_800_000_000_000L;
	private static final long FAIR = 1_000_000;

	@TempDir
	Path dir;

	private long now;
	private long baseline;
	private final List<UUID> players = new ArrayList<>();
	private final List<String> events = new ArrayList<>();
	private final List<long[]> sales = new ArrayList<>();
	private final List<String> winners = new ArrayList<>();
	private final List<String> announcements = new ArrayList<>();

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		for (Class<?> type : List.of(Coins.class, Treasury.class, Ledger.class, MarketMakerService.class, AuctionHouse.class,
				Underground.class, com.civilcraft.politics.Government.class)) {
			Class.forName(type.getName());
		}
	}

	@BeforeEach
	void start() {
		now = START;
		Config.get().startingPurse = 0;
		AuctionHouse.clock = () -> now;
		Underground.clock = () -> now;
		Underground.random = new Random(8);
		Underground.zone = ZoneOffset.UTC;
		Underground.announcer = announcements::add;
		AuctionHouse.notifier = (player, text) -> {
		};
		Underground.listener = new Underground.Listener() {
			@Override
			public void bid(Session session, String who, long amount, boolean collector) {
				if (collector) {
					for (CollectorLot.Collector candidate : session.bidding.collectors) {
						if (candidate.name.equals(who)) {
							events.add(who + ":" + amount + ":" + candidate.valuation);
						}
					}
				}
			}

			@Override
			public void closed(Session session, Lot lot, CollectorLot.Sale sale, String winner) {
				sales.add(new long[] {sale.price(), lot.fair, sale.player() != null ? 1 : 0});
				winners.add(winner);
			}
		};
		MarketMakerService.clock = () -> now;
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		Underground.setStage("minecraft:overworld", 0, 64, 0);
		baseline = Ledger.supply() - held();
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
		AuctionHouse.clock = System::currentTimeMillis;
		Underground.clock = System::currentTimeMillis;
		MarketMakerService.clock = System::currentTimeMillis;
		Underground.listener = new Underground.Listener() {
		};
		Underground.announcer = com.civilcraft.core.text.Txt::broadcast;
		Config.get().undergroundSchedule = new ArrayList<>(List.of("WED 20:00", "SUN 20:00"));
	}

	private UUID player(long coins) {
		UUID id = UUID.randomUUID();
		Coins.give(id, coins, Reason.ADMIN, "test");
		players.add(id);
		return id;
	}

	private long held() {
		long sum = Underground.ESCROW.balance() + AuctionHouse.ESCROW.balance() + Treasury.national().balance();
		for (UUID id : players) {
			sum += Coins.total(id);
		}
		for (Circle circle : Underground.CIRCLE) {
			sum += circle.account().balance();
		}
		return sum;
	}

	/** Coins only move between known accounts or are destroyed through the ledger. */
	private void assertConserved() {
		assertEquals(baseline, Ledger.supply() - held());
		Session session = Underground.session();
		long bid = session == null || session.bidding == null || session.bidding.leader == null ? 0 : session.bidding.currentBid;
		assertEquals(bid, Underground.ESCROW.balance(), "only the leading player bid sits in escrow");
	}

	private static Lot lot(String id) {
		Lot lot = new Lot();
		lot.item = id;
		lot.name = id;
		lot.count = 1;
		lot.fair = FAIR;
		return lot;
	}

	private void tick() {
		now += 1_000;
		Underground.advance();
		assertConserved();
	}

	@Test
	void aUnattendedLotSellsToACollectorNearFairValue() {
		assertNull(Underground.start(List.of(lot("a"))));
		while (Underground.live()) {
			tick();
		}
		assertEquals(1, sales.size());
		long price = sales.get(0)[0];
		assertEquals(0, sales.get(0)[2], "a collector won");
		assertTrue(price >= FAIR * 6 / 10, "never below the 60% reserve, was " + price);
		assertTrue(price <= FAIR * 11 / 10, "never above the highest valuation, was " + price);
		assertTrue(price > 1);
		assertTrue(Underground.CIRCLE.stream().anyMatch(circle -> circle.name().equals(winners.get(0))));
		assertEquals(0, Underground.ESCROW.balance());
		assertTrue(AuctionHouse.claim(UUID.randomUUID()).isEmpty());
	}

	@Test
	void unattendedLotsAverageCloseToFairValue() {
		double total = 0;
		int lots = 0;
		for (int seed = 0; seed < 40; seed++) {
			sales.clear();
			Underground.random = new Random(seed);
			Underground.start(List.of(lot("a"), lot("b")));
			while (Underground.live()) {
				tick();
			}
			for (long[] sale : sales) {
				total += sale[0] / (double) sale[1];
				lots++;
			}
			now += 40L * 86_400_000L;
		}
		double average = total / lots;
		assertTrue(average > 0.8 && average < 1.05, "average sale was " + average + " of fair value");
	}

	@Test
	void collectorsNeverBidPastTheirOwnLimit() {
		Underground.start(List.of(lot("a"), lot("b"), lot("c")));
		while (Underground.live()) {
			tick();
		}
		assertFalse(events.isEmpty());
		for (String event : events) {
			String[] parts = event.split(":");
			assertTrue(Long.parseLong(parts[1]) <= Long.parseLong(parts[2]), event);
			assertTrue(Long.parseLong(parts[2]) <= FAIR * 11 / 10);
		}
	}

	@Test
	void aPlayerWhoOutbidsEveryCollectorWinsAndPaysTheBidIntoTheSink() {
		UUID player = player(5_000_000);
		Underground.start(List.of(lot("a"), lot("b")));
		long supply = Ledger.supply();
		boolean bid = false;
		while (Underground.live()) {
			tick();
			Session session = Underground.session();
			if (!bid && session != null && session.bidding != null && session.lot.name.equals("b") && session.step > session.bidding.endStep - 100) {
				assertNull(Underground.bid(player, "Pat", FAIR * 13 / 10));
				assertEquals(5_000_000 - FAIR * 13 / 10, Coins.purse(player), "the bid is escrowed");
				bid = true;
			}
		}
		assertTrue(bid);
		assertEquals(0, sales.get(1)[2] - 1, "the player won the second lot");
		assertEquals(FAIR * 13 / 10, sales.get(1)[0]);
		assertEquals(List.of("b"), AuctionHouse.claim(player).items, "the item waits in the claims box until it is handed over");
		assertEquals(5_000_000 - FAIR * 13 / 10, Coins.purse(player));
		assertEquals(FAIR * 13 / 10 + (sales.get(0)[0]), supply - Ledger.supply(), "winning bids are destroyed, nothing is paid to anyone");
		assertEquals(0, Underground.ESCROW.balance());
	}

	@Test
	void outbidPlayersAreRefundedAtOnceAndLowBidsAreRefused() {
		UUID a = player(5_000_000);
		UUID b = player(5_000_000);
		Underground.start(List.of(lot("a")));
		for (int i = 0; i < 12; i++) {
			tick();
		}
		assertNotNull(Underground.bid(a, "A", Underground.minNextBid() - 1), "below the minimum raise");
		assertEquals(5_000_000, Coins.purse(a));
		assertNull(Underground.bid(a, "A", FAIR * 13 / 10));
		assertNull(Underground.bid(b, "B", FAIR * 15 / 10));
		assertEquals(5_000_000, Coins.purse(a), "the outbid player has the coins back at once");
		assertEquals(5_000_000 - FAIR * 15 / 10, Coins.purse(b));
		assertNotNull(Underground.bid(a, "A", FAIR * 15 / 10 + 1), "a raise under 5% is too low");
		assertConserved();
	}

	@Test
	void aCollectorWithoutBudgetSitsOut() {
		Underground.start(List.of(lot("a")));
		for (Circle circle : Underground.CIRCLE) {
			Treasury account = circle.account();
			account.take(account.balance(), Reason.ADMIN, "test drain");
		}
		baseline = Ledger.supply() - held();
		while (Underground.live()) {
			tick();
		}
		assertEquals(0, sales.get(0)[0], "nobody could pay the reserve, the lot is withdrawn");
		assertEquals(0, sales.get(0)[2]);
	}

	@Test
	void budgetsResetEachMonthAndUnspentCoinsLapse() {
		Underground.start(List.of(lot("a")));
		long varra = Underground.CIRCLE.get(0).account().balance();
		assertEquals(30_000_000, varra);
		assertEquals(20_000_000, Underground.CIRCLE.get(1).account().balance());
		assertEquals(10_000_000, Underground.CIRCLE.get(2).account().balance());
		while (Underground.live()) {
			tick();
		}
		now += 40L * 86_400_000L;
		baseline = Ledger.supply() - held();
		Underground.start(List.of(lot("a")));
		assertEquals(30_000_000, Underground.CIRCLE.get(0).account().balance());
		assertEquals(60_000_000, Underground.CIRCLE.stream().mapToLong(c -> c.account().balance()).sum());
		baseline = Ledger.supply() - held();
		assertConserved();
	}

	@Test
	void aSessionSurvivesASaveAndReloadMidLot() {
		UUID player = player(10_000_000);
		Underground.start(List.of(lot("a"), lot("b")));
		while (Underground.session().bidding == null || Underground.session().step < Underground.session().bidding.endStep - 60) {
			tick();
		}
		assertNull(Underground.bid(player, "Pat", Underground.minNextBid()));
		long bid = Underground.session().bidding.currentBid;
		long step = Underground.session().step;
		Ledger.stop();
		JsonStore.unloadAll();
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		Session session = Underground.session();
		assertNotNull(session);
		assertEquals(step, session.step);
		assertEquals(bid, session.bidding.currentBid);
		assertEquals(player, session.bidding.leader);
		assertEquals("Pat", session.leaderName);
		assertEquals(bid, Underground.ESCROW.balance());
		while (Underground.live()) {
			tick();
		}
		assertEquals(2, sales.size());
		assertEquals(0, Underground.ESCROW.balance());
	}

	@Test
	void aLongPauseCatchesUpAFewStepsAtATime() {
		Underground.start(List.of(lot("a")));
		now += 3_600_000;
		Underground.advance();
		assertTrue(Underground.session().step <= 60, "a pause does not replay an hour in one call");
		while (Underground.live()) {
			Underground.advance();
		}
		assertEquals(1, sales.size());
		assertConserved();
	}

	@Test
	void aStoppedSessionReturnsTheLeadingBid() {
		UUID player = player(5_000_000);
		Underground.start(List.of(lot("a")));
		for (int i = 0; i < 10; i++) {
			tick();
		}
		assertNull(Underground.bid(player, "Pat", Underground.minNextBid() + FAIR));
		Underground.abort();
		assertFalse(Underground.live());
		assertEquals(5_000_000, Coins.purse(player));
		assertConserved();
	}

	@Test
	void theScheduleFindsTheNextWednesdayOrSundayEvening() {
		List<String> slots = List.of("WED 20:00", "SUN 20:00");
		ZonedDateTime monday = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, ZoneOffset.UTC);
		assertEquals(ZonedDateTime.of(2026, 12, 9, 20, 0, 0, 0, ZoneOffset.UTC), Underground.nextStart(monday, slots));
		assertEquals(ZonedDateTime.of(2026, 12, 13, 20, 0, 0, 0, ZoneOffset.UTC), Underground.nextStart(Underground.nextStart(monday, slots), slots));
		assertEquals(ZonedDateTime.of(2026, 12, 16, 20, 0, 0, 0, ZoneOffset.UTC),
			Underground.nextStart(ZonedDateTime.of(2026, 12, 13, 20, 0, 0, 0, ZoneOffset.UTC), slots));
		assertNull(Underground.nextStart(monday, List.of("garbage")));
	}

	@Test
	void theClockAnnouncesThenOpensTheEventOnSchedule() {
		now = ZonedDateTime.of(2026, 12, 9, 19, 5, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
		Underground.tick(() -> List.of(lot("a")));
		assertFalse(Underground.live());
		assertEquals(1, announcements.size(), "the one-hour notice");
		now += 60_000;
		Underground.tick(() -> List.of(lot("a")));
		assertEquals(1, announcements.size(), "each notice is made once");
		now = ZonedDateTime.of(2026, 12, 9, 19, 52, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
		Underground.tick(() -> List.of(lot("a")));
		assertEquals(2, announcements.size(), "the ten-minute notice");
		now = ZonedDateTime.of(2026, 12, 9, 20, 0, 1, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
		Underground.tick(() -> List.of(lot("a")));
		assertTrue(Underground.live());
		assertTrue(announcements.get(2).contains("open"));
	}

	@Test
	void anEventMissedByTooLongIsSkippedNotStartedLate() {
		now = ZonedDateTime.of(2026, 12, 9, 12, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
		Underground.tick(() -> List.of(lot("a")));
		now = ZonedDateTime.of(2026, 12, 9, 21, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli();
		Underground.tick(() -> List.of(lot("a")));
		assertFalse(Underground.live());
	}

	@Test
	void everyLotRunsInOrderAndTheEventEndsAfterTheLastOne() {
		Underground.start(List.of(lot("a"), lot("b"), lot("c")));
		int ticks = 0;
		while (Underground.live()) {
			tick();
			ticks++;
		}
		assertEquals(3, sales.size());
		assertTrue(ticks < 45 * 60, "three lots fit in the 45 minutes");
		assertNotNull(Underground.start(List.of()));
	}
}
