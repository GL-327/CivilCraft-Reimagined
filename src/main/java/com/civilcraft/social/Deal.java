package com.civilcraft.social;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * One hand-over between two people, with no game attached: two sides that each hold goods and an amount of coins.
 *
 * <p>Goods live only in the deal's own containers from the moment they are offered until they are swapped or handed back.
 * Every move takes a whole stack out of one container and puts it into another, and whatever does not fit goes back where it
 * came from, so the count of every item is the same before and after. The cursor is never part of it.
 *
 * <p>Any change unsigns both sides and stops a countdown. Once both have signed a countdown runs, and only when it reaches
 * zero may {@link #swap} run. The swap checks coins and room on both sides first and refuses rather than leave anything
 * behind. Then it moves everything in one call.
 */
public final class Deal {
	public enum State {
		OPEN, COUNTDOWN, DONE, CANCELLED
	}

	/** Why a sign or a swap did not go through. {@code side} is the side it is about, or -1. */
	public enum Problem {
		NOT_OPEN, TOO_SOON, EMPTY, SHORT, NO_ROOM, COINS_FAILED, NOT_READY
	}

	/** What happened to a sign or a swap: null problem means it went through. {@code overflow} is per receiving side. */
	public record Result(@Nullable Problem problem, int side, List<List<ItemStack>> overflow) {
		static Result ok() {
			return new Result(null, -1, List.of(List.of(), List.of()));
		}

		static Result fail(Problem problem, int side) {
			return new Result(problem, side, List.of(List.of(), List.of()));
		}

		public boolean done() {
			return problem == null;
		}
	}

	/** Where coins come from. The game uses the purses; tests use a map. */
	public interface Purse {
		long balance(UUID player);

		boolean transfer(UUID from, UUID to, long amount, String note);
	}

	public static final int SLOTS = 12;
	public static final int COUNTDOWN_TICKS = 60;
	/** Signing waits this long after the last change, so nothing can be swapped in a moment before someone signs. */
	public static final int SETTLE_TICKS = 10;
	public static final long MAX_COINS = 10_000_000_000_000L;

	private static final class Side {
		final UUID id;
		final SimpleContainer goods = new SimpleContainer(SLOTS);
		long coins;
		boolean signed;

		Side(UUID id) {
			this.id = id;
		}
	}

	private final int id;
	private final Side[] sides;
	private State state = State.OPEN;
	private int countdown;
	private long version;
	private long lastChange = Long.MIN_VALUE / 2;

	public Deal(int id, UUID a, UUID b) {
		if (a.equals(b)) {
			throw new IllegalArgumentException("A deal needs two people");
		}
		this.id = id;
		this.sides = new Side[] {new Side(a), new Side(b)};
	}

	public int id() {
		return id;
	}

	public UUID player(int side) {
		return sides[side].id;
	}

	/** 0 or 1 for the two people in it, -1 for anyone else. */
	public int sideOf(UUID player) {
		return sides[0].id.equals(player) ? 0 : sides[1].id.equals(player) ? 1 : -1;
	}

	public State state() {
		return state;
	}

	public boolean live() {
		return state == State.OPEN || state == State.COUNTDOWN;
	}

	public long version() {
		return version;
	}

	/** Ticks left on the countdown, or 0 when none is running. */
	public int countdown() {
		return state == State.COUNTDOWN ? countdown : 0;
	}

	public boolean signed(int side) {
		return sides[side].signed;
	}

	public long coins(int side) {
		return sides[side].coins;
	}

	/** What is in a side's slot, for showing. A copy, so nothing outside can change the real one. */
	public ItemStack shown(int side, int slot) {
		return sides[side].goods.getItem(slot).copy();
	}

	/** Copies of everything a side has put in, in slot order, without empty slots. */
	public List<ItemStack> goods(int side) {
		List<ItemStack> out = new ArrayList<>();
		SimpleContainer goods = sides[side].goods;
		for (int slot = 0; slot < SLOTS; slot++) {
			if (!goods.getItem(slot).isEmpty()) {
				out.add(goods.getItem(slot).copy());
			}
		}
		return out;
	}

	public boolean isEmpty() {
		return goods(0).isEmpty() && goods(1).isEmpty() && sides[0].coins == 0 && sides[1].coins == 0;
	}

	/**
	 * Moves the whole stack in {@code slot} of {@code from} into a side's goods. What does not fit stays in that slot. Returns
	 * how many items moved.
	 */
	public int offer(int side, Container from, int slot, long now) {
		if (!live() || slot < 0 || slot >= from.getContainerSize() || from.getItem(slot).isEmpty()) {
			return 0;
		}
		ItemStack taken = from.removeItemNoUpdate(slot);
		int before = taken.getCount();
		ItemStack left = insert(sides[side].goods, 0, SLOTS, taken);
		if (!left.isEmpty()) {
			// The slot was emptied a moment ago, so the rest goes straight back where it was.
			from.setItem(slot, left);
		}
		from.setChanged();
		int moved = before - left.getCount();
		if (moved > 0) {
			changed(now);
		}
		return moved;
	}

	/** Moves a stack from a side's goods back into slots {@code first} to {@code end - 1} of {@code to}. Returns how many moved. */
	public int withdraw(int side, int goodsSlot, Container to, int first, int end, long now) {
		SimpleContainer goods = sides[side].goods;
		if (!live() || goodsSlot < 0 || goodsSlot >= SLOTS || goods.getItem(goodsSlot).isEmpty()) {
			return 0;
		}
		ItemStack taken = goods.removeItemNoUpdate(goodsSlot);
		int before = taken.getCount();
		ItemStack left = insert(to, first, end, taken);
		if (!left.isEmpty()) {
			goods.setItem(goodsSlot, left);
		}
		to.setChanged();
		int moved = before - left.getCount();
		if (moved > 0) {
			changed(now);
		}
		return moved;
	}

	/** Sets how many coins a side puts in. False when nothing changed. */
	public boolean setCoins(int side, long coins, long now) {
		long clean = Math.clamp(coins, 0, MAX_COINS);
		if (!live() || sides[side].coins == clean) {
			return false;
		}
		sides[side].coins = clean;
		changed(now);
		return true;
	}

	/** Signs for one side. When both have signed the countdown starts. */
	public Result sign(int side, long now, Purse purse) {
		if (state != State.OPEN) {
			return Result.fail(Problem.NOT_OPEN, side);
		}
		if (now - lastChange < SETTLE_TICKS) {
			return Result.fail(Problem.TOO_SOON, side);
		}
		if (isEmpty()) {
			return Result.fail(Problem.EMPTY, side);
		}
		if (purse.balance(sides[side].id) < sides[side].coins) {
			return Result.fail(Problem.SHORT, side);
		}
		sides[side].signed = true;
		if (sides[0].signed && sides[1].signed) {
			state = State.COUNTDOWN;
			countdown = COUNTDOWN_TICKS;
		}
		version++;
		return Result.ok();
	}

	/** Takes back a signature. A running countdown stops. */
	public boolean unsign(int side) {
		if (!live() || !sides[side].signed) {
			return false;
		}
		sides[side].signed = false;
		state = State.OPEN;
		countdown = 0;
		version++;
		return true;
	}

	/** One server tick. True when the countdown has just run out and the swap is due. */
	public boolean tick() {
		if (state != State.COUNTDOWN || countdown <= 0) {
			return false;
		}
		countdown--;
		return countdown == 0;
	}

	public boolean ready() {
		return state == State.COUNTDOWN && countdown == 0;
	}

	/**
	 * Swaps everything in one go: side 0's goods into {@code inventories[1]} and side 1's into {@code inventories[0]}, between
	 * slots {@code first} and {@code end - 1}, and the coins through the purse. Coins and room are checked first. If anything
	 * would not go through, nothing moves, both sides are unsigned and the result says why.
	 */
	public Result swap(Container[] inventories, int first, int end, Purse purse, String note) {
		if (!ready()) {
			return Result.fail(Problem.NOT_READY, -1);
		}
		for (int side = 0; side < 2; side++) {
			if (purse.balance(sides[side].id) < sides[side].coins) {
				return refuse(Problem.SHORT, side);
			}
		}
		for (int side = 0; side < 2; side++) {
			// Each side receives what the other put in.
			if (!fits(goods(1 - side), inventories[side], first, end)) {
				return refuse(Problem.NO_ROOM, side);
			}
		}
		long a = sides[0].coins, b = sides[1].coins;
		if (a > 0 && !purse.transfer(sides[0].id, sides[1].id, a, note)) {
			return refuse(Problem.COINS_FAILED, 0);
		}
		if (b > 0 && !purse.transfer(sides[1].id, sides[0].id, b, note)) {
			if (a > 0) {
				purse.transfer(sides[1].id, sides[0].id, a, note + " (returned)");
			}
			return refuse(Problem.COINS_FAILED, 1);
		}
		List<ItemStack> toA = moveAll(sides[1].goods, inventories[0], first, end);
		List<ItemStack> toB = moveAll(sides[0].goods, inventories[1], first, end);
		state = State.DONE;
		version++;
		return new Result(null, -1, List.of(toA, toB));
	}

	/**
	 * Ends the deal and hands a side's goods back into {@code to}. Returns what did not fit, which the caller must keep for that
	 * person. Call it once for each side.
	 */
	public List<ItemStack> handBack(int side, Container to, int first, int end) {
		if (state != State.DONE) {
			state = State.CANCELLED;
		}
		version++;
		return moveAll(sides[side].goods, to, first, end);
	}

	/** Ends the deal and empties a side's goods into a list, for when that person cannot take them right now. */
	public List<ItemStack> takeOut(int side) {
		if (state != State.DONE) {
			state = State.CANCELLED;
		}
		version++;
		List<ItemStack> out = new ArrayList<>();
		SimpleContainer goods = sides[side].goods;
		for (int slot = 0; slot < SLOTS; slot++) {
			ItemStack stack = goods.removeItemNoUpdate(slot);
			if (!stack.isEmpty()) {
				out.add(stack);
			}
		}
		return out;
	}

	private Result refuse(Problem problem, int side) {
		sides[0].signed = false;
		sides[1].signed = false;
		state = State.OPEN;
		countdown = 0;
		version++;
		return Result.fail(problem, side);
	}

	private void changed(long now) {
		sides[0].signed = false;
		sides[1].signed = false;
		if (state == State.COUNTDOWN) {
			state = State.OPEN;
		}
		countdown = 0;
		lastChange = now;
		version++;
	}

	private static List<ItemStack> moveAll(SimpleContainer from, Container to, int first, int end) {
		List<ItemStack> left = new ArrayList<>();
		for (int slot = 0; slot < from.getContainerSize(); slot++) {
			ItemStack stack = from.removeItemNoUpdate(slot);
			if (stack.isEmpty()) {
				continue;
			}
			ItemStack rest = insert(to, first, end, stack);
			if (!rest.isEmpty()) {
				left.add(rest);
			}
		}
		to.setChanged();
		return left;
	}

	/**
	 * Puts {@code stack} into slots {@code first} to {@code end - 1}: onto matching stacks first, then into empty slots. Returns
	 * what did not fit, which is {@code stack} itself made smaller, or empty.
	 */
	static ItemStack insert(Container into, int first, int end, ItemStack stack) {
		return insert(into, into, first, end, stack);
	}

	/** As above, with stack limits read from {@code limits}, so a copy of a container behaves exactly like the real one. */
	private static ItemStack insert(Container into, Container limits, int first, int end, ItemStack stack) {
		int last = Math.min(end, into.getContainerSize());
		for (int slot = Math.max(0, first); slot < last && !stack.isEmpty(); slot++) {
			ItemStack there = into.getItem(slot);
			if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
				int move = Math.min(stack.getCount(), limits.getMaxStackSize(there) - there.getCount());
				if (move > 0) {
					there.grow(move);
					stack.shrink(move);
					into.setItem(slot, there);
				}
			}
		}
		for (int slot = Math.max(0, first); slot < last && !stack.isEmpty(); slot++) {
			if (into.getItem(slot).isEmpty()) {
				into.setItem(slot, stack.split(Math.min(stack.getCount(), limits.getMaxStackSize(stack))));
			}
		}
		return stack.isEmpty() ? ItemStack.EMPTY : stack;
	}

	/** Whether every stack in {@code incoming} would fit into slots {@code first} to {@code end - 1}, tried on a copy. */
	public static boolean fits(List<ItemStack> incoming, Container into, int first, int end) {
		int from = Math.max(0, first), to = Math.min(end, into.getContainerSize());
		SimpleContainer copy = new SimpleContainer(Math.max(1, to - from));
		for (int slot = from; slot < to; slot++) {
			copy.setItem(slot - from, into.getItem(slot).copy());
		}
		for (ItemStack stack : incoming) {
			if (!insert(copy, into, 0, to - from, stack.copy()).isEmpty()) {
				return false;
			}
		}
		return true;
	}
}
