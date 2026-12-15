package com.civilcraft.economy.bank;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.assistant.Direction;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.skills.Skills;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Player Credit Score (300 to 850), 6-hour Locked Savings vault with credit-scaled interest starting at 0.1%,
 * and a balanced 3-slot Loan system (25%, 50% and 75% interest) with strict anti-OP caps and overdue garnishment.
 */
public final class CreditSystem {
	public static final int MIN_SCORE = 300;
	public static final int START_SCORE = 500;
	public static final int MAX_SCORE = 850;

	/** 6 real-time hours lock after any deposit into Locked Savings, and 6-hour interest compounding cycle. */
	public static final long SAVINGS_LOCK_MILLIS = 6L * 60 * 60 * 1000;
	/** Base Locked Savings interest rate per 6h cycle: 0.10%. */
	public static final double BASE_SAVINGS_RATE = 0.001;
	/** Maximum Locked Savings interest rate at 850 credit: 1.50% per 6h cycle. */
	public static final double MAX_SAVINGS_RATE = 0.015;
	/** Hard cap on a single 6h interest payout per player so wealth cannot print infinite coins. */
	public static final long MAX_CYCLE_INTEREST = 50_000;
	/** Maximum offline catch-up interest cycles paid at once. */
	static final int MAX_CATCHUP_CYCLES = 4;

	/** Up to 3 active loans at once: Slot 1 = 25%, Slot 2 = 50%, Slot 3 = 75% interest. */
	public static final int MAX_LOANS = 3;
	public static final int[] LOAN_INTEREST = {25, 50, 75};
	public static final long MIN_LOAN = 500;
	public static final long MAX_SINGLE_LOAN = 250_000;
	public static final long MAX_TOTAL_PRINCIPAL = 500_000;
	public static final long LOAN_TERM_MILLIS = 48L * 60 * 60 * 1000;
	public static final long BORROW_COOLDOWN_MILLIS = 5L * 60 * 1000;
	/** Loans must be held at least 15 minutes to earn positive repayment credit (prevents instant borrow-repay farming). */
	public static final long MIN_HOLD_FOR_CREDIT_MILLIS = 15L * 60 * 1000;
	public static final long REPAY_CREDIT_COOLDOWN_MILLIS = 30L * 60 * 1000;
	public static final long OVERDUE_STRIKE_MILLIS = 12L * 60 * 60 * 1000;
	public static final int MAX_OVERDUE_STRIKES = 4;

	/** Organic credit drivers: survival streak, coin earnings, skill levels, savings maturity. */
	static final int SURVIVAL_STEP_MINUTES = 20;
	static final int SURVIVAL_STEP_POINTS = 3;
	static final int SURVIVAL_MILESTONE_MINUTES = 180;
	static final int SURVIVAL_MILESTONE_BONUS = 10;
	static final long EARN_STEP_COINS = 5_000;
	static final int EARN_STEP_POINTS = 2;
	static final int DAILY_EARN_CREDIT_CAP = 20;
	static final long SAVINGS_CREDIT_MIN_BALANCE = 5_000;
	static final int SAVINGS_CREDIT_POINTS = 5;

	private static final Set<Reason> EARNING_REASONS = Set.of(
		Reason.MOB_KILL, Reason.SHOP_SALE, Reason.SLAYER_REWARD, Reason.CARAVAN, Reason.WORK_ORDER, Reason.TUNNEL_RUN);

	public enum Tier {
		POOR(300, "Poor", "&c"),
		FAIR(480, "Fair", "&e"),
		GOOD(580, "Good", "&a"),
		VERY_GOOD(680, "Very Good", "&b"),
		EXCELLENT(770, "Excellent", "&d");

		public final int minScore;
		public final String label;
		public final String colour;

		Tier(int minScore, String label, String colour) {
			this.minScore = minScore;
			this.label = label;
			this.colour = colour;
		}

		public static Tier of(int score) {
			Tier best = POOR;
			for (Tier tier : values()) {
				if (score >= tier.minScore) {
					best = tier;
				}
			}
			return best;
		}
	}

	public static final class Loan {
		public int slot;
		public int interestPercent;
		public long principal;
		public long totalOwed;
		public long remaining;
		public long takenAt;
		public long dueAt;
		public int utilizationDip;
		public int overdueStrikes;

		public boolean overdue(long now) {
			return now > dueAt;
		}
	}

