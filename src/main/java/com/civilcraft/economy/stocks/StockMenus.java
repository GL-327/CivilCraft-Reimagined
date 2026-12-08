package com.civilcraft.economy.stocks;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.market.StockMarket;
import com.civilcraft.economy.market.StockMarket.Candle;
import com.civilcraft.economy.market.StockMarket.NewsItem;
import com.civilcraft.economy.market.StockMarket.Ticker;
import com.civilcraft.economy.market.StockMarket.Trade;
import com.civilcraft.economy.stocks.Listings.Listing;
import com.civilcraft.records.Records;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** The ticker list, ticker pages with a candle chart, the portfolio, and the brokers and ticker board in the world. */
public final class StockMenus {
	private static final String[] BLOCKS = {"\u2581", "\u2582", "\u2583", "\u2584", "\u2585", "\u2586", "\u2587", "\u2588"};
	private static final String UP = "\u25B2";
	private static final String DOWN = "\u25BC";
	private static final int[] PRESETS = {1, 10, 50, 100};
	/** Candles per chart column, and candles in a day. */
	private static final int CANDLES_PER_COLUMN = 4;
	private static final int CANDLES_PER_DAY = 96;
	private static final int BOARD_ROWS = 5;
	private static final int BOARD_TICKS = 80;

	private StockMenus() {
	}

