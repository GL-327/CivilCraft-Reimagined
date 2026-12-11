package com.civilcraft.economy;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Player balances in whole coins: a purse that is carried (and at highest risk on death),
 * a normal bank account (half death tax up to its tier cap) and a locked savings vault (0% death tax, 6-hour lock).
 * Coins are only created by {@link #give} / {@link #giveSavings} with a source reason and only destroyed by
 * {@link #take} / {@link #takeBank} with a sink reason; every other call moves existing coins and the total never changes.
 */
public final class Coins {
	@FunctionalInterface
	public interface EarnedListener {
		void earned(UUID player, long amount, Reason reason);
	}

	static class Account {
		long purse;
		long bank;
		long savings;
	}

	static class State {
		Map<UUID, Account> players = new HashMap<>();
	}

	/** Keeps the sum of all accounts far from overflowing a long. */
	public static final long MAX_BALANCE = 10_000_000_000_000L;

	private static final JsonStore<State> STORE = JsonStore.open("coins.json", State.class, State::new);
	private static volatile EarnedListener earnedListener;

	private Coins() {
	}

	public static void setEarnedListener(EarnedListener listener) {
		earnedListener = listener;
	}

	public static boolean exists(UUID player) {
		return STORE.get().players.containsKey(player);
	}

	/** Opens the account with the starting purse the first time a player is seen. */
	public static void ensure(UUID player) {
		if (!exists(player)) {
			account(player);
		}
	}

	public static long purse(UUID player) {
		Account account = STORE.get().players.get(player);
		return account == null ? 0 : account.purse;
	}

	public static long bank(UUID player) {
		Account account = STORE.get().players.get(player);
		return account == null ? 0 : account.bank;
	}

	public static long savings(UUID player) {
		Account account = STORE.get().players.get(player);
		return account == null ? 0 : account.savings;
	}

	public static long total(UUID player) {
		return purse(player) + bank(player) + savings(player);
	}

	/** False and no change if the purse holds less than {@code amount}. */
	public static boolean take(UUID player, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.SINK);
		if (!debit(player, amount)) {
			return false;
		}
		record(player.toString(), Ledger.WORLD, amount, reason, note);
		return true;
	}

	/** Deducts coins directly from the normal bank account (death tax or direct loan repayment). */
	public static boolean takeBank(UUID player, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.SINK);
		Account account = STORE.get().players.get(player);
		if (account == null) {
			account = account(player);
		}
		if (account.bank < amount) {
			return false;
		}
		account.bank -= amount;
		STORE.markDirty();
		record(player.toString(), Ledger.WORLD, amount, reason, note);
		return true;
	}

	public static void give(UUID player, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.SOURCE);
		if (!credit(player, amount)) {
			throw new IllegalArgumentException("Purse would pass the limit of " + MAX_BALANCE);
		}
		record(Ledger.WORLD, player.toString(), amount, reason, note);
		EarnedListener listener = earnedListener;
		if (amount > 0 && listener != null) {
			listener.earned(player, amount, reason);
		}
	}

	/** Credits newly created coins (such as Locked Savings interest) directly into the locked savings account. */
	public static boolean giveSavings(UUID player, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.SOURCE);
		Account account = account(player);
		if (account.savings > MAX_BALANCE - amount) {
			return false;
		}
		account.savings += amount;
		STORE.markDirty();
		record(Ledger.WORLD, player.toString(), amount, reason, note);
		return true;
	}

	/** False and no change if the payer is short or the receiver's purse would pass the limit. */
	public static boolean transfer(UUID from, UUID to, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.TRANSFER);
		if (!debit(from, amount)) {
			return false;
		}
		if (!credit(to, amount)) {
			credit(from, amount);
			return false;
		}
		record(from.toString(), to.toString(), amount, reason, note);
		return true;
	}

	/** Purse to bank. */
	public static boolean deposit(UUID player, long amount) {
		return move(player, amount, true);
	}

	/** Bank to purse. */
	public static boolean withdraw(UUID player, long amount) {
		return move(player, amount, false);
	}

	/** Purse to locked savings. */
	public static boolean depositSavings(UUID player, long amount) {
		Ledger.checkAmount(amount);
		Account account = account(player);
		if (account.purse < amount || account.savings > MAX_BALANCE - amount) {
			return false;
		}
		account.purse -= amount;
		account.savings += amount;
		STORE.markDirty();
		if (amount > 0) {
			String id = player.toString();
			Ledger.record(id, id, amount, Reason.OTHER, "savings deposit");
		}
		return true;
	}

	/** Normal bank to locked savings. */
	public static boolean bankToSavings(UUID player, long amount) {
		Ledger.checkAmount(amount);
		Account account = account(player);
		if (account.bank < amount || account.savings > MAX_BALANCE - amount) {
			return false;
		}
		account.bank -= amount;
		account.savings += amount;
		STORE.markDirty();
		if (amount > 0) {
			String id = player.toString();
			Ledger.record(id, id, amount, Reason.OTHER, "bank to savings");
		}
		return true;
	}

	/** Locked savings to purse. */
	public static boolean withdrawSavings(UUID player, long amount) {
		Ledger.checkAmount(amount);
		Account account = account(player);
		if (account.savings < amount || account.purse > MAX_BALANCE - amount) {
			return false;
		}
		account.savings -= amount;
		account.purse += amount;
		STORE.markDirty();
		if (amount > 0) {
			String id = player.toString();
			Ledger.record(id, id, amount, Reason.OTHER, "savings withdraw");
		}
		return true;
	}

	/** Locked savings to normal bank. */
	public static boolean savingsToBank(UUID player, long amount) {
		Ledger.checkAmount(amount);
		Account account = account(player);
		if (account.savings < amount || account.bank > MAX_BALANCE - amount) {
			return false;
		}
		account.savings -= amount;
		account.bank += amount;
		STORE.markDirty();
		if (amount > 0) {
			String id = player.toString();
			Ledger.record(id, id, amount, Reason.OTHER, "savings to bank");
		}
		return true;
	}

	/** Moves coins between a purse and a treasury without recording; {@link Treasury} does that. */
	static boolean debit(UUID player, long amount) {
		Account account = STORE.get().players.get(player);
		if (account == null) {
			account = account(player);
		}
		if (account.purse < amount) {
			return false;
		}
		account.purse -= amount;
		STORE.markDirty();
		return true;
	}

	static boolean credit(UUID player, long amount) {
		Account account = account(player);
		if (account.purse > MAX_BALANCE - amount) {
			return false;
		}
		account.purse += amount;
		STORE.markDirty();
		return true;
	}

	/** Every coin held by players; the money supply is this plus the treasuries. */
	static long sum() {
		long sum = 0;
		for (Account account : STORE.get().players.values()) {
			sum += account.purse + account.bank + account.savings;
		}
		return sum;
	}

	static Map<UUID, Long> totals() {
		Map<UUID, Long> totals = new HashMap<>();
		STORE.get().players.forEach((id, account) -> totals.put(id, account.purse + account.bank + account.savings));
		return totals;
	}

	private static boolean move(UUID player, long amount, boolean toBank) {
		Ledger.checkAmount(amount);
		Account account = account(player);
		long source = toBank ? account.purse : account.bank;
		long target = toBank ? account.bank : account.purse;
		if (source < amount || target > MAX_BALANCE - amount) {
			return false;
		}
		account.purse += toBank ? -amount : amount;
		account.bank += toBank ? amount : -amount;
		STORE.markDirty();
		if (amount > 0) {
			String id = player.toString();
			Ledger.record(id, id, amount, Reason.OTHER, toBank ? "deposit" : "withdraw");
		}
		return true;
	}

	private static void record(String from, String to, long amount, Reason reason, String note) {
		if (amount > 0) {
			Ledger.record(from, to, amount, reason, note);
		}
	}

	private static Account account(UUID player) {
		Account account = STORE.get().players.get(player);
		if (account == null) {
			account = new Account();
			STORE.get().players.put(player, account);
			STORE.markDirty();
			long start = Math.min(Config.get().startingPurse, MAX_BALANCE);
			if (start > 0) {
				account.purse = start;
				Ledger.record(Ledger.WORLD, player.toString(), start, Reason.STARTING_PURSE, "starting purse");
			}
		}
		return account;
	}
}
