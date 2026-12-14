package com.civilcraft.economy.bank;

import com.civilcraft.assistant.Assistant;
import com.civilcraft.assistant.Direction;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.DeathPenalty;
import com.civilcraft.economy.Ledger;
import com.civilcraft.level.PlayerLevels;
import com.civilcraft.politics.Government;
import com.civilcraft.records.Records;
import eu.pb4.sgui.api.ClickType;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * Interactive 4-tab Bank &amp; Credit GUI:
 * Normal Account (50% death tax reduction), 6-hour Locked Savings (0% death tax + credit-scaled interest),
 * 3-Slot Loans (25% / 50% / 75% interest), and live Credit Score Report.
 */
final class BankMenu extends Menu {
	private static final int TAB_NORMAL = 1;
	private static final int TAB_SAVINGS = 3;
	private static final int TAB_LOANS = 5;
	private static final int TAB_CREDIT = 7;

	/** 0 = Normal Account, 1 = Locked Savings, 2 = Loans, 3 = Credit Score. */
	private int tab;

	BankMenu(ServerPlayer player) {
		this(player, 0);
	}

	BankMenu(ServerPlayer player, int tab) {
		super(player, "&8Bank & Credit", 6);
		this.tab = Math.clamp(tab, 0, 3);
	}

	@Override
	protected void draw() {
		UUID id = player.getUUID();
		BankTier tier = Bank.tier(id);
		CreditSystem.Profile cp = CreditSystem.profile(id);
		CreditSystem.Tier ct = CreditSystem.Tier.of(cp.score);

		// Top navigation bar
		Icon normalTab = Icon.of(Items.GOLD_INGOT).name(tab == 0 ? "&6&lNormal Account" : "&6Normal Account")
			.lore("&7Balance: &f" + Txt.num(Coins.bank(id)) + " &8/ " + Txt.num(Bank.normalCap(id)),
				"&7Halves death coin tax (" + DeathPenalty.formatBps(DeathPenalty.bankBps(player)) + ").",
				tab == 0 ? "&aViewing now" : "&eClick to switch");
		set(TAB_NORMAL, tab == 0 ? normalTab.glint() : normalTab, () -> {
			tab = 0;
			refresh();
		});

		long lockLeft = CreditSystem.lockRemainingMillis(id);
		Icon savingsTab = Icon.of(Items.ENDER_CHEST).name(tab == 1 ? "&b&lLocked Savings" : "&bLocked Savings")
			.lore("&7Balance: &b" + Txt.num(Coins.savings(id)) + " &8/ " + Txt.num(CreditSystem.savingsCap(id, tier)),
				"&70% death tax | &a" + CreditSystem.formatRate(CreditSystem.savingsRate(cp.score)) + " &7/ 6h",
				lockLeft > 0 ? "&cLocked: " + CreditSystem.formatDuration(lockLeft) + " left" : "&aUnlocked",
				tab == 1 ? "&aViewing now" : "&eClick to switch");
		set(TAB_SAVINGS, tab == 1 ? savingsTab.glint() : savingsTab, () -> {
			tab = 1;
			refresh();
		});

		Icon loansTab = Icon.of(Items.EMERALD).name(tab == 2 ? "&e&lLoans (" + cp.loans.size() + "/3)" : "&eLoans (" + cp.loans.size() + "/3)")
			.lore("&7Up to 3 loans at 25%, 50% and 75%.",
				"&7Active debt: &c" + Txt.num(CreditSystem.totalDebt(id)),
				tab == 2 ? "&aViewing now" : "&eClick to switch");
		set(TAB_LOANS, tab == 2 ? loansTab.glint() : loansTab, () -> {
			tab = 2;
			refresh();
		});

		Icon creditTab = Icon.of(Items.AMETHYST_SHARD).name(tab == 3 ? "&d&lCredit Score: " + cp.score : "&dCredit Score: " + cp.score)
			.lore("&7Rating: " + ct.colour + ct.label + " &8(300 to 850)",
				"&7Controls savings interest, bank cap & loan limits.",
				tab == 3 ? "&aViewing now" : "&eClick to switch");
		set(TAB_CREDIT, tab == 3 ? creditTab.glint() : creditTab, () -> {
			tab = 3;
			refresh();
		});

		switch (tab) {
			case 1 -> drawSavings(id, tier, cp);
			case 2 -> drawLoans(id, cp);
			case 3 -> drawCredit(id, tier, cp, ct);
			default -> drawNormal(id, tier);
		}

		// Bottom bar
		set(45, Icon.of(Items.BOOK).name("&fRecent Transactions").lore("&7Full ledger history of your coins."), () -> new History(player).open());
		closeButton(49);
		set(53, Icon.of(Items.SHIELD).name("&eDeath Coin Tax Breakdown").lore(
			"&7Your File Level: &f" + PlayerLevels.level(player),
			"&cPurse loss on death: &f" + DeathPenalty.formatBps(DeathPenalty.purseBps(player)),
			"&eNormal Bank loss: &f" + DeathPenalty.formatBps(DeathPenalty.bankBps(player)) + " &8(50% reduced)",
			"&aLocked Savings loss: &f0% &8(100% protected)",
			"&8(Inside Capitol Lands safe zone: 0% everywhere)"));
		fill(Icon.filler());
	}

