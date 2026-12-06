package com.civilcraft.economy;

import com.civilcraft.core.data.JsonStore;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Institutional accounts: the National Treasury plus any account a feature opens by id
 * (settlement treasuries, party funds, NPC trader pools). Same guarantees as {@link Coins}.
 */
public final class Treasury {
	static class State {
		Map<String, Long> balances = new HashMap<>();
	}

	public static final String NATIONAL = "national";

	private static final JsonStore<State> STORE = JsonStore.open("treasuries.json", State.class, State::new);

	private final String id;
	private final String ledgerId;

	private Treasury(String id) {
		this.id = id;
		this.ledgerId = "treasury:" + id;
	}

	public static Treasury national() {
		return account(NATIONAL);
	}

	/** Opens the account empty if it does not exist yet. */
	public static Treasury account(String id) {
		if (id.isBlank()) {
			throw new IllegalArgumentException("Treasury id is empty");
		}
		return new Treasury(id);
	}

	public String id() {
		return id;
	}

	public long balance() {
		return STORE.get().balances.getOrDefault(id, 0L);
	}

	/** Creates coins into the treasury; the reason must be a source. */
	public void give(long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.SOURCE);
		if (!credit(amount)) {
			throw new IllegalArgumentException("Treasury would pass the limit of " + Coins.MAX_BALANCE);
		}
		record(Ledger.WORLD, ledgerId, amount, reason, note);
	}

	/** Destroys coins from the treasury; the reason must be a sink. False and no change if it holds less. */
	public boolean take(long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.SINK);
		if (!debit(amount)) {
			return false;
		}
		record(ledgerId, Ledger.WORLD, amount, reason, note);
		return true;
	}

	/** Treasury to a player's purse. */
	public boolean payTo(UUID player, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.TRANSFER);
		if (!debit(amount)) {
			return false;
		}
		if (!Coins.credit(player, amount)) {
			credit(amount);
			return false;
		}
		record(ledgerId, player.toString(), amount, reason, note);
		return true;
	}

	/** A player's purse to the treasury. */
	public boolean collectFrom(UUID player, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.TRANSFER);
		if (!Coins.debit(player, amount)) {
			return false;
		}
		if (!credit(amount)) {
			Coins.credit(player, amount);
			return false;
		}
		record(player.toString(), ledgerId, amount, reason, note);
		return true;
	}

	public boolean transferTo(Treasury other, long amount, Reason reason, String note) {
		Ledger.checkAmount(amount);
		Ledger.checkReason(reason, Reason.Kind.TRANSFER);
		if (!debit(amount)) {
			return false;
		}
		if (!other.credit(amount)) {
			credit(amount);
			return false;
		}
		record(ledgerId, other.ledgerId, amount, reason, note);
		return true;
	}

	/** Every coin held by treasuries. */
	static long sum() {
		long sum = 0;
		for (long balance : STORE.get().balances.values()) {
			sum += balance;
		}
		return sum;
	}

	static Map<String, Long> all() {
		return new HashMap<>(STORE.get().balances);
	}

	private boolean debit(long amount) {
		long balance = balance();
		if (balance < amount) {
			return false;
		}
		STORE.get().balances.put(id, balance - amount);
		STORE.markDirty();
		return true;
	}

	private boolean credit(long amount) {
		long balance = balance();
		if (balance > Coins.MAX_BALANCE - amount) {
			return false;
		}
		STORE.get().balances.put(id, balance + amount);
		STORE.markDirty();
		return true;
	}

	private static void record(String from, String to, long amount, Reason reason, String note) {
		if (amount > 0) {
			Ledger.record(from, to, amount, reason, note);
		}
	}
}
