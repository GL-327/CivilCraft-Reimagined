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
import com.civilcraft.economy.auction.AuctionHouse.Category;
import com.civilcraft.economy.auction.AuctionHouse.Claim;
import com.civilcraft.economy.auction.AuctionHouse.Listing;
import com.civilcraft.economy.auction.AuctionHouse.Packed;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The auction house on real coin accounts and a fake clock. Items are opaque text here, which is all the house ever sees of them. */
class AuctionHouseTest {
	private static final long START = 1_800_000_000_000L;
	private static final long HOUR = 3_600_000L;
	private static final String[] NPC_SELLERS = {"Bram Coldhammer", "Mother Pell", "Tamsin Reed", "Kael Vantor", "Odile Fenwright"};

	@TempDir
	Path dir;

	private long now;
	private long baseline;
	private int itemCounter;
	private final List<UUID> players = new ArrayList<>();
	private final Set<String> carried = new HashSet<>();

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		for (Class<?> type : List.of(Coins.class, Treasury.class, Ledger.class, MarketMakerService.class, AuctionHouse.class,
				com.civilcraft.politics.Government.class)) {
			Class.forName(type.getName());
		}
	}

	@BeforeEach
	void start() {
		now = START;
		Config.get().startingPurse = 0;
		AuctionHouse.clock = () -> now;
		MarketMakerService.clock = () -> now;
		AuctionHouse.random = new Random(4);
		AuctionHouse.notifier = (player, text) -> {
		};
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		MarketMakerService.ready();
		baseline = Ledger.supply() - held();
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
		AuctionHouse.clock = System::currentTimeMillis;
		MarketMakerService.clock = System::currentTimeMillis;
		AuctionHouse.packer = AuctionHouse::pack;
	}

	private UUID player(long coins) {
		UUID id = UUID.randomUUID();
		Coins.give(id, coins, Reason.ADMIN, "test");
		players.add(id);
		return id;
	}

	/** Every coin in an account this test can touch. */
	private long held() {
		long sum = AuctionHouse.ESCROW.balance() + Treasury.national().balance();
		for (UUID id : players) {
			sum += Coins.total(id);
		}
		for (String name : NPC_SELLERS) {
			sum += MarketMakerService.npcAccount(name).balance();
		}
		return sum;
	}

	private Packed item() {
		return new Packed("item-" + itemCounter++, "Test item " + itemCounter, Category.WEAPONS, 1);
	}

	private String list(UUID seller, boolean auction, long price, int hours) {
		return AuctionHouse.list(seller, "p" + players.indexOf(seller), item(), auction, price, hours);
	}

	private void assertSound() {
		long owed = 0;
		for (Listing listing : AuctionHouse.active()) {
			owed += listing.auction ? listing.bid : 0;
		}
		for (UUID id : players) {
			Claim claim = AuctionHouse.claim(id);
			owed += claim.refund + claim.proceeds;
		}
		assertEquals(owed, AuctionHouse.ESCROW.balance(), "escrow holds exactly the standing bids and unclaimed coins");
		// Coins are only ever moved or destroyed by the house: nothing appeared from nowhere.
		assertEquals(baseline, Ledger.supply() - held(), "no coins created or lost outside the ledger");
	}

	private void assertItemsOnce(int created) {
		List<String> seen = new ArrayList<>(carried);
		for (Listing listing : AuctionHouse.active()) {
			seen.add(listing.item);
		}
		for (UUID id : players) {
			seen.addAll(AuctionHouse.claim(id).items);
		}
		assertEquals(created, seen.size(), "every item is in exactly one place");
		assertEquals(created, new HashSet<>(seen).size());
	}

	private void collect(UUID id) {
		AuctionHouse.claimCoins(id);
		for (String text : List.copyOf(AuctionHouse.claim(id).items)) {
			AuctionHouse.itemTaken(id, text);
			carried.add(text);
		}
	}

	@Test
	void listingChargesTheFeeAndEnforcesTheLimit() {
		UUID seller = player(1_000_000);
		assertNull(list(seller, false, 50_000, 24));
		assertEquals(1_000_000 - 500, Coins.purse(seller), "1% of 50,000");
		assertNull(list(seller, false, 5_000, 24));
		assertEquals(1_000_000 - 500 - 100, Coins.purse(seller), "the minimum fee is 100");
		for (int i = 2; i < 14; i++) {
			assertNull(list(seller, false, 10_000, 24));
		}
		long before = Coins.purse(seller);
		assertNotNull(list(seller, false, 10_000, 24), "the 15th active listing is refused");
		assertEquals(before, Coins.purse(seller), "a refused listing costs nothing");
		assertNotNull(list(player(1_000), false, 5, 7), "only 6, 12, 24 and 48 hours");
		assertSound();
	}

	@Test
	void aSellerWhoCannotPayTheFeeDoesNotListAnything() {
		UUID broke = player(50);
		assertNotNull(list(broke, false, 10_000, 24));
		assertEquals(0, AuctionHouse.active().size());
		assertEquals(50, Coins.purse(broke));
	}

	@Test
	void outbidCoinsReturnAtOnceAndBidsAreEscrowed() {
		UUID seller = player(10_000);
		UUID a = player(100_000);
		UUID b = player(100_000);
		list(seller, true, 1_000, 24);
		long id = AuctionHouse.active().get(0).id;
		assertEquals(0, AuctionHouse.active().get(0).bid);
		assertNull(AuctionHouse.bid(a, "a", id, 1_000));
		assertEquals(99_000, Coins.purse(a));
		assertNotNull(AuctionHouse.bid(b, "b", id, 1_050), "the minimum raise is 10% at this price");
		assertNull(AuctionHouse.bid(b, "b", id, 1_100));
		assertEquals(100_000, Coins.purse(a), "outbid coins are back in the purse");
		assertEquals(98_900, Coins.purse(b));
		assertNotNull(AuctionHouse.bid(seller, "seller", id, 5_000), "no bidding on your own listing");
		assertSound();
	}

	@Test
	void aLeaderRaisingTheirOwnBidLocksOnlyTheDifference() {
		UUID seller = player(10_000);
		UUID a = player(10_000);
		list(seller, true, 1_000, 24);
		long id = AuctionHouse.active().get(0).id;
		AuctionHouse.bid(a, "a", id, 1_000);
		assertNull(AuctionHouse.bid(a, "a", id, 1_500));
		assertEquals(8_500, Coins.purse(a));
		assertSound();
	}

	@Test
	void bidsDrawOnTheBankWhenThePurseIsShort() {
		UUID seller = player(10_000);
		UUID a = player(1_000);
		Coins.deposit(a, 900);
		list(seller, true, 800, 24);
		assertNull(AuctionHouse.bid(a, "a", AuctionHouse.active().get(0).id, 800));
		assertEquals(200, Coins.total(a));
		assertSound();
	}

	@Test
	void aLateBidExtendsTheEndButOnlyAFewTimes() {
		UUID seller = player(10_000);
		UUID a = player(1_000_000_000);
		UUID b = player(1_000_000_000);
		list(seller, true, 1_000, 6);
		Listing listing = AuctionHouse.active().get(0);
		long originalEnd = listing.endsAt;
		now = START + 3 * HOUR;
		AuctionHouse.bid(a, "a", listing.id, 1_000);
		assertEquals(originalEnd, listing.endsAt, "a bid far from the end changes nothing");
		now = originalEnd - 60_000;
		AuctionHouse.bid(b, "b", listing.id, listing.minNextBid());
		assertEquals(now + 300_000, listing.endsAt, "five more minutes after a last-minute bid");
		for (int i = 0; i < 40; i++) {
			now = listing.endsAt - 1_000;
			AuctionHouse.bid(i % 2 == 0 ? a : b, "x", listing.id, listing.minNextBid());
		}
		assertEquals(20, listing.extensions, "extensions are capped");
		assertSound();
	}

	@Test
	void saleFeeAndTaxRoundUpAgainstTheSeller() {
		UUID seller = player(10_000);
		UUID buyer = player(100_000);
		list(seller, false, 1_001, 24);
		long id = AuctionHouse.active().get(0).id;
		long national = Treasury.national().balance();
		assertNull(AuctionHouse.buy(buyer, "buyer", id));
		assertEquals(98_999, Coins.purse(buyer));
		assertEquals(31, AuctionHouse.saleFee(1_001), "3% of 1,001 rounded up");
		assertEquals(970, AuctionHouse.claim(seller).proceeds);
		long purse = Coins.purse(seller);
		AuctionHouse.Paid paid = AuctionHouse.claimCoins(seller);
		assertEquals(970, paid.proceeds());
		assertEquals(20, paid.tax(), "2% sales tax of 970 rounded up");
		assertEquals(purse + 950, Coins.purse(seller));
		assertEquals(national + 20, Treasury.national().balance());
		assertEquals(List.of("item-0"), AuctionHouse.claim(buyer).items);
		assertSound();
	}

	@Test
	void expiredListingsAndFinishedAuctionsWaitInClaims() {
		UUID seller = player(10_000);
		UUID bidder = player(50_000);
		list(seller, false, 5_000, 6);
		list(seller, true, 2_000, 6);
		AuctionHouse.bid(bidder, "bidder", AuctionHouse.active().get(1).id, 2_000);
		now = START + 7 * HOUR;
		AuctionHouse.settleEnded();
		assertEquals(0, AuctionHouse.active().size());
		assertEquals(List.of("item-0"), AuctionHouse.claim(seller).items, "the unsold item comes back");
		assertEquals(1_940, AuctionHouse.claim(seller).proceeds, "2,000 less the 3% fee of 60");
		assertEquals(List.of("item-1"), AuctionHouse.claim(bidder).items);
		collect(seller);
		collect(bidder);
		assertTrue(AuctionHouse.claim(seller).isEmpty());
		assertItemsOnce(2);
		assertSound();
	}

	@Test
	void cancelAndBuyOnTheSameListingNeverBothSucceed() {
		UUID seller = player(10_000);
		UUID buyer = player(100_000);
		list(seller, false, 5_000, 24);
		long id = AuctionHouse.active().get(0).id;
		assertNull(AuctionHouse.cancel(seller, id));
		assertNotNull(AuctionHouse.buy(buyer, "buyer", id));
		assertEquals(100_000, Coins.purse(buyer));
		assertEquals(List.of("item-0"), AuctionHouse.claim(seller).items);

		list(seller, false, 5_000, 24);
		long second = AuctionHouse.active().get(0).id;
		assertNull(AuctionHouse.buy(buyer, "buyer", second));
		assertNotNull(AuctionHouse.cancel(seller, second));
		assertTrue(AuctionHouse.claim(seller).items.size() == 1, "the sold item is not in the seller's claims");
		assertEquals(List.of("item-1"), AuctionHouse.claim(buyer).items);
		assertItemsOnce(2);
		assertSound();
	}

	@Test
	void anAuctionWithBidsCannotBeCancelled() {
		UUID seller = player(10_000);
		UUID bidder = player(10_000);
		list(seller, true, 1_000, 24);
		long id = AuctionHouse.active().get(0).id;
		AuctionHouse.bid(bidder, "bidder", id, 1_000);
		assertNotNull(AuctionHouse.cancel(seller, id));
		assertEquals(1, AuctionHouse.active().size());
	}

	@Test
	void stateSurvivesASaveAndReload() {
		UUID seller = player(10_000);
		UUID bidder = player(10_000);
		list(seller, true, 1_000, 24);
		AuctionHouse.bid(bidder, "bidder", AuctionHouse.active().get(0).id, 1_200);
		Ledger.stop();
		JsonStore.unloadAll();
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		Listing listing = AuctionHouse.active().get(0);
		assertEquals(1_200, listing.bid);
		assertEquals(bidder, listing.bidder);
		assertEquals("item-0", listing.item);
		now = START + 25 * HOUR;
		AuctionHouse.settleEnded();
		assertEquals(List.of("item-0"), AuctionHouse.claim(bidder).items);
		assertSound();
	}

	@Test
	void randomPlayAlwaysConservesCoinsAndItems() {
		Random rng = new Random(99);
		for (int i = 0; i < 6; i++) {
			player(200_000);
		}
		int created = 0;
		for (int op = 0; op < 1_500; op++) {
			UUID who = players.get(rng.nextInt(players.size()));
			List<Listing> open = AuctionHouse.active();
			switch (rng.nextInt(7)) {
				case 0, 1 -> {
					if (list(who, rng.nextBoolean(), 100 + rng.nextInt(20_000), AuctionHouse.HOURS[rng.nextInt(4)]) == null) {
						created++;
					}
				}
				case 2, 3 -> {
					if (!open.isEmpty()) {
						Listing target = open.get(rng.nextInt(open.size()));
						AuctionHouse.bid(who, "x", target.id, target.minNextBid() + rng.nextInt(3) * 100);
					}
				}
				case 4 -> {
					if (!open.isEmpty()) {
						AuctionHouse.buy(who, "x", open.get(rng.nextInt(open.size())).id);
					}
				}
				case 5 -> {
					if (!open.isEmpty()) {
						AuctionHouse.cancel(who, open.get(rng.nextInt(open.size())).id);
					}
				}
				default -> {
					now += rng.nextInt(4) * HOUR + rng.nextInt(600_000);
					AuctionHouse.settleEnded();
					collect(players.get(rng.nextInt(players.size())));
				}
			}
			assertSound();
			assertItemsOnce(created);
		}
	}

	@Test
	void npcConsignmentsAreRealListingsPaidToNamedSellers() {
		AuctionHouse.packer = entry -> new Packed("npc-" + entry.id, entry.product, Category.MATERIALS, entry.quantity);
		for (int i = 0; i < 12; i++) {
			now += 10_000;
			AuctionHouse.restock();
		}
		List<Listing> npc = AuctionHouse.active().stream().filter(Listing::npc).toList();
		assertTrue(npc.size() >= 2, "a new world's house is never empty");
		Listing listing = npc.get(0);
		assertFalse(listing.auction);
		assertTrue(listing.price > 0);
		UUID buyer = player(100_000_000);
		long seller = MarketMakerService.npcAccount(listing.sellerName).balance();
		assertNull(AuctionHouse.buy(buyer, "buyer", listing.id));
		assertEquals(seller + listing.price - AuctionHouse.saleFee(listing.price), MarketMakerService.npcAccount(listing.sellerName).balance());
		assertEquals(1, AuctionHouse.claim(buyer).items.size());
		assertNull(AuctionHouse.find(listing.id));
		assertNotNull(AuctionHouse.cancel(buyer, listing.id));
		long fresh = AuctionHouse.active().stream().filter(Listing::npc).count();
		now += 40 * 86_400_000L;
		AuctionHouse.settleEnded();
		AuctionHouse.restock();
		assertTrue(AuctionHouse.active().stream().filter(Listing::npc).allMatch(l -> l.endsAt > now), "old NPC listings expire");
		assertTrue(fresh >= 1);
		assertSound();
	}
}