	private void drawNormal(UUID id, BankTier tier) {
		long purse = Coins.purse(id);
		long bank = Coins.bank(id);
		long cap = Bank.normalCap(id);
		set(13, Icon.of(Items.GOLD_BLOCK).name("&6" + tier.label + " Normal Account").lore(
			"&7Purse: &f" + Txt.num(purse),
			"&7Normal Bank: &f" + Txt.num(bank) + " &8/ " + Txt.num(cap),
			"&7Death tax reduced to &e" + DeathPenalty.formatBps(DeathPenalty.bankBps(player)),
			"&7Payroll interest on first &f" + Txt.num(tier.interestCap) + " &7("
				+ Txt.num(Math.round(Government.bankInterestRate() * 10_000) / 100.0) + "%/wk)"));

		// Deposit buttons (row 2)
		set(19, Icon.of(Items.EMERALD).name("&aDeposit 25%").lore("&7Move " + Txt.num(purse / 4) + " from purse to Normal Bank."), () -> moved(Bank.deposit(id, Math.max(1, purse / 4)), "Deposited"));
		set(20, Icon.of(Items.CHEST).name("&aDeposit All").lore("&7Move up to " + Txt.num(purse) + " into Normal Bank."), () -> moved(Bank.deposit(id, purse), "Deposited"));
		set(21, Icon.of(Items.HOPPER).name("&aDeposit Custom").lore("&7Type any amount (e.g. 5k, 12000)."), () ->
			TextInput.askAmount(player, "&8Deposit to Bank", "", amount -> {
				moved(Bank.deposit(id, amount), "Deposited");
				new BankMenu(player, 0).open();
			}));

		// Withdraw buttons (row 2)
		set(23, Icon.of(Items.GOLD_NUGGET).name("&eWithdraw 25%").lore("&7Move " + Txt.num(bank / 4) + " from Normal Bank to purse."), () -> withdraw(Math.max(1, bank / 4)));
		set(24, Icon.of(Items.DISPENSER).name("&eWithdraw All").lore("&7Move " + Txt.num(bank) + " back to purse."), () -> withdraw(bank));
		set(25, Icon.of(Items.DROPPER).name("&eWithdraw Custom").lore("&7Type any amount to withdraw."), () ->
			TextInput.askAmount(player, "&8Withdraw from Bank", "", amount -> {
				withdraw(amount);
				new BankMenu(player, 0).open();
			}));

		// Extras (row 3)
		set(29, Icon.of(Items.PAPER).name("&eWrite a Credit Note").lore("&7Turns purse coins into a tradeable note.", "&8Requires standing near a Banker."), () ->
			TextInput.askAmount(player, "&8Credit Note", "", amount -> {
				Bank.writeNote(player, amount);
				new BankMenu(player, 0).open();
			}));

		BankTier next = tier.next();
		set(33, next == null
			? Icon.of(Items.NETHER_STAR).name("&bSovereign Bank").lore("&7Highest bank tier reached!")
			: Icon.of(Items.EXPERIENCE_BOTTLE).name("&bUpgrade to " + next.label).lore(
				"&7Base cap: &f" + Txt.num(next.depositCap),
				"&7Interest cap: &f" + Txt.num(next.interestCap),
				"&7Cost: &6" + Txt.num(next.upgradeCost),
				"&7Requires: &f" + next.requirement,
				"&aBonus: +15 Credit Score on upgrade!"), () -> {
			String problem = Bank.upgrade(player);
			Txt.send(player, problem == null ? "&aYour bank is now " + Bank.tier(id).label + " (&b+15 Credit Score&a)!" : "&c" + problem);
			refresh();
		});
	}

