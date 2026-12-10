package com.civilcraft.orders;

/**
 * One work order as it is saved. Everything shown about it is fixed when it is posted, so the menu, the sidebar and
 * the pay never have to look the template up again.
 */
public final class Order {
	public OrderKind kind;
	/** What counts: a gather group, a bestiary family, a custom item id, "goods", "copy" or a kind of catch. */
	public String target;
	/** The whole job in a few words: "Mine 24 Iron Ore". */
	public String title;
	/** A short name for the sidebar: "Iron Ore". */
	public String name;
	public int need;
	public int have;
	/** Clearing orders count only in this copy or deeper; 0 counts anywhere. */
	public int minCopy;
	public long coins;
	public String skill;
	public int xp;
	public boolean paid;

	public Order() {
	}

	Order(OrderKind kind, String target, String title, String name, int need, int minCopy, long coins, String skill, int xp) {
		this.kind = kind;
		this.target = target;
		this.title = title;
		this.name = name;
		this.need = Math.max(1, need);
		this.minCopy = minCopy;
		this.coins = coins;
		this.skill = skill;
		this.xp = xp;
	}

	public boolean done() {
		return have >= need;
	}

	public double fraction() {
		return need <= 0 ? 1 : Math.min(1, Math.max(0, have) / (double) need);
	}

	public int left() {
		return Math.max(0, need - have);
	}

	/** Adds progress, never past the need. True only for the call that finishes the order. */
	public boolean add(int amount) {
		if (amount <= 0 || done()) {
			return false;
		}
		have = (int) Math.min(need, (long) have + amount);
		return done();
	}

	/** Raises progress to {@code value} if that is higher, for orders that ask for a depth. True only for the call that finishes it. */
	public boolean reach(int value) {
		if (done() || value <= have) {
			return false;
		}
		have = Math.min(need, value);
		return done();
	}

	/** Marks a finished order paid. True once only, so its pay can never go out twice. */
	public boolean claim() {
		if (!done() || paid) {
			return false;
		}
		paid = true;
		return true;
	}

	/** Whether a kill in {@code copy} (0 outside the copies) counts for this order. */
	public boolean countsIn(int copy) {
		return minCopy <= 0 || copy >= minCopy;
	}
}
