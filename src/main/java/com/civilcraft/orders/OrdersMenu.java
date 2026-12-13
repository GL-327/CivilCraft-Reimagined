package com.civilcraft.orders;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.skills.Skill;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** {@code /orders}: today's three orders with their progress and pay, the one swap a day, the streak and the day bonus. */
final class OrdersMenu extends Menu {
	private static final int BAR = 20;
	private static final int[] ORDERS = Layout.row(1, OrderPool.PER_DAY);
	private static final int[] SWAPS = Layout.row(2, OrderPool.PER_DAY);
	private static final int[] INFO = Layout.row(3, 2);

	private OrdersMenu(ServerPlayer player) {
		super(player, "&8Work Orders", 5);
	}

	static void open(ServerPlayer player) {
		new OrdersMenu(player).open();
	}

	@Override
	protected void draw() {
		autoRefresh(20);
		OrderBook book = Orders.book(player);
		long today = Orders.today();
		set(4, header(book));
		for (int i = 0; i < book.orders.size() && i < ORDERS.length; i++) {
			Order order = book.orders.get(i);
			set(ORDERS[i], icon(order));
			if (!order.done() && !book.swapped) {
				int index = i;
				set(SWAPS[i], swapIcon(), () -> askSwap(index));
			}
		}
		set(INFO[0], streak(book, today));
		set(INFO[1], dayBonus(book, today));
		set(40, Icon.of(Items.NETHER_STAR).name("&6Permanent Stat Sidequests &7(/sidequests)")
			.lore("&7Complete milestones like mining 100 ores", "&7for permanent Mining Speed, Health & more!", "", "&aClick to open"),
			() -> com.civilcraft.achievements.Achievements.openMenu(player));
	}

	private Icon header(OrderBook book) {
		return Icon.of(Items.CLOCK).name(Orders.COLOUR + "Work Orders").lore(
			"&7Jobs the site needs done today.",
			"&7Each one pays when it is finished.",
			"",
			"&7Done today: &f" + book.doneCount() + "&7/&f" + book.orders.size(),
			"&7New orders in &f" + Txt.time(Orders.secondsLeft()),
			"",
			"&7Orders finished: &f" + Txt.num(book.finished),
			"&7Coins earned: &6" + Txt.num(book.earned),
			"",
			"&8New orders go up at " + OrderClock.postedAt() + " server time.");
	}

	private static Icon icon(Order order) {
		List<String> lore = new ArrayList<>();
		lore.add("&8" + order.kind.label);
		lore.add("");
		if (order.kind == OrderKind.DEPTH) {
			lore.add(order.done() ? "&7Reached." : "&7Go down through the tunnel until you stand in copy &f" + order.need + "&7.");
		} else {
			lore.add("&7Progress: &f" + Txt.num(order.have) + "&7/&f" + Txt.num(order.need) + " &8(" + OrderMath.percent(order.have, order.need) + "%)");
		}
		lore.add(OrderMath.bar(order.have, order.need, BAR));
		if (order.minCopy > 0) {
			lore.add("&7Counts only in copy &f" + order.minCopy + "&7 or deeper.");
		}
		lore.addAll(hint(order));
		lore.add("");
		lore.add("&7Pays:");
		lore.add("&8 + &6" + Txt.num(order.coins) + " coins");
		Skill skill = Skill.byId(order.skill);
		if (skill != null && order.xp > 0) {
			lore.add("&8 + " + String.format("&#%06x", skill.color) + Txt.num(order.xp) + " " + skill.displayName + " XP");
		}
		lore.add("");
		lore.add(order.paid ? OrderMath.DONE_COLOUR + "Done and paid." : "&7Not finished yet.");
		Icon icon = Icon.of(OrderTargets.icon(order)).name((order.done() ? OrderMath.DONE_COLOUR + "✔ " : Orders.COLOUR) + order.title).lore(lore);
		return order.done() ? icon.glint() : icon;
	}

	/** One line on where the work counts, for the kinds where that is not plain from the title. */
	private static List<String> hint(Order order) {
		return switch (order.kind) {
			case GATHER -> List.of("&8Blocks you placed do not count. Crops only when grown.");
			case SELL -> List.of("&8Anything the site stores buy counts.", "&8Goods sold for it cannot be bought back.");
			case CRAFT -> List.of("&8Made at the crafting grid.");
			case FISH -> List.of("&8Catches from water count.");
			default -> List.of();
		};
	}

	private Icon swapIcon() {
		return Icon.of(Items.HOPPER).name("&eSwap this order").lore(
			"&7Trade it for a different one.",
			"&7Progress on it is lost.",
			"",
			"&7Costs &6" + Txt.num(Orders.swapFee(player)) + " coins&7.",
			"&7One swap a day.",
			"",
			"&eClick to swap");
	}

	private void askSwap(int index) {
		Icon summary = Icon.of(Items.HOPPER).name("&eSwap this order").lore("&7Costs &6" + Txt.num(Orders.swapFee(player)) + " coins&7.",
			"&7Progress on it is lost.");
		Confirm.ask(player, "&8Swap this order?", summary, () -> {
			String error = Orders.swap(player, index);
			if (error != null) {
				Txt.send(player, "&c" + error);
			} else {
				Txt.send(player, Orders.COLOUR + "Order swapped. &7You have a new one in its place.");
			}
			open();
		});
	}

	private static Icon streak(OrderBook book, long today) {
		int streak = book.streak(today);
		double next = OrderMath.streakMultiplier(book.lastFullDay == today ? streak : streak + 1);
		return Icon.of(Items.CAMPFIRE).name(Orders.COLOUR + "Days in a row: &f" + streak).lore(
			"&7Finish every order on days in a row.",
			"&7Each day in a row adds a quarter to the",
			"&7day bonus, up to double at five days.",
			"&7Missing a day starts it again.",
			"",
			"&7Added to today's bonus: &f+" + Math.round((next - 1) * 100) + "%",
			"&7Best run: &f" + book.bestStreak + (book.bestStreak == 1 ? " day" : " days"));
	}

	private static Icon dayBonus(OrderBook book, long today) {
		int streak = book.lastFullDay == today ? book.streak : book.streak(today) + 1;
		long bonus = OrderMath.dayBonus(book.orders, streak);
		Icon icon = Icon.of(Items.BELL).name(Orders.COLOUR + "Full day bonus");
		if (book.bonusPaid) {
			return icon.lore("&7Every order is done today.", "", OrderMath.DONE_COLOUR + "Paid. See you tomorrow.").glint();
		}
		return icon.lore(
			"&7Finish all of today's orders",
			"&7for &6" + Txt.num(bonus) + " coins &7on top.",
			"",
			"&7Done so far: &f" + book.doneCount() + "&7/&f" + book.orders.size());
	}
}