	private void drawSavings(UUID id, BankTier tier, CreditSystem.Profile cp) {
		long savings = Coins.savings(id);
		long cap = CreditSystem.savingsCap(id, tier);
		long lockLeft = CreditSystem.lockRemainingMillis(id);
		double rate = CreditSystem.savingsRate(cp.score);
		long estInterest = Math.min(CreditSystem.MAX_CYCLE_INTEREST, (long) Math.floor(savings * rate));

		set(13, Icon.of(Items.ENDER_CHEST).name("&b&lLocked Savings Vault").lore(
			"&7Balance: &b" + Txt.num(savings) + " &8/ " + Txt.num(cap),
			"&aDeath Tax: 0% (100% protected on death!)",
			"&7Interest Rate: &a" + CreditSystem.formatRate(rate) + " &7per 6h (from Credit Score " + cp.score + ")",
			"&7Next 6h payout: &6+" + Txt.num(estInterest) + " coins &8(max 50k/cycle)",
			"&7Lifetime interest earned: &6" + Txt.num(cp.totalInterestEarned),
			lockLeft > 0 ? "&cVault Locked: &f" + CreditSystem.formatDuration(lockLeft) + " remaining" : "&aVault Status: Unlocked (ready to withdraw)"));

		long purse = Coins.purse(id);
		long bank = Coins.bank(id);
		set(19, Icon.of(Items.EMERALD).name("&aLock 50% of Purse").lore(
			"&7Deposit &6" + Txt.num(purse / 2) + " &7from purse.", "&6Locks vault for 6 real-time hours!"), () -> {
			var res = CreditSystem.depositSavings(id, Math.max(1, purse / 2), false);
			Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
			refresh();
		});
		set(20, Icon.of(Items.CHEST).name("&aLock Custom from Purse").lore(
			"&7Type an amount from your purse.", "&6Locks vault for 6 real-time hours!"), () ->
			TextInput.askAmount(player, "&8Lock in Savings", "", amount -> {
				var res = CreditSystem.depositSavings(id, amount, false);
				Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
				new BankMenu(player, 1).open();
			}));
		set(21, Icon.of(Items.GOLD_INGOT).name("&bMove from Normal Bank").lore(
			"&7Transfer directly from Normal Bank (&6" + Txt.num(bank) + "&7).", "&6Locks vault for 6 real-time hours!"), () ->
			TextInput.askAmount(player, "&8Bank -> Savings", "", amount -> {
				var res = CreditSystem.depositSavings(id, amount, true);
				Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
				new BankMenu(player, 1).open();
			}));

		boolean locked = lockLeft > 0;
		set(24, (locked ? Icon.gui("locked") : Icon.of(Items.DISPENSER))
			.name(locked ? "&cWithdraw Locked (" + CreditSystem.formatDuration(lockLeft) + ")" : "&eWithdraw to Purse")
			.lore(locked
				? new String[] {"&cYou cannot access coins for 6 hours after depositing.", "&7Time left: &f" + CreditSystem.formatDuration(lockLeft)}
				: new String[] {"&7Click: withdraw custom amount", "&7Shift-click: withdraw all (&6" + Txt.num(savings) + "&7)"}), click -> {
			if (locked) {
				Txt.send(player, "&cLocked Savings cannot be accessed for another " + CreditSystem.formatDuration(lockLeft) + ".");
				return;
			}
			if (click.shift) {
				var res = CreditSystem.withdrawSavings(id, savings, false);
				Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
				refresh();
			} else {
				TextInput.askAmount(player, "&8Withdraw Savings", "", amount -> {
					var res = CreditSystem.withdrawSavings(id, amount, false);
					Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
					new BankMenu(player, 1).open();
				});
			}
		});
		set(25, (locked ? Icon.gui("locked") : Icon.of(Items.HOPPER))
			.name(locked ? "&cTransfer to Normal Bank (Locked)" : "&aMove All to Normal Bank")
			.lore(locked
				? new String[] {"&cUnlocks in " + CreditSystem.formatDuration(lockLeft) + "."}
				: new String[] {"&7Safely move savings straight into Normal Bank."}), () -> {
			var res = CreditSystem.withdrawSavings(id, savings, true);
			Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
			refresh();
		});
	}

