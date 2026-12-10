package com.civilcraft.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.TestItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DealTest {
	private static final int INV = 36;
	private final UUID alice = UUID.randomUUID();
	private final UUID bob = UUID.randomUUID();
	private FakePurse purse;
	private SimpleContainer aliceInv;
	private SimpleContainer bobInv;
	private Deal deal;
	private long now;

	/** Purses in a map, with an optional failure on the n-th transfer. */
	static final class FakePurse implements Deal.Purse {
		final Map<UUID, Long> coins = new HashMap<>();
		int failOn = -1;
		int transfers;

		@Override
		public long balance(UUID player) {
			return coins.getOrDefault(player, 0L);
		}

		@Override
		public boolean transfer(UUID from, UUID to, long amount, String note) {
			transfers++;
			if (transfers == failOn || balance(from) < amount) {
				return false;
			}
			coins.put(from, balance(from) - amount);
			coins.put(to, balance(to) + amount);
			return true;
		}
	}

	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void setUp() {
		purse = new FakePurse();
		purse.coins.put(alice, 1_000L);
		purse.coins.put(bob, 500L);
		aliceInv = new SimpleContainer(INV);
		bobInv = new SimpleContainer(INV);
		deal = new Deal(1, alice, bob);
		now = 100;
	}

	private void later() {
		now += Deal.SETTLE_TICKS;
	}

	private void bothSign() {
		later();
		assertTrue(deal.sign(0, now, purse).done());
		assertTrue(deal.sign(1, now, purse).done());
	}

	private void runOut() {
		for (int i = 0; i < Deal.COUNTDOWN_TICKS; i++) {
			deal.tick();
		}
		assertTrue(deal.ready());
	}

	private static int count(Container container, Item item) {
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).is(item)) {
				total += container.getItem(slot).getCount();
			}
		}
		return total;
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	// ------------------------------------------------------------------ the state machine

	@Test
	void bothSigningStartsTheCountdown() {
		aliceInv.setItem(0, new ItemStack(Items.DIAMOND, 5));
		deal.offer(0, aliceInv, 0, now);
		later();
		assertTrue(deal.sign(0, now, purse).done());
		assertEquals(Deal.State.OPEN, deal.state());
		assertTrue(deal.sign(1, now, purse).done());
		assertEquals(Deal.State.COUNTDOWN, deal.state());
		assertEquals(Deal.COUNTDOWN_TICKS, deal.countdown());
	}

	@Test
	void anyChangeUnsignsBothAndStopsTheCountdown() {
		aliceInv.setItem(0, new ItemStack(Items.DIAMOND, 5));
		aliceInv.setItem(1, new ItemStack(Items.EMERALD, 3));
		deal.offer(0, aliceInv, 0, now);
		bothSign();
		for (int i = 0; i < 30; i++) {
			deal.tick();
		}
		assertTrue(deal.countdown() > 0);
		deal.offer(0, aliceInv, 1, now);
		assertEquals(Deal.State.OPEN, deal.state());
		assertEquals(0, deal.countdown());
		assertFalse(deal.signed(0));
		assertFalse(deal.signed(1));

		bothSign();
		assertTrue(deal.setCoins(1, 200, now));
		assertEquals(Deal.State.OPEN, deal.state());
		assertFalse(deal.signed(0));
		assertFalse(deal.signed(1));

		bothSign();
		deal.withdraw(0, 0, aliceInv, 0, INV, now);
		assertEquals(Deal.State.OPEN, deal.state());
		assertFalse(deal.signed(0) || deal.signed(1));
	}

	@Test
	void signingRightAfterAChangeIsRefused() {
		aliceInv.setItem(0, new ItemStack(Items.DIAMOND, 5));
		deal.offer(0, aliceInv, 0, now);
		assertEquals(Deal.Problem.TOO_SOON, deal.sign(1, now + 2, purse).problem());
		assertTrue(deal.sign(1, now + Deal.SETTLE_TICKS, purse).done());
	}

	@Test
	void anEmptyDealCannotBeSigned() {
		assertEquals(Deal.Problem.EMPTY, deal.sign(0, now, purse).problem());
	}

	@Test
	void signingNeedsTheCoinsInThePurse() {
		deal.setCoins(1, 900, now);
		later();
		assertEquals(Deal.Problem.SHORT, deal.sign(1, now, purse).problem());
		assertTrue(deal.sign(0, now, purse).done());
	}

	@Test
	void unsigningStopsTheCountdown() {
		deal.setCoins(0, 10, now);
		bothSign();
		assertTrue(deal.unsign(1));
		assertEquals(Deal.State.OPEN, deal.state());
		assertFalse(deal.tick());
		assertFalse(deal.ready());
	}

	@Test
	void theSwapOnlyRunsOnceTheCountdownIsOver() {
		deal.setCoins(0, 10, now);
		bothSign();
		Deal.Result early = deal.swap(new Container[] {aliceInv, bobInv}, 0, INV, purse, "test");
		assertEquals(Deal.Problem.NOT_READY, early.problem());
		assertEquals(1_000L, purse.balance(alice));
	}

	// ------------------------------------------------------------------ the swap

	@Test
	void theSwapMovesEverythingAtOnce() {
		aliceInv.setItem(3, new ItemStack(Items.DIAMOND, 64));
		aliceInv.setItem(4, new ItemStack(Items.DIAMOND, 10));
		bobInv.setItem(0, new ItemStack(Items.EMERALD, 20));
		bobInv.setItem(9, new ItemStack(Items.DIAMOND, 60));
		deal.offer(0, aliceInv, 3, now);
		deal.offer(0, aliceInv, 4, now);
		deal.offer(1, bobInv, 0, now);
		deal.setCoins(0, 300, now);
		deal.setCoins(1, 50, now);
		assertEquals(0, count(aliceInv, Items.DIAMOND));
		bothSign();
		runOut();

		Deal.Result result = deal.swap(new Container[] {aliceInv, bobInv}, 0, INV, purse, "test");
		assertTrue(result.done());
		assertEquals(Deal.State.DONE, deal.state());
		assertEquals(20, count(aliceInv, Items.EMERALD));
		assertEquals(0, count(aliceInv, Items.DIAMOND));
		assertEquals(134, count(bobInv, Items.DIAMOND));
		assertEquals(0, count(bobInv, Items.EMERALD));
		assertEquals(1_000L - 300 + 50, purse.balance(alice));
		assertEquals(500L + 300 - 50, purse.balance(bob));
		assertTrue(deal.goods(0).isEmpty() && deal.goods(1).isEmpty());
		assertTrue(result.overflow().get(0).isEmpty() && result.overflow().get(1).isEmpty());
	}

	@Test
	void aFullInventoryRefusesTheSwapAndNothingMoves() {
		aliceInv.setItem(0, new ItemStack(Items.DIAMOND, 5));
		deal.offer(0, aliceInv, 0, now);
		deal.setCoins(0, 100, now);
		for (int slot = 0; slot < INV; slot++) {
			bobInv.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		bothSign();
		runOut();

		Deal.Result result = deal.swap(new Container[] {aliceInv, bobInv}, 0, INV, purse, "test");
		assertEquals(Deal.Problem.NO_ROOM, result.problem());
		assertEquals(1, result.side());
		assertEquals(Deal.State.OPEN, deal.state());
		assertFalse(deal.signed(0) || deal.signed(1));
		assertEquals(5, count(deal.goods(0), Items.DIAMOND));
		assertEquals(0, count(bobInv, Items.DIAMOND));
		assertEquals(1_000L, purse.balance(alice));
		assertEquals(500L, purse.balance(bob));
	}

	@Test
	void roomOnTopOfMatchingStacksCounts() {
		for (int slot = 0; slot < INV; slot++) {
			bobInv.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		bobInv.setItem(7, new ItemStack(Items.DIAMOND, 60));
		assertTrue(Deal.fits(List.of(new ItemStack(Items.DIAMOND, 4)), bobInv, 0, INV));
		assertFalse(Deal.fits(List.of(new ItemStack(Items.DIAMOND, 5)), bobInv, 0, INV));
		assertFalse(Deal.fits(List.of(new ItemStack(Items.DIAMOND, 4), new ItemStack(Items.EMERALD, 1)), bobInv, 0, INV));
		assertEquals(60, bobInv.getItem(7).getCount(), "checking room must not change the inventory");
	}

	@Test
	void coinsThatRanOutRefuseTheSwap() {
		deal.setCoins(1, 400, now);
		bothSign();
		runOut();
		purse.coins.put(bob, 100L);
		Deal.Result result = deal.swap(new Container[] {aliceInv, bobInv}, 0, INV, purse, "test");
		assertEquals(Deal.Problem.SHORT, result.problem());
		assertEquals(1, result.side());
		assertEquals(1_000L, purse.balance(alice));
		assertEquals(100L, purse.balance(bob));
	}

	@Test
	void aFailedSecondTransferPutsTheFirstBack() {
		deal.setCoins(0, 300, now);
		deal.setCoins(1, 200, now);
		bothSign();
		runOut();
		purse.failOn = 2;
		Deal.Result result = deal.swap(new Container[] {aliceInv, bobInv}, 0, INV, purse, "test");
		assertEquals(Deal.Problem.COINS_FAILED, result.problem());
		assertEquals(1_000L, purse.balance(alice));
		assertEquals(500L, purse.balance(bob));
	}

	// ------------------------------------------------------------------ putting in and taking out

	@Test
	void aFullHalfLeavesTheStackWhereItWas() {
		Item[] kinds = {Items.DIRT, Items.STONE, Items.SAND, Items.GRAVEL, Items.OAK_LOG, Items.BIRCH_LOG, Items.APPLE, Items.BREAD,
			Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.REDSTONE};
		for (int i = 0; i < kinds.length; i++) {
			aliceInv.setItem(i, new ItemStack(kinds[i], 1));
			assertEquals(1, deal.offer(0, aliceInv, i, now));
		}
		aliceInv.setItem(20, new ItemStack(Items.DIAMOND, 7));
		assertEquals(0, deal.offer(0, aliceInv, 20, now));
		assertEquals(7, aliceInv.getItem(20).getCount());
		assertEquals(Deal.SLOTS, deal.goods(0).size());
	}

	@Test
	void takingBackOnlyMovesWhatFits() {
		aliceInv.setItem(0, new ItemStack(Items.DIAMOND, 30));
		deal.offer(0, aliceInv, 0, now);
		for (int slot = 0; slot < INV; slot++) {
			aliceInv.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		aliceInv.setItem(5, new ItemStack(Items.DIAMOND, 54));
		assertEquals(10, deal.withdraw(0, 0, aliceInv, 0, INV, now));
		assertEquals(20, count(deal.goods(0), Items.DIAMOND));
		assertEquals(64, aliceInv.getItem(5).getCount());
	}

	// ------------------------------------------------------------------ ending early

	@Test
	void aDisconnectHandsEverythingBackAndHoldsWhatDoesNotFit() {
		aliceInv.setItem(0, new ItemStack(Items.DIAMOND, 64));
		aliceInv.setItem(1, new ItemStack(Items.DIAMOND, 64));
		bobInv.setItem(0, new ItemStack(Items.EMERALD, 12));
		deal.offer(0, aliceInv, 0, now);
		deal.offer(0, aliceInv, 1, now);
		deal.offer(1, bobInv, 0, now);
		bothSign();
		// While the goods were in the deal Alice filled her inventory up again, all but one slot.
		for (int slot = 0; slot < INV - 1; slot++) {
			aliceInv.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}

		List<ItemStack> aliceHeld = deal.handBack(0, aliceInv, 0, INV);
		List<ItemStack> bobHeld = deal.handBack(1, bobInv, 0, INV);
		assertEquals(Deal.State.CANCELLED, deal.state());
		assertEquals(64, count(aliceInv, Items.DIAMOND));
		assertEquals(64, count(aliceHeld, Items.DIAMOND), "what does not fit is handed to the caller to hold, never lost");
		assertEquals(12, count(bobInv, Items.EMERALD));
		assertTrue(bobHeld.isEmpty());
		assertTrue(deal.goods(0).isEmpty() && deal.goods(1).isEmpty());
		assertFalse(deal.live());
		assertEquals(0, deal.offer(0, aliceInv, 0, now), "a deal that ended takes nothing more");
	}

	@Test
	void aDeadOrAbsentSideHasItsGoodsTakenOutWhole() {
		bobInv.setItem(4, new ItemStack(Items.EMERALD, 33));
		deal.offer(1, bobInv, 4, now);
		List<ItemStack> held = deal.takeOut(1);
		assertEquals(33, count(held, Items.EMERALD));
		assertTrue(deal.goods(1).isEmpty());
		assertEquals(Deal.State.CANCELLED, deal.state());
		assertEquals(0, count(bobInv, Items.EMERALD));
	}

	@Test
	void theSwapAfterAnEndDoesNothing() {
		deal.setCoins(0, 5, now);
		bothSign();
		runOut();
		deal.handBack(0, aliceInv, 0, INV);
		deal.handBack(1, bobInv, 0, INV);
		assertEquals(Deal.Problem.NOT_READY, deal.swap(new Container[] {aliceInv, bobInv}, 0, INV, purse, "test").problem());
		assertEquals(1_000L, purse.balance(alice));
	}

	// ------------------------------------------------------------------ the menu's slots

	@Test
	void menuSlotsMapBothWays() {
		for (int i = 0; i < Deal.SLOTS; i++) {
			int mine = TradeMenu.goodsSlot(i, false);
			assertEquals(i, TradeMenu.goodsIndex(mine));
			assertEquals(-1, TradeMenu.goodsIndex(TradeMenu.goodsSlot(i, true)));
			assertTrue(mine % 9 <= 3 && TradeMenu.goodsSlot(i, true) % 9 >= 5);
		}
		assertEquals(9, TradeMenu.inventorySlot(54, 54));
		assertEquals(35, TradeMenu.inventorySlot(80, 54));
		assertEquals(0, TradeMenu.inventorySlot(81, 54));
		assertEquals(8, TradeMenu.inventorySlot(89, 54));
		assertEquals(-1, TradeMenu.inventorySlot(53, 54));
		assertEquals(-1, TradeMenu.inventorySlot(90, 54));
	}
}