	public static void init() {
		StationTypes.register(StationType.of("stock_broker", "&6Stock Broker")
			.npc(VillagerProfession.MASON)
			.prompt("Trade stocks")
			.dress((host, station) -> Dressing.label(host, 2.3, List.of(Txt.of("&6&lHalden & Sons"), Txt.of("&8Supplier Exchange"))))
			.onUse((player, station) -> new TickerList(player, Filter.STOCKS).open()));
		StationTypes.register(StationType.of("crypto_broker", "&6Crypto Broker")
			.npc(EntityTypes.PIGLIN)
			.prompt("Trade coins")
			.dress((host, station) -> Dressing.label(host, 2.3, List.of(Txt.of("&d&lNyx Exchange"), Txt.of("&8Unlisted Instruments"))))
			.onUse((player, station) -> new TickerList(player, Filter.CRYPTO).open()));
		StationTypes.register(StationType.of("ticker_board", "&6Ticker Board")
			.block(Blocks.BLACKSTONE)
			.prompt("Open the market")
			.dress((host, station) -> {
				Billboard board = Dressing.label(host, 1.6, boardLines(0)).background(0x66000000);
				int[] page = {0};
				host.every(BOARD_TICKS, () -> board.setLines(boardLines(++page[0])));
			})
			.onUse((player, station) -> new TickerList(player, Filter.ALL).open()));
		MainMenu.add(13, Icon.of(Items.GOLD_INGOT).name("&6Stocks and crypto").lore("&7Tickers, your portfolio"), player -> new TickerList(player, Filter.ALL).open());
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("stocks")
			.executes(c -> {
				new TickerList(c.getSource().getPlayerOrException(), Filter.ALL).open();
				return 1;
			})));
	}

	private static List<Component> boardLines(int page) {
		List<Ticker> all = MarketMakerService.stocks().tickers;
		List<Component> lines = new ArrayList<>();
		lines.add(Txt.of("&6&lExchange"));
		lines.add(Txt.of("&8Supplier Index"));
		for (int i = 0; i < BOARD_ROWS; i++) {
			Ticker ticker = all.get((page * BOARD_ROWS + i) % all.size());
			double change = dailyChange(ticker);
			lines.add(Txt.of((change >= 0 ? "&a" + UP : "&c" + DOWN) + " &f" + ticker.symbol + " &7" + Txt.num(ticker.price) + (change >= 0 ? " &a+" : " &c") + Txt.num(change * 100) + "%"));
		}
		return lines;
	}

	private static double dailyChange(Ticker ticker) {
		List<Candle> candles = MarketMakerService.stocks().history(ticker.symbol);
		Candle reference = candles.size() > CANDLES_PER_DAY ? candles.get(candles.size() - 1 - CANDLES_PER_DAY) : candles.get(0);
		return reference.open == 0 ? 0 : ticker.price / reference.open - 1;
	}

	private static String sparkline(Ticker ticker) {
		List<Candle> candles = MarketMakerService.stocks().history(ticker.symbol);
		int from = Math.max(0, candles.size() - 24 * CANDLES_PER_COLUMN);
		double low = Double.MAX_VALUE;
		double high = 0;
		for (int i = from; i < candles.size(); i += CANDLES_PER_COLUMN) {
			low = Math.min(low, candles.get(i).close);
			high = Math.max(high, candles.get(i).close);
		}
		StringBuilder line = new StringBuilder("&7");
		for (int i = from; i < candles.size(); i += CANDLES_PER_COLUMN) {
			int level = high == low ? 3 : (int) Math.round((candles.get(i).close - low) / (high - low) * 7);
			line.append(BLOCKS[level]);
		}
		return line.toString();
	}

	private static Item blockOf(Listing listing) {
		return listing.crypto() ? Items.AMETHYST_SHARD : Items.GOLD_INGOT;
	}

	enum Filter {
		ALL, STOCKS, CRYPTO
	}

	private static final class TickerList extends PagedMenu<Listing> {
		private final Filter filter;

		TickerList(ServerPlayer player, Filter filter) {
			super(player, filter == Filter.CRYPTO ? "&8Crypto" : filter == Filter.STOCKS ? "&8Stocks" : "&8Exchange", 4);
			this.filter = filter;
			autoRefresh(100);
		}

		@Override
		protected List<Listing> entries() {
			return Listings.ALL.stream().filter(l -> filter == Filter.ALL || l.crypto() == (filter == Filter.CRYPTO)).toList();
		}

		@Override
		protected Icon icon(Listing listing) {
			Ticker ticker = MarketMakerService.stocks().ticker(listing.symbol());
			double change = dailyChange(ticker);
			int held = Stocks.held(player.getUUID(), listing.symbol());
			return Icon.of(blockOf(listing)).name("&6" + listing.symbol() + " &7" + listing.name())
				.lore("&7Price &f" + Txt.num(ticker.price) + (change >= 0 ? " &a" + UP + " +" : " &c" + DOWN + " ") + Txt.num(change * 100) + "% today",
					sparkline(ticker), held > 0 ? "&7You hold &f" + Txt.num(held) : "&8Click to trade");
		}

		@Override
		protected void clicked(Listing listing, ClickType click) {
			new TickerMenu(player, listing).open();
		}

		@Override
		protected void draw() {
			super.draw();
			set(getHeight() * 9 - 8, Icon.of(Items.BOOK).name("&ePortfolio").lore("&7Your positions and profit"), () -> new Portfolio(player).open());
		}
	}

	private static final class TickerMenu extends Menu {
		private final Listing listing;

		TickerMenu(ServerPlayer player, Listing listing) {
			super(player, "&8" + listing.symbol() + " " + listing.name(), 6);
			this.listing = listing;
			autoRefresh(100);
		}

		private Ticker ticker() {
			return MarketMakerService.stocks().ticker(listing.symbol());
		}

		@Override
		protected void draw() {
			StockMarket market = MarketMakerService.stocks();
			Ticker ticker = ticker();
			double change = dailyChange(ticker);
			List<String> info = new ArrayList<>(List.of("&7Price &f" + Txt.num(ticker.price) + (change >= 0 ? " &a+" : " &c") + Txt.num(change * 100) + "%",
				"&7Buy at &6" + Txt.num(market.askPrice(listing.symbol())) + " &8| &7Sell at &6" + Txt.num(market.bidPrice(listing.symbol())), sparkline(ticker),
				"&7Driven by: &f" + listing.driver()));
			info.add(listing.weeklyYield() > 0 ? "&7Dividend &f" + Txt.num(listing.weeklyYield() * 100) + "% weekly, from the fee pool" : "&7No dividend");
			set(4, Icon.of(blockOf(listing)).name("&6" + listing.symbol()).lore(info));
			Stocks.Position position = Stocks.position(player.getUUID(), listing.symbol());
			if (position == null) {
				set(2, Icon.of(Items.BOOK).name("&ePosition").lore("&7You hold none"));
			} else {
				long value = market.quoteSell(listing.symbol(), position.shares, position.shares).coins();
				long profit = value - position.cost;
				set(2, Icon.of(Items.BOOK).name("&ePosition").lore("&7Shares &f" + Txt.num(position.shares), "&7Average cost &6" + Txt.num(position.cost / position.shares),
					"&7Worth now &6" + Txt.num(value), "&7Unrealised " + (profit >= 0 ? "&a+" : "&c") + Txt.num(profit)));
			}
			List<NewsItem> news = market.news.stream().filter(n -> n.symbol.equals(listing.symbol())).toList();
			set(6, Icon.of(Items.PAPER).name("&eLatest news").lore(news.isEmpty() ? "&7Nothing lately" : "&f" + news.get(news.size() - 1).headline));
			chart(market.history(listing.symbol()));
			set(36, Icon.of(Items.DYE.lime()).name("&aBuy").lore("&7Shows the cost before you confirm"));
			set(45, Icon.of(Items.DYE.red()).name("&cSell").lore("&7Shows the proceeds before you confirm"));
			for (int i = 0; i < PRESETS.length; i++) {
				int amount = PRESETS[i];
				set(37 + i, Icon.of(Items.CONCRETE.lime()).name("&aBuy " + amount).count(amount), () -> trade(true, amount));
				set(46 + i, Icon.of(Items.CONCRETE.red()).name("&cSell " + amount).count(amount), () -> trade(false, amount));
			}
			set(41, Icon.of(Items.NAME_TAG).name("&aBuy: custom amount"), () -> TextInput.askAmount(player, "&8Buy how many?", "1", n -> {
				trade(true, (int) Math.min(n, Integer.MAX_VALUE));
			}));
			set(50, Icon.of(Items.NAME_TAG).name("&cSell: custom amount"), () -> TextInput.askAmount(player, "&8Sell how many?", "1", n -> {
				trade(false, (int) Math.min(n, Integer.MAX_VALUE));
			}));
			set(51, Icon.of(Items.CONCRETE.orange()).name("&6Sell everything"), () -> trade(false, Stocks.held(player.getUUID(), listing.symbol())));
			set(52, Icon.of(Items.BOOK).name("&ePortfolio"), () -> new Portfolio(player).open());
			backButton(53);
		}

		/** Candles in groups, one column each: body in green (rose) or red (fell), thin grey wick above and below. */
		private void chart(List<Candle> candles) {
			int count = Math.min(9, (candles.size() + CANDLES_PER_COLUMN - 1) / CANDLES_PER_COLUMN);
			double[][] columns = new double[count][4];
			double low = Double.MAX_VALUE;
			double high = 0;
			for (int c = 0; c < count; c++) {
				int end = candles.size() - (count - 1 - c) * CANDLES_PER_COLUMN;
				int start = Math.max(0, end - CANDLES_PER_COLUMN);
				double[] column = {candles.get(start).open, Double.MAX_VALUE, 0, candles.get(end - 1).close};
				for (int i = start; i < end; i++) {
					column[1] = Math.min(column[1], candles.get(i).low);
					column[2] = Math.max(column[2], candles.get(i).high);
				}
				columns[c] = column;
				low = Math.min(low, column[1]);
				high = Math.max(high, column[2]);
			}
			double range = Math.max(1, high - low);
			for (int c = 0; c < count; c++) {
				double[] column = columns[c];
				int open = cell((column[0] - low) / range);
				int close = cell((column[3] - low) / range);
				int bottom = Math.min(open, close);
				int top = Math.max(open, close);
				boolean rose = column[3] >= column[0];
				for (int row = cell((column[1] - low) / range); row <= cell((column[2] - low) / range); row++) {
					boolean body = row >= bottom && row <= top;
					Item pane = body ? (rose ? Items.STAINED_GLASS_PANE.lime() : Items.STAINED_GLASS_PANE.red()) : Items.STAINED_GLASS_PANE.lightGray();
					set(27 - 9 * row + c, Icon.of(pane).name("&7Open " + Txt.num(column[0]) + " close " + Txt.num(column[3])).lore("&7Low " + Txt.num(column[1]), "&7High " + Txt.num(column[2])));
				}
			}
		}

		private static int cell(double share) {
			return Math.max(0, Math.min(2, (int) (share * 3)));
		}

		private void trade(boolean buy, int shares) {
			if (shares <= 0) {
				Txt.send(player, "&cYou hold none.");
				open();
				return;
			}
			Trade quote = buy ? Stocks.quoteBuy(player.getUUID(), listing.symbol(), shares) : Stocks.quoteSell(player.getUUID(), listing.symbol(), shares);
			if (quote.shares() == 0) {
				Txt.send(player, buy ? "&cNothing to buy: " + (Stocks.dailyLeft(listing, true) == 0 ? "the broker has sold all it will today." : "you cannot afford it or hold the most allowed.")
					: "&cNothing to sell: " + (Stocks.held(player.getUUID(), listing.symbol()) == 0 ? "you hold none." : "the broker cannot buy more today."));
				open();
				return;
			}
			double impact = MarketMakerService.CONFIG.stockImpact * 100 * quote.shares() / ticker().depth;
			List<String> lines = new ArrayList<>(List.of("&7Shares &f" + Txt.num(quote.shares()) + (quote.shares() < shares ? " &8(limit reached)" : ""),
				"&7Average price &6" + Txt.num((double) (buy ? quote.coins() - quote.fee() : quote.coins() + quote.fee()) / quote.shares()) + " &8(spread included)",
				"&7Fee &6" + Txt.num(quote.fee()), "&7Moves the price about &f" + Txt.num(impact) + "%"));
			lines.add((buy ? "&7You pay &6" : "&7You receive &6") + Txt.num(quote.coins()));
			Confirm.ask(player, "&8" + (buy ? "Buy " : "Sell ") + listing.symbol(), Icon.of(blockOf(listing)).name((buy ? "&aBuy " : "&cSell ") + listing.symbol()).lore(lines), () -> {
				Stocks.Outcome outcome = buy ? Stocks.buy(player.getUUID(), listing.symbol(), quote.shares()) : Stocks.sell(player.getUUID(), listing.symbol(), quote.shares());
				if (outcome.ok()) {
					Records.stockTrade(player);
				}
				Txt.send(player, outcome.ok() ? "&a" + (buy ? "Bought " : "Sold ") + "&f" + Txt.num(outcome.shares()) + " " + listing.symbol() + " &afor &6" + Txt.num(outcome.coins()) + "&a." : "&c" + outcome.error());
				open();
			});
		}
	}

	private record Holding(Listing listing, Stocks.Position position) {
	}

	private static final class Portfolio extends PagedMenu<Holding> {
		Portfolio(ServerPlayer player) {
			super(player, "&8Portfolio", 4);
		}

		@Override
		protected List<Holding> entries() {
			List<Holding> holdings = new ArrayList<>();
			for (Map.Entry<String, Stocks.Position> entry : Stocks.positions(player.getUUID()).entrySet()) {
				holdings.add(new Holding(Listings.get(entry.getKey()), entry.getValue()));
			}
			return holdings;
		}

		@Override
		protected Icon icon(Holding holding) {
			Stocks.Position position = holding.position();
			long value = MarketMakerService.stocks().quoteSell(holding.listing().symbol(), position.shares, position.shares).coins();
			long profit = value - position.cost;
			return Icon.of(blockOf(holding.listing())).name("&6" + holding.listing().symbol() + " &7" + Txt.num(position.shares) + " shares")
				.lore("&7Average cost &6" + Txt.num(position.cost / position.shares), "&7Worth now &6" + Txt.num(value),
					"&7Unrealised " + (profit >= 0 ? "&a+" : "&c") + Txt.num(profit));
		}

		@Override
		protected void clicked(Holding holding, ClickType click) {
			new TickerMenu(player, holding.listing()).open();
		}

		@Override
		protected void draw() {
			super.draw();
			set(getHeight() * 9 - 8, Icon.of(Items.GOLD_NUGGET).name("&7Purse &6" + Txt.num(Coins.purse(player.getUUID()))));
		}
	}
}