	public static final class Profile {
		public int score = START_SCORE;
		public long savingsUnlockAt;
		public long lastSavingsInterestAt;
		public long totalInterestEarned;
		public List<Loan> loans = new ArrayList<>();
		public long lastBorrowAt;
		public long lastRepayCreditAt;
		public int loansRepaidOnTime;
		public int loansDefaulted;
		public int survivalMinutes;
		public int bestSurvivalMinutes;
		public int deaths;
		public long earnProgressCoins;
		public long earnCreditDay;
		public int earnCreditToday;
		public String lastChangeNote = "Starting profile";
	}

	static final class State {
		Map<UUID, Profile> players = new HashMap<>();
	}

	public record ActionResult(boolean ok, String message, long amount) {
		static ActionResult fail(String message) {
			return new ActionResult(false, message, 0);
		}

		static ActionResult ok(String message, long amount) {
			return new ActionResult(true, message, amount);
		}
	}

	private static final JsonStore<State> STORE = JsonStore.open("credit.json", State.class, State::new);
	static LongSupplier clock = System::currentTimeMillis;

	private CreditSystem() {
	}

	public static void init() {
		Coins.setEarnedListener(CreditSystem::onCoinsEarned);
		Skills.LEVEL_UP.register((player, skill, from, to) -> {
			int levels = Math.max(1, to - from);
			int points = 0;
			for (int lvl = from + 1; lvl <= to; lvl++) {
				points += (lvl % 10 == 0) ? 8 : 4;
			}
			adjustAndNotify(player, points, "levelled " + skill.displayName + " to " + to + " (+" + levels + ")");
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Tasks.every(1200, () -> minuteTick(server)));
	}

	public static Profile profile(UUID player) {
		return STORE.get().players.computeIfAbsent(player, id -> {
			STORE.markDirty();
			return new Profile();
		});
	}

	public static int score(UUID player) {
		return profile(player).score;
	}

	public static Tier tier(UUID player) {
		return Tier.of(score(player));
	}

	/**
	 * Locked Savings interest rate per 6-hour cycle based on Credit Score.
	 * Starts at 0.10% (<= 500) and scales smoothly up to 1.50% at 850 credit.
	 */
	public static double savingsRate(int score) {
		if (score <= START_SCORE) {
			return BASE_SAVINGS_RATE;
		}
		double t = Math.clamp((score - START_SCORE) / (double) (MAX_SCORE - START_SCORE), 0.0, 1.0);
		return BASE_SAVINGS_RATE + (MAX_SAVINGS_RATE - BASE_SAVINGS_RATE) * Math.pow(t, 1.25);
	}

	public static String formatRate(double fraction) {
		return String.format(Locale.ROOT, "%.2f%%", fraction * 100.0);
	}

	/** Effective Normal Bank Account deposit cap: tier cap scaled modestly by credit score (0.85x to 1.25x). */
	public static long normalCap(UUID player, BankTier tier) {
		int s = score(player);
		double mult = s < START_SCORE
			? 0.85 + 0.15 * ((s - MIN_SCORE) / (double) (START_SCORE - MIN_SCORE))
			: 1.00 + 0.25 * ((s - START_SCORE) / (double) (MAX_SCORE - START_SCORE));
		return Math.max(10_000L, Math.round(tier.depositCap * mult));
	}

	/** Hard cap on Locked Savings balance so credit-scaled interest stays meaningful without breaking the economy. */
	public static long savingsCap(UUID player, BankTier tier) {
		long base = Math.min(tier.depositCap * 2L, 50_000_000L);
		return Math.max(250_000L, base);
	}

	/** Remaining milliseconds before this player's Locked Savings can be withdrawn, or 0 if unlocked. */
	public static long lockRemainingMillis(UUID player, long now) {
		Profile p = profile(player);
		return Math.max(0L, p.savingsUnlockAt - now);
	}

	public static long lockRemainingMillis(UUID player) {
		return lockRemainingMillis(player, clock.getAsLong());
	}

	/** Maximum principal for a single loan, bounded by Credit Score and File Level (anti-OP ceiling: 250,000). */
	public static long maxLoanPrincipal(int score, int fileLevel) {
		int lvl = Math.max(1, fileLevel);
		long levelBase = 10_000L + Math.min(lvl, 60) * 2_000L;
		double creditMult;
		if (score < 420) {
			creditMult = 0.35;
		} else if (score < START_SCORE) {
			creditMult = 0.75 + 0.25 * ((score - 420) / (double) (START_SCORE - 420));
		} else {
			creditMult = 1.00 + 1.00 * ((score - START_SCORE) / (double) (MAX_SCORE - START_SCORE));
		}
		long raw = Math.round(levelBase * creditMult);
		return Math.clamp(raw, 5_000L, MAX_SINGLE_LOAN);
	}

	/** Combined active principal limit across all 3 loan slots (anti-OP ceiling: 500,000). */
	public static long maxTotalPrincipal(int score, int fileLevel) {
		return Math.min(MAX_TOTAL_PRINCIPAL, maxLoanPrincipal(score, fileLevel) * 2L);
	}

	public static long activePrincipal(UUID player) {
		long sum = 0;
		for (Loan loan : profile(player).loans) {
			sum += loan.principal;
		}
		return sum;
	}

	public static long totalDebt(UUID player) {
		long sum = 0;
		for (Loan loan : profile(player).loans) {
			sum += loan.remaining;
		}
		return sum;
	}

	public static boolean hasOverdueLoan(UUID player, long now) {
		for (Loan loan : profile(player).loans) {
			if (loan.overdue(now)) {
				return true;
			}
		}
		return false;
	}

	/** Lowest unused loan slot (1, 2 or 3), or -1 if all 3 slots are active. */
	public static int nextFreeSlot(UUID player) {
		Profile p = profile(player);
		for (int slot = 1; slot <= MAX_LOANS; slot++) {
			int check = slot;
			if (p.loans.stream().noneMatch(l -> l.slot == check)) {
				return slot;
			}
		}
		return -1;
	}

	/** Interest percent for the next loan slot (25%, 50% or 75%), or -1 if full. */
	public static int nextLoanInterest(UUID player) {
		int slot = nextFreeSlot(player);
		return slot < 1 ? -1 : LOAN_INTEREST[slot - 1];
	}

	/** Deposits coins into Locked Savings (from purse or Normal Bank) and starts/resets the 6-hour lock. */
	public static ActionResult depositSavings(UUID player, long amount, boolean fromBank) {
		return depositSavings(player, amount, fromBank, clock.getAsLong());
	}

	public static ActionResult depositSavings(UUID player, long amount, boolean fromBank, long now) {
		if (amount <= 0) {
			return ActionResult.fail("Enter an amount greater than 0.");
		}
		long cap = savingsCap(player, Bank.tier(player));
		long current = Coins.savings(player);
		long room = Math.max(0L, cap - current);
		if (room <= 0) {
			return ActionResult.fail("Your Locked Savings vault is full (" + Txt.num(cap) + " cap).");
		}
		long available = fromBank ? Coins.bank(player) : Coins.purse(player);
		long moved = Math.min(Math.min(amount, available), room);
		if (moved <= 0) {
			return ActionResult.fail(fromBank ? "Your Normal Bank holds less than that." : "Your purse holds less than that.");
		}
		boolean ok = fromBank ? Coins.bankToSavings(player, moved) : Coins.depositSavings(player, moved);
		if (!ok) {
			return ActionResult.fail("Could not transfer coins into Locked Savings.");
		}
		Profile p = profile(player);
		p.savingsUnlockAt = now + SAVINGS_LOCK_MILLIS;
		if (p.lastSavingsInterestAt == 0 || current == 0) {
			p.lastSavingsInterestAt = now;
		}
		STORE.markDirty();
		return ActionResult.ok("Deposited &6" + Txt.num(moved) + " &ainto Locked Savings (locked for 6h, 0% death tax, "
			+ formatRate(savingsRate(p.score)) + " interest/6h).", moved);
	}

	/** Withdraws coins from Locked Savings once the 6-hour lock has elapsed. */
	public static ActionResult withdrawSavings(UUID player, long amount, boolean toBank) {
		return withdrawSavings(player, amount, toBank, clock.getAsLong());
	}

	public static ActionResult withdrawSavings(UUID player, long amount, boolean toBank, long now) {
		if (amount <= 0) {
			return ActionResult.fail("Enter an amount greater than 0.");
		}
		long lockLeft = lockRemainingMillis(player, now);
		if (lockLeft > 0) {
			return ActionResult.fail("Locked Savings cannot be accessed for another " + formatDuration(lockLeft) + ".");
		}
		long available = Coins.savings(player);
		long moved = Math.min(amount, available);
		if (moved <= 0) {
			return ActionResult.fail("Your Locked Savings vault is empty.");
		}
		if (toBank) {
			long room = Math.max(0L, normalCap(player, Bank.tier(player)) - Coins.bank(player));
			moved = Math.min(moved, room);
			if (moved <= 0) {
				return ActionResult.fail("Your Normal Bank account is at its deposit limit.");
			}
		}
		boolean ok = toBank ? Coins.savingsToBank(player, moved) : Coins.withdrawSavings(player, moved);
		if (!ok) {
			return ActionResult.fail("Could not withdraw from Locked Savings.");
		}
		if (Coins.savings(player) == 0) {
			Profile p = profile(player);
			p.lastSavingsInterestAt = 0;
			p.savingsUnlockAt = 0;
			STORE.markDirty();
		}
		return ActionResult.ok("Withdrew &6" + Txt.num(moved) + " &afrom Locked Savings to your "
			+ (toBank ? "Normal Bank." : "purse."), moved);
	}

	/** Takes out a loan in the lowest open slot (1 = 25%, 2 = 50%, 3 = 75%) within credit/level limits. */
	public static ActionResult takeLoan(UUID player, int fileLevel, long principal) {
		return takeLoan(player, fileLevel, principal, clock.getAsLong());
	}

	public static ActionResult takeLoan(UUID player, int fileLevel, long principal, long now) {
		Profile p = profile(player);
		int slot = nextFreeSlot(player);
		if (slot < 1) {
			return ActionResult.fail("You already hold all " + MAX_LOANS + " active loans. Repay one before borrowing more.");
		}
		if (hasOverdueLoan(player, now)) {
			return ActionResult.fail("You have an overdue loan! Repay it before taking out another.");
		}
		if (p.lastBorrowAt > 0 && now - p.lastBorrowAt < BORROW_COOLDOWN_MILLIS) {
			long wait = BORROW_COOLDOWN_MILLIS - (now - p.lastBorrowAt);
			return ActionResult.fail("Wait " + formatDuration(wait) + " before taking another loan.");
		}
		if (slot == 2 && p.score < 420) {
			return ActionResult.fail("A 2nd concurrent loan requires at least 420 Credit Score.");
		}
		if (slot == 3 && p.score < 460) {
			return ActionResult.fail("A 3rd concurrent loan requires at least 460 Credit Score.");
		}
		long maxSingle = maxLoanPrincipal(p.score, fileLevel);
		long maxTotal = maxTotalPrincipal(p.score, fileLevel);
		long roomTotal = Math.max(0L, maxTotal - activePrincipal(player));
		long allowed = Math.min(maxSingle, roomTotal);
		if (principal < MIN_LOAN) {
			return ActionResult.fail("Minimum loan amount is " + Txt.num(MIN_LOAN) + " coins.");
		}
		if (principal > allowed) {
			return ActionResult.fail("Your current limit for Loan #" + slot + " is " + Txt.num(allowed)
				+ " coins (scales with Credit Score & File Level).");
		}
		int rate = LOAN_INTEREST[slot - 1];
		long interest = principal * rate / 100L;
		long totalOwed = principal + interest;

		Coins.give(player, principal, Reason.LOAN_DISBURSE, "loan #" + slot + " (" + rate + "% interest)");
		Loan loan = new Loan();
		loan.slot = slot;
		loan.interestPercent = rate;
		loan.principal = principal;
		loan.totalOwed = totalOwed;
		loan.remaining = totalOwed;
		loan.takenAt = now;
		loan.dueAt = now + LOAN_TERM_MILLIS;

		// Credit utilization dip scales with loan size and slot tier (restored + rewarded when repaid on time).
		double util = Math.min(1.0, principal / (double) Math.max(1L, maxSingle));
		int dip = (int) Math.round(4 + util * 18 + (slot - 1) * 5);
		loan.utilizationDip = dip;

		p.loans.add(loan);
		p.loans.sort(Comparator.comparingInt(l -> l.slot));
		p.lastBorrowAt = now;
		adjust(player, -dip, "took Loan #" + slot + " (" + Txt.num(principal) + " at " + rate + "%)");
		STORE.markDirty();
		return ActionResult.ok("Borrowed &6" + Txt.num(principal) + " &aat &c" + rate + "% interest &7(Loan #" + slot
			+ ", repay &6" + Txt.num(totalOwed) + " &7within 48h). Credit Score &c-" + dip + "&7.", principal);
	}

	/** Repays part or all of an active loan from purse or Normal Bank. */
	public static ActionResult repayLoan(UUID player, int slot, long amount, boolean fromBank) {
		return repayLoan(player, slot, amount, fromBank, clock.getAsLong());
	}

	public static ActionResult repayLoan(UUID player, int slot, long amount, boolean fromBank, long now) {
		if (amount <= 0) {
			return ActionResult.fail("Enter a repayment amount greater than 0.");
		}
		Profile p = profile(player);
		Loan loan = findLoan(p, slot);
		if (loan == null) {
			return ActionResult.fail("You do not have an active loan in Slot #" + slot + ".");
		}
		long available = fromBank ? Coins.bank(player) : Coins.purse(player);
		long pay = Math.min(Math.min(amount, loan.remaining), available);
		if (pay <= 0) {
			return ActionResult.fail(fromBank ? "Your Normal Bank holds no coins to pay with." : "Your purse holds no coins to pay with.");
		}
		String memo = "repay loan #" + slot;
		boolean ok = fromBank
			? Coins.takeBank(player, pay, Reason.LOAN_REPAY, memo)
			: Coins.take(player, pay, Reason.LOAN_REPAY, memo);
		if (!ok) {
			return ActionResult.fail("Payment failed. Check your balance.");
		}
		loan.remaining -= pay;
		if (loan.remaining > 0) {
			STORE.markDirty();
			return ActionResult.ok("Paid &6" + Txt.num(pay) + " &atoward Loan #" + slot + " (&6" + Txt.num(loan.remaining) + " &7remaining).", pay);
		}
		// Fully repaid!
		p.loans.remove(loan);
		boolean onTime = !loan.overdue(now);
		int creditGain;
		if (onTime) {
			p.loansRepaidOnTime++;
			boolean heldLongEnough = (now - loan.takenAt) >= MIN_HOLD_FOR_CREDIT_MILLIS;
			boolean offCooldown = p.lastRepayCreditAt == 0 || (now - p.lastRepayCreditAt) >= REPAY_CREDIT_COOLDOWN_MILLIS;
			if (heldLongEnough && offCooldown && loan.principal >= MIN_LOAN) {
				// Restore initial utilization dip plus a size-scaled positive bonus (capped so loans can't be farmed).
				int bonus = (int) Math.min(35, Math.round(6 + Math.log10(Math.max(100, loan.principal)) * 5.0 + (loan.slot - 1) * 3));
				creditGain = Math.min(55, loan.utilizationDip + bonus);
				p.lastRepayCreditAt = now;
			} else {
				// Repaid immediately (< 15m) or on cooldown: restores the borrowing dip only (zero net farming).
				creditGain = loan.utilizationDip;
			}
			adjust(player, creditGain, "repaid Loan #" + slot + " (" + Txt.num(loan.principal) + ") on time");
		} else {
			creditGain = 6;
			adjust(player, creditGain, "cleared overdue Loan #" + slot);
		}
		STORE.markDirty();
		return ActionResult.ok("Loan #" + slot + " fully repaid! &7(Paid &6" + Txt.num(pay) + "&7, Credit Score &a+" + creditGain + "&7).", pay);
	}

	/** Processes one savings interest catch-up for a single player (purely testable with custom {@code now}). */
	public static long settleSavingsInterest(UUID player, long now) {
		long balance = Coins.savings(player);
		if (balance <= 0) {
			return 0;
		}
		Profile p = profile(player);
		if (p.lastSavingsInterestAt == 0) {
			p.lastSavingsInterestAt = now;
			STORE.markDirty();
			return 0;
		}
		long elapsed = now - p.lastSavingsInterestAt;
		int cycles = (int) Math.min(MAX_CATCHUP_CYCLES, elapsed / SAVINGS_LOCK_MILLIS);
		if (cycles <= 0) {
			return 0;
		}
		double rate = savingsRate(p.score);
		long totalEarned = 0;
		long running = balance;
		for (int i = 0; i < cycles; i++) {
			long gain = Math.min(MAX_CYCLE_INTEREST, (long) Math.floor(running * rate));
			if (gain > 0) {
				totalEarned += gain;
				running += gain;
			}
		}
		p.lastSavingsInterestAt += (long) cycles * SAVINGS_LOCK_MILLIS;
		if (totalEarned > 0 && Coins.giveSavings(player, totalEarned, Reason.SAVINGS_INTEREST, "locked savings interest")) {
			p.totalInterestEarned += totalEarned;
		} else {
			totalEarned = 0;
		}
		if (balance >= SAVINGS_CREDIT_MIN_BALANCE) {
			adjust(player, SAVINGS_CREDIT_POINTS, "held Locked Savings through maturity");
		}
		STORE.markDirty();
		return totalEarned;
	}

	/** Applies overdue penalties & gentle garnishment for one player; returns total coins garnished. */
	public static long processOverdue(UUID player, long now) {
		Profile p = profile(player);
		if (p.loans.isEmpty()) {
			return 0;
		}
		long garnishedTotal = 0;
		boolean changed = false;
		Iterator<Loan> it = p.loans.iterator();
		while (it.hasNext()) {
			Loan loan = it.next();
			if (!loan.overdue(now)) {
				continue;
			}
			long past = now - loan.dueAt;
			int dueStrikes = (int) Math.min(MAX_OVERDUE_STRIKES, 1 + past / OVERDUE_STRIKE_MILLIS);
			if (dueStrikes > loan.overdueStrikes) {
				int newStrikes = dueStrikes - loan.overdueStrikes;
				loan.overdueStrikes = dueStrikes;
				if (dueStrikes == 1) {
					p.loansDefaulted++;
				}
				adjust(player, -25 * newStrikes, "overdue Loan #" + loan.slot);
				// Garnish up to 20% of purse + normal bank toward the overdue balance.
				long purseCut = Math.min(loan.remaining, Coins.purse(player) / 5);
				if (purseCut > 0 && Coins.take(player, purseCut, Reason.LOAN_REPAY, "overdue loan #" + loan.slot + " garnishment")) {
					loan.remaining -= purseCut;
					garnishedTotal += purseCut;
				}
				long bankCut = Math.min(loan.remaining, Coins.bank(player) / 5);
				if (bankCut > 0 && Coins.takeBank(player, bankCut, Reason.LOAN_REPAY, "overdue loan #" + loan.slot + " garnishment")) {
					loan.remaining -= bankCut;
					garnishedTotal += bankCut;
				}
				if (loan.remaining <= 0) {
					it.remove();
				}
				changed = true;
			}
		}
		if (changed) {
			STORE.markDirty();
		}
		return garnishedTotal;
	}

	/** Directly adjusts a player's credit score within [300, 850] and records the reason. Returns the new score. */
	public static int adjust(UUID player, int delta, String reason) {
		Profile p = profile(player);
		int before = p.score;
		p.score = Math.clamp(before + delta, MIN_SCORE, MAX_SCORE);
		if (p.score != before) {
			p.lastChangeNote = (delta > 0 ? "+" : "") + (p.score - before) + " (" + reason + ")";
			STORE.markDirty();
		}
		return p.score;
	}

	private static void adjustAndNotify(ServerPlayer player, int delta, String reason) {
		Tier before = tier(player.getUUID());
		int oldScore = score(player.getUUID());
		int next = adjust(player.getUUID(), delta, reason);
		if (next == oldScore) {
			return;
		}
		Tier after = Tier.of(next);
		if (after.ordinal() > before.ordinal()) {
			Txt.send(player, "&bCredit Tier Up! &7Your Credit Score reached " + after.colour + after.label + " &f(" + next + ")"
				+ " &7: better Locked Savings interest (&a" + formatRate(savingsRate(next)) + "&7) and higher bank limits!");
			Assistant.say(player, "Look at your Credit Score! You just hit " + after.label + " tier. Your Locked Savings interest rate went up too!",
				Direction.of("happy", "cheer", "hop", null, null));
		}
	}

	/**
	 * What a reatomisation costs a credit score. MFLUX pays to build the body again and files the cost against the player.
	 * A death at another player's hands costs nothing here, so nobody can grind a rival's score down.
	 */
	public static final int DEATH_POINTS = 10;

	/** Takes the cost of a reatomisation off the score and returns how many points went, which is less near the floor. */
	static int reatomised(UUID player, boolean byPlayer) {
		if (byPlayer) {
			return 0;
		}
		int before = score(player);
		return before - adjust(player, -DEATH_POINTS, "reatomisation");
	}

	/** Called when a player dies outside the Capitol safe zone. {@code byPlayer} is a death at another player's hands. */
	public static void onDeath(ServerPlayer victim, long purseLost, boolean byPlayer) {
		UUID id = victim.getUUID();
		Profile p = profile(id);
		p.deaths++;
		p.survivalMinutes = 0;
		if (hasOverdueLoan(id, clock.getAsLong())) {
			adjust(id, -5, "died with overdue debt");
		}
		int lost = reatomised(id, byPlayer);
		if (lost > 0) {
			Tier tier = tier(id);
			Txt.send(victim, "&cCredit -" + lost + " &7MFLUX files the cost of rebuilding you against your credit. Now "
				+ tier.colour + score(id) + " &7" + tier.label + ".");
		}
		STORE.markDirty();
		if (purseLost >= 2_000) {
			Tasks.later(160, () -> {
				if (!victim.isRemoved()) {
					Assistant.say(victim, "Ouch, that death tax took a bite out of your purse! Stash spare coins in /bank (half the tax) or Locked Savings (zero death tax) before heading out.",
						Direction.of("worried", "cheek", null, null, null));
				}
			});
		}
	}

	/** Called automatically by {@link Coins#give} for gameplay coin-earning events. */
	static void onCoinsEarned(UUID player, long amount, Reason reason) {
		if (!EARNING_REASONS.contains(reason) || amount <= 0) {
			return;
		}
		Profile p = profile(player);
		long today = LocalDate.now().toEpochDay();
		if (p.earnCreditDay != today) {
			p.earnCreditDay = today;
			p.earnCreditToday = 0;
		}
		if (p.earnCreditToday >= DAILY_EARN_CREDIT_CAP) {
			return;
		}
		p.earnProgressCoins += amount;
		int steps = (int) (p.earnProgressCoins / EARN_STEP_COINS);
		if (steps > 0) {
			p.earnProgressCoins %= EARN_STEP_COINS;
			int grant = Math.min(steps * EARN_STEP_POINTS, DAILY_EARN_CREDIT_CAP - p.earnCreditToday);
			if (grant > 0) {
				p.earnCreditToday += grant;
				adjust(player, grant, "steady coin earnings");
			}
		}
		STORE.markDirty();
	}

	/** Periodic 1-minute tick: tracks deathless survival streaks, settles 6h savings interest and processes overdue loans. */
	private static void minuteTick(MinecraftServer server) {
		long now = clock.getAsLong();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();
			Profile p = profile(id);
			if (player.isAlive() && !player.isSpectator()) {
				p.survivalMinutes++;
				if (p.survivalMinutes > p.bestSurvivalMinutes) {
					p.bestSurvivalMinutes = p.survivalMinutes;
				}
				if (p.survivalMinutes % SURVIVAL_STEP_MINUTES == 0) {
					adjustAndNotify(player, SURVIVAL_STEP_POINTS, "staying alive (" + p.survivalMinutes + "m streak)");
				}
				if (p.survivalMinutes % SURVIVAL_MILESTONE_MINUTES == 0) {
					adjustAndNotify(player, SURVIVAL_MILESTONE_BONUS, (p.survivalMinutes / 60) + "h deathless streak bonus");
				}
				STORE.markDirty();
			}
			long interest = settleSavingsInterest(id, now);
			if (interest > 0) {
				Txt.send(player, "&a&lLocked Savings Interest: &6+" + Txt.num(interest) + " coins &7credited to your vault (&f"
					+ formatRate(savingsRate(p.score)) + "&7 rate).");
			}
			long garnished = processOverdue(id, now);
			if (garnished > 0) {
				Txt.send(player, "&cOverdue loan notice: &6" + Txt.num(garnished) + " &ccoins were garnished toward your overdue balance. Repay in /bank!");
			}
		}
	}

	public static @Nullable Loan findLoan(Profile p, int slot) {
		for (Loan loan : p.loans) {
			if (loan.slot == slot) {
				return loan;
			}
		}
		return null;
	}

	public static String formatDuration(long millis) {
		long secs = Math.max(0L, millis / 1000L);
		long hours = secs / 3600L;
		long mins = (secs % 3600L) / 60L;
		if (hours > 0) {
			return hours + "h " + mins + "m";
		}
		return Math.max(1L, mins) + "m";
	}

	/** Convenience helper for live players using their File Level. */
	public static long maxLoanPrincipal(ServerPlayer player) {
		return maxLoanPrincipal(score(player.getUUID()), PlayerLevels.level(player));
	}

	public static long maxTotalPrincipal(ServerPlayer player) {
		return maxTotalPrincipal(score(player.getUUID()), PlayerLevels.level(player));
	}
}