	private void drawLoans(UUID id, CreditSystem.Profile cp) {
		int fileLevel = PlayerLevels.level(player);
		long maxSingle = CreditSystem.maxLoanPrincipal(cp.score, fileLevel);
		long maxTotal = CreditSystem.maxTotalPrincipal(cp.score, fileLevel);
		long roomTotal = Math.max(0L, maxTotal - CreditSystem.activePrincipal(id));
		long now = System.currentTimeMillis();

		set(13, Icon.of(Items.WRITABLE_BOOK).name("&e&lBank Loans Overview").lore(
			"&7Active loans: &f" + cp.loans.size() + " &8/ " + CreditSystem.MAX_LOANS,
			"&7Total debt remaining: &c" + Txt.num(CreditSystem.totalDebt(id)),
			"&7Single loan limit: &6" + Txt.num(maxSingle) + " &8(min " + Txt.num(CreditSystem.MIN_LOAN) + ")",
			"&7Remaining total borrow room: &6" + Txt.num(roomTotal) + " &8/ " + Txt.num(maxTotal),
			"&7Term: &f48 hours &8| Overdue loans dock Credit Score & garnish 20%."));

		int[] slotPos = {20, 22, 24};
		for (int slot = 1; slot <= CreditSystem.MAX_LOANS; slot++) {
			int s = slot;
			int rate = CreditSystem.LOAN_INTEREST[slot - 1];
			CreditSystem.Loan loan = CreditSystem.findLoan(cp, slot);
			if (loan != null) {
				boolean overdue = loan.overdue(now);
				Icon icon = Icon.of(overdue ? Items.REDSTONE_BLOCK : Items.GOLD_NUGGET)
					.name((overdue ? "&c&lOVERDUE " : "&e&l") + "Loan #" + slot + " (" + rate + "% Interest)")
					.lore(
						"&7Borrowed: &6" + Txt.num(loan.principal),
						"&7Remaining to repay: &c" + Txt.num(loan.remaining) + " &8/ " + Txt.num(loan.totalOwed),
						overdue ? "&cOVERDUE! Pay immediately to stop credit penalties."
							: "&7Due in: &f" + CreditSystem.formatDuration(loan.dueAt - now),
						"&aClick: repay custom amount",
						"&aShift-click: repay in full (purse or bank)");
				set(slotPos[slot - 1], overdue ? icon.glint() : icon, click -> {
					if (click.shift) {
						boolean useBank = Coins.purse(id) < loan.remaining && Coins.bank(id) > Coins.purse(id);
						var res = CreditSystem.repayLoan(id, s, loan.remaining, useBank);
						Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
						refresh();
					} else {
						TextInput.askAmount(player, "&8Repay Loan #" + s, "", amount -> {
							boolean useBank = Coins.purse(id) < Math.min(amount, loan.remaining) && Coins.bank(id) > Coins.purse(id);
							var res = CreditSystem.repayLoan(id, s, amount, useBank);
							Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
							new BankMenu(player, 2).open();
						});
					}
				});
			} else {
				boolean nextOpen = CreditSystem.nextFreeSlot(id) == slot;
				long canBorrow = Math.min(maxSingle, roomTotal);
				Icon icon = Icon.of(nextOpen ? Items.EMERALD : Items.IRON_NUGGET)
					.name((nextOpen ? "&aOpen Slot #" : "&7Loan Slot #") + slot + " &8(" + rate + "% Interest)")
					.lore(
						"&7Interest rate: &c" + rate + "%",
						"&7Borrow limit: &6" + Txt.num(canBorrow),
						slot == 2 ? "&8Requires 420+ Credit Score" : slot == 3 ? "&8Requires 460+ Credit Score" : "&8Available to all borrowers",
						nextOpen ? "&eClick: choose loan amount" : "&8Fill lower loan slots first");
				set(slotPos[slot - 1], icon, () -> {
					if (!nextOpen) {
						Txt.send(player, "&7Take Loan #" + CreditSystem.nextFreeSlot(id) + " first (cheaper interest rate!).");
						return;
					}
					TextInput.askAmount(player, "&8Loan #" + s + " (" + rate + "%)", "", amount -> {
						var res = CreditSystem.takeLoan(id, PlayerLevels.level(player), amount);
						Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
						if (res.ok() && s == 3) {
							Assistant.say(player, "Seventy-five percent interest on a third loan?! Promise me you've got a plan to pay that back, okay?",
								Direction.of("worried", "hips", null, "sweat", null));
						}
						new BankMenu(player, 2).open();
					});
				});
			}
		}

		// Quick borrow presets for the next open slot (row 3)
		int nextSlot = CreditSystem.nextFreeSlot(id);
		long allowed = Math.min(maxSingle, roomTotal);
		if (nextSlot > 0 && allowed >= CreditSystem.MIN_LOAN) {
			int rate = CreditSystem.LOAN_INTEREST[nextSlot - 1];
			long small = Math.max(CreditSystem.MIN_LOAN, allowed / 4);
			long medium = Math.max(CreditSystem.MIN_LOAN, allowed / 2);
			quickLoan(30, "Quick Loan (" + Txt.num(small) + ")", nextSlot, rate, small);
			quickLoan(31, "Half Limit (" + Txt.num(medium) + ")", nextSlot, rate, medium);
			quickLoan(32, "Max Loan (" + Txt.num(allowed) + ")", nextSlot, rate, allowed);
		}
	}

