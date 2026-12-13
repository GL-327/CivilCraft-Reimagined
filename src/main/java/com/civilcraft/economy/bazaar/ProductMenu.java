package com.civilcraft.economy.bazaar;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.bazaar.Products.Product;
import com.civilcraft.economy.market.MarketConfig;
import com.civilcraft.economy.market.OrderBook;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.politics.Taxes;
import com.civilcraft.records.Records;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** One product: price chart, depth, instant trades with quantity presets, and order creation. */
final class ProductMenu extends Menu {
	private static final int[] PRESETS = {1, 8, 32, 64};
	private static final int MAX_QUANTITY = Bazaar.MAX_QUANTITY;

	private final Product product;

	ProductMenu(ServerPlayer player, Product product) {
		super(player, "&8" + BazaarMenu.stack(product.id(), 1).getHoverName().getString(), 6);
		this.product = product;
		autoRefresh(40);
	}

	private OrderBook book() {
		return MarketMakerService.maker().book(product.id());
	}

	@Override
	protected void draw() {
		OrderBook book = book();
		set(4, Icon.of(BazaarMenu.stack(product.id(), 1)).lore("&7Base price &f" + Txt.num(product.base()),
			"&7Fair value &f" + Txt.num(MarketMakerService.maker().fairValue(product.id())),
			"&7Buy now &6" + (book.bestAsk() == 0 ? "none" : Txt.num(book.bestAsk())) + " &8| &7Sell now &6" + (book.bestBid() == 0 ? "none" : Txt.num(book.bestBid())),
			"&7You carry &f" + BazaarMenu.count(player, product.id()),
			"&8Fee " + feePercent() + "% plus " + Taxes.Kind.SALES.format(Taxes.rate(Taxes.Kind.SALES)) + " sales tax on what you sell"));
		set(2, Icon.of(Items.EMERALD).name("&aBuy orders").lore(depth(book.depth(true, 5), "No buy orders")));
		set(6, Icon.of(Items.GOLD_INGOT).name("&6Sell offers").lore(depth(book.depth(false, 5), "Nothing for sale")));
		chart();
		fill(9, 35, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));
		int[] row = Layout.row(4, PRESETS.length + 1);
		for (int i = 0; i < PRESETS.length; i++) {
			int amount = PRESETS[i];
			set(row[i], Icon.of(Items.GOLD_NUGGET).name("&e" + amount + " at the market price").lore("&aLeft click: buy " + amount, "&cRight click: sell " + amount)
				.count(amount), click -> {
				if (click.isRight) {
					sell(amount);
				} else {
					buy(amount);
				}
			});
		}
		set(row[PRESETS.length], Icon.of(Items.NAME_TAG).name("&eAnother amount").lore("&aLeft click: buy", "&cRight click: sell"), click -> {
			boolean buying = !click.isRight;
			TextInput.askAmount(player, buying ? "&8Buy how many?" : "&8Sell how many?", "1", n -> {
				if (buying) {
					buy((int) Math.min(n, MAX_QUANTITY));
				} else {
					sell((int) Math.min(n, MAX_QUANTITY));
				}
				open();
			});
		});
		set(0, Icon.of(Items.WRITABLE_BOOK).name("&aNew buy order").lore("&7Name your price and wait", "&7for a seller. Coins are held."), this::newBuyOrder);
		set(8, Icon.of(Items.CHEST).name("&6New sell offer").lore("&7Name your price and wait", "&7for a buyer. Items are held."), this::newSellOffer);
		set(bottom(4), Icon.of(Items.HOPPER).name("&eMy orders").lore("&7Claim and cancel"), () -> new OrdersMenu(player).open());
	}

	private static List<String> depth(List<OrderBook.Level> levels, String empty) {
		List<String> lines = new ArrayList<>();
		levels.forEach(level -> lines.add(BazaarMenu.depthLine(level)));
		if (lines.isEmpty()) {
			lines.add("&7" + empty);
		}
		return lines;
	}

	private String feePercent() {
		MarketConfig cfg = MarketMakerService.CONFIG;
		return Txt.num(cfg.bazaarTaxBps * Perks.multiplier(Perk.TRADE_ACCORD) / 100.0);
	}

	/** Recent fair values as coloured columns: green when the price rose since the column before, red when it fell. */
	private void chart() {
		List<Integer> points = MarketMakerService.history(product.id());
		double now = MarketMakerService.maker().fairValue(product.id());
		double[] samples = new double[9];
		for (int i = 0; i < 9; i++) {
			int index = points.size() - 9 + i;
			samples[i] = index >= 0 ? points.get(index) : now;
		}
		samples[8] = now;
		double low = Double.MAX_VALUE;
		double high = 0;
		for (double sample : samples) {
			low = Math.min(low, sample);
			high = Math.max(high, sample);
		}
		for (int column = 0; column < 9; column++) {
			int height = high == low ? 2 : 1 + (int) Math.round((samples[column] - low) / (high - low) * 2);
			boolean up = column == 0 || samples[column] >= samples[column - 1];
			for (int row = 0; row < height; row++) {
				Item pane = up ? Items.STAINED_GLASS_PANE.lime() : Items.STAINED_GLASS_PANE.red();
				set(27 - 9 * row + column - 0, Icon.of(pane).name((up ? "&a" : "&c") + Txt.num(samples[column])));
			}
		}
	}

	private void buy(int amount) {
		if (!com.civilcraft.economy.shop.ItemDiscovery.canBuy(player, product.id())) {
			Txt.send(player, "&cMake or find 1 of this item first before buying it on the Market!");
			return;
		}
		OrderBook book = book();
		long cost = book.instantBuyCost(amount);
		if (cost < 0) {
			Txt.send(player, "&cOnly " + Bazaar.stockForSale(book) + " for sale right now.");
			return;
		}
		Runnable run = () -> {
			// The book may have moved while the confirmation was open. Nobody pays more than they agreed to.
			long current = book().instantBuyCost(amount);
			if (current > cost) {
				Txt.send(player, "&cThe price rose to " + Txt.num(current) + " while you were deciding. Nothing was bought.");
				return;
			}
			Bazaar.Outcome outcome = Bazaar.buyNow(player.getUUID(), product.id(), amount);
			if (!outcome.ok()) {
				Txt.send(player, "&c" + outcome.error());
				return;
			}
			BazaarMenu.deliver(player);
			Records.bazaarTrade(player);
			Txt.send(player, "&aBought &f" + outcome.items() + " &afor &6" + Txt.num(outcome.coins()) + "&a.");
			if (outcome.items() < amount) {
				Txt.send(player, "&e" + BazaarMenu.quotaNote(player.getUUID(), product.id(), true));
			}
		};
		confirmOrRun(cost, "&aBuy " + amount + " for " + Txt.num(cost), "&7About &6" + Txt.num(cost / amount) + " &7each", run);
	}

	private void sell(int amount) {
		int carried = BazaarMenu.count(player, product.id());
		if (carried < amount) {
			Txt.send(player, "&cYou only carry " + carried + ".");
			return;
		}
		OrderBook book = book();
		long gross = book.instantSellProceeds(amount);
		if (gross < 0) {
			Txt.send(player, "&cThe buyers only want " + book.bids.stream().mapToInt(o -> o.quantity).sum() + " right now.");
			return;
		}
		Runnable run = () -> {
			if (BazaarMenu.count(player, product.id()) < amount) {
				return;
			}
			// The book may have moved while the confirmation was open. Nobody sells for less than they agreed to.
			long current = book().instantSellProceeds(amount);
			if (current >= 0 && current < gross) {
				Txt.send(player, "&cThe price fell to " + Txt.num(current) + " while you were deciding. Nothing was sold.");
				return;
			}
			BazaarMenu.take(player, product.id(), amount);
			Bazaar.Outcome outcome = Bazaar.sellNow(player.getUUID(), product.id(), amount);
			if (!outcome.ok()) {
				BazaarMenu.giveBack(player, product.id(), amount);
				Txt.send(player, "&c" + outcome.error());
				return;
			}
			BazaarMenu.deliver(player);
			Records.bazaarTrade(player);
			if (outcome.items() < amount) {
				Txt.send(player, "&e" + BazaarMenu.quotaNote(player.getUUID(), product.id(), false));
			}
		};
		confirmOrRun(gross, "&cSell " + amount + " for about " + Txt.num(gross), "&7Before fee and tax. About &6" + Txt.num(gross / amount) + " &7each", run);
	}

	private void confirmOrRun(long coins, String title, String line, Runnable run) {
		if (coins > Config.get().payConfirmAbove) {
			Confirm.ask(player, "&8Confirm", Icon.of(BazaarMenu.stack(product.id(), 1)).name(title).lore(line), run);
		} else {
			run.run();
			refresh();
		}
	}

	private void newBuyOrder() {
		if (!com.civilcraft.economy.shop.ItemDiscovery.canBuy(player, product.id())) {
			Txt.send(player, "&cMake or find 1 of this item first before placing a buy order!");
			return;
		}
		long ask = book().bestAsk();
		TextInput.askAmount(player, "&8Buy how many?", "1", quantity -> TextInput.askAmount(player, "&8Price each", Long.toString(Math.max(1, book().bestBid() + 1)),
			price -> Confirm.ask(player, "&8Buy order", Icon.of(BazaarMenu.stack(product.id(), 1)).name("&aBuy " + quantity + " at " + Txt.num(price))
				.lore("&7Holds &6" + Txt.num(quantity * price) + " &7coins until it fills or you cancel", ask > 0 && price >= ask ? "&eThis price buys at once from the sellers." : "&7It waits for a seller."),
				() -> place(true, price, (int) Math.min(quantity, MAX_QUANTITY)))));
	}

	private void newSellOffer() {
		TextInput.askAmount(player, "&8Sell how many?", "1", quantity -> {
			int amount = (int) Math.min(quantity, MAX_QUANTITY);
			if (BazaarMenu.count(player, product.id()) < amount) {
				Txt.send(player, "&cYou only carry " + BazaarMenu.count(player, product.id()) + ".");
				open();
				return;
			}
			TextInput.askAmount(player, "&8Price each", Long.toString(Math.max(2, book().bestAsk() - 1)),
				price -> Confirm.ask(player, "&8Sell offer", Icon.of(BazaarMenu.stack(product.id(), 1)).name("&6Offer " + amount + " at " + Txt.num(price))
					.lore("&7Holds the items until they sell or you cancel", "&7You receive about &6" + Txt.num(price * amount) + " &7before fee and tax"),
					() -> place(false, price, amount)));
		});
	}

	private void place(boolean buy, long price, int quantity) {
		if (!buy) {
			if (BazaarMenu.count(player, product.id()) < quantity) {
				return;
			}
			BazaarMenu.take(player, product.id(), quantity);
		}
		Bazaar.Outcome outcome = buy ? Bazaar.placeBuyOrder(player.getUUID(), product.id(), price, quantity)
			: Bazaar.placeSellOffer(player.getUUID(), product.id(), price, quantity);
		if (!outcome.ok()) {
			if (!buy) {
				BazaarMenu.giveBack(player, product.id(), quantity);
			}
			String limits = outcome.error().startsWith("Too many open")
				? " You may keep " + MarketMakerService.CONFIG.maxOpenOrdersPerProduct + " per product and " + MarketMakerService.CONFIG.maxOpenOrdersTotal + " in total: cancel one under My orders." : "";
			Txt.send(player, "&c" + outcome.error() + "." + limits);
		} else {
			BazaarMenu.deliver(player);
			Txt.send(player, outcome.resting() != null ? "&aOrder placed." : "&aOrder filled.");
		}
		open();
	}
}
