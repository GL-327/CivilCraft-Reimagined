package com.civilcraft.economy.bank;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Ledger;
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

/** The Banker's menu: deposit, withdraw to a Credit Note, tier and history. */
final class BankMenu extends Menu {
	BankMenu(ServerPlayer player) {
		super(player, "&8Bank", 4);
	}

	@Override
	protected void draw() {
		UUID id = player.getUUID();
		BankTier tier = Bank.tier(id);
		fill(Icon.filler());
		set(4, Icon.of(Items.GOLD_INGOT).name("&6" + tier.label + " account").lore(
			"&7Purse &f" + Txt.num(Coins.purse(id)),
			"&7Bank &f" + Txt.num(Coins.bank(id)) + " &8/ " + Txt.num(tier.depositCap),
			"&7Interest on the first &f" + Txt.num(tier.interestCap)));
		set(10, Icon.of(Items.CHEST).name("&aDeposit").lore("&7Click: choose an amount", "&7Shift-click: deposit all"), click -> {
			if (click.shift) {
				moved(Bank.deposit(id, Coins.purse(id)), "Deposited");
			} else {
				TextInput.askAmount(player, "&8Deposit", "", amount -> {
					moved(Bank.deposit(id, amount), "Deposited");
					open();
				});
			}
		});
		set(12, Icon.of(Items.PAPER).name("&eWrite a Credit Note").lore("&7Turns purse coins into a note", "&7you can hand to anyone.", "&7Click: choose an amount"), () ->
			TextInput.askAmount(player, "&8Credit Note", "", amount -> {
				Bank.writeNote(player, amount);
				open();
			}));
		set(14, Icon.of(Items.DISPENSER).name("&eWithdraw").lore("&7Click: choose an amount", "&7Shift-click: withdraw all"), click -> {
			if (click.shift) {
				withdraw(Coins.bank(id));
			} else {
				TextInput.askAmount(player, "&8Withdraw", "", amount -> {
					withdraw(amount);
					open();
				});
			}
		});
		BankTier next = tier.next();
		set(16, next == null
			? Icon.of(Items.NETHER_STAR).name("&bSovereign bank").lore("&7The highest tier.")
			: Icon.of(Items.EXPERIENCE_BOTTLE).name("&bUpgrade to " + next.label).lore(
				"&7Deposit cap &f" + Txt.num(next.depositCap), "&7Interest cap &f" + Txt.num(next.interestCap),
				"&7Cost &6" + Txt.num(next.upgradeCost), "&7Needs " + next.requirement), () -> {
			String problem = Bank.upgrade(player);
			Txt.send(player, problem == null ? "&aYour bank is now " + Bank.tier(id).label + "." : "&c" + problem);
			refresh();
		});
		set(22, Icon.of(Items.BOOK).name("&fRecent transactions"), () -> new History(player).open());
		set(20, Icon.of(Items.CLOCK).name("&7Interest").lore("&7Paid daily from the Treasury:", "&f" + Txt.num(Math.round(Government.bankInterestRate() * 10_000) / 100.0) + "% &7a week"));
		backButton(27);
		closeButton(35);
	}

	private void moved(long amount, String verb) {
		if (amount > 0) {
			Records.bankDeposit(player);
		}
		Txt.send(player, amount > 0 ? "&a" + verb + " &6" + Txt.num(amount) + "&a." : "&cNothing moved: check your purse and your deposit cap.");
		refresh();
	}

	private void withdraw(long amount) {
		boolean ok = amount > 0 && Coins.withdraw(player.getUUID(), amount);
		Txt.send(player, ok ? "&aWithdrew &6" + Txt.num(amount) + "&a." : "&cYour bank holds less than that.");
		refresh();
	}

	private static final class History extends PagedMenu<Ledger.Entry> {
		private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

		History(ServerPlayer player) {
			super(player, "&8Recent transactions", 6);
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