	private void quickLoan(int menuSlot, String title, int loanSlot, int rate, long principal) {
		long owed = principal + principal * rate / 100L;
		set(menuSlot, Icon.of(Items.GOLD_INGOT).name("&e" + title).lore(
			"&7Loan #" + loanSlot + " at &c" + rate + "% interest",
			"&7You receive: &6" + Txt.num(principal),
			"&7You repay: &c" + Txt.num(owed) + " &7within 48h",
			"&eClick to borrow immediately"), () -> {
			var res = CreditSystem.takeLoan(player.getUUID(), PlayerLevels.level(player), principal);
			Txt.send(player, (res.ok() ? "&a" : "&c") + res.message());
			if (res.ok() && loanSlot == 3) {
				Assistant.say(player, "Seventy-five percent interest on a third loan?! Promise me you've got a plan to pay that back, okay?",
					Direction.of("worried", "hips", null, "sweat", null));
			}
			refresh();
		});
	}

	private void drawCredit(UUID id, BankTier tier, CreditSystem.Profile cp, CreditSystem.Tier ct) {
		int score = cp.score;
		int filled = (int) Math.round((score - CreditSystem.MIN_SCORE) * 20.0 / (CreditSystem.MAX_SCORE - CreditSystem.MIN_SCORE));
		String bar = "&a" + "|".repeat(Math.clamp(filled, 0, 20)) + "&8" + "|".repeat(20 - Math.clamp(filled, 0, 20));

		set(13, Icon.of(Items.AMETHYST_CLUSTER).name(ct.colour + "&lCredit Score: " + score + " (" + ct.label + ")").lore(
			"&8[" + bar + "&8] &7300 to 850",
			"&7Last change: &f" + cp.lastChangeNote));

		set(20, Icon.of(Items.NETHER_STAR).name("&bYour Credit Benefits").lore(
			"&7Locked Savings Interest: &a" + CreditSystem.formatRate(CreditSystem.savingsRate(score)) + " &7per 6h",
			"&7Normal Account Cap: &6" + Txt.num(Bank.normalCap(id)) + " &8(tier base " + Txt.num(tier.depositCap) + ")",
			"&7Max Single Loan: &6" + Txt.num(CreditSystem.maxLoanPrincipal(player)),
			"&7Max Combined Principal: &6" + Txt.num(CreditSystem.maxTotalPrincipal(player))));

		set(22, Icon.of(Items.TOTEM_OF_UNDYING).name("&aSurvival & Activity").lore(
			"&7Current deathless streak: &a" + cp.survivalMinutes + "m &8(best " + cp.bestSurvivalMinutes + "m)",
			"&7Survival bonus: &a+3 every 20m &7alive (+10 every 3h)",
			"&7Skill level ups: &a+4 per level &7(+8 at milestones)",
			"&7Daily coin-earning credit: &f" + cp.earnCreditToday + " &8/ " + CreditSystem.DAILY_EARN_CREDIT_CAP + " today",
			"&7Total deaths recorded: &c" + cp.deaths));

		set(24, Icon.of(Items.PAPER).name("&eLoan & Savings History").lore(
			"&7Loans repaid on time: &a" + cp.loansRepaidOnTime,
			"&7Overdue defaults: &c" + cp.loansDefaulted,
			"&7Lifetime savings interest: &6" + Txt.num(cp.totalInterestEarned),
			"&8Hold a loan 15m+ and repay on time to grow your score!"));
	}

	private void moved(long amount, String verb) {
		if (amount > 0) {
			Records.bankDeposit(player);
		}
		Txt.send(player, amount > 0 ? "&a" + verb + " &6" + Txt.num(amount) + "&a." : "&cNothing moved: check your purse and your Normal Account cap.");
		refresh();
	}

	private void withdraw(long amount) {
		boolean ok = amount > 0 && Coins.withdraw(player.getUUID(), amount);
		Txt.send(player, ok ? "&aWithdrew &6" + Txt.num(amount) + "&a." : "&cYour Normal Bank holds less than that.");
		refresh();
	}

	private static final class History extends PagedMenu<Ledger.Entry> {
		private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

		History(ServerPlayer player) {
			super(player, "&8Recent transactions");
		}

		@Override
		protected List<Ledger.Entry> entries() {
			return Ledger.recent(player.getUUID(), 200);
		}

		@Override
		protected Icon icon(Ledger.Entry entry) {
			String me = player.getUUID().toString();
			boolean in = entry.to().equals(me) && !entry.from().equals(me);
			boolean out = entry.from().equals(me) && !entry.to().equals(me);
			String time = TIME.format(Instant.ofEpochMilli(entry.time()).atZone(ZoneId.systemDefault()));
			return Icon.of(in ? Items.EMERALD : out ? Items.REDSTONE : Items.IRON_NUGGET)
				.name((in ? "&a+" : out ? "&c-" : "&7") + Txt.num(entry.amount()))
				.lore("&7" + entry.reason(), entry.note().isEmpty() ? "&8" + time : "&8" + time + " " + entry.note());
		}

		@Override
		protected void clicked(Ledger.Entry entry, ClickType click) {
		}
	}
}
