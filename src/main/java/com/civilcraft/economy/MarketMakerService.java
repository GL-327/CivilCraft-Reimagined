package com.civilcraft.economy;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.bazaar.Bazaar;
import com.civilcraft.economy.bazaar.BazaarMenu;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.bazaar.Products.Category;
import com.civilcraft.economy.bazaar.Products.Product;
import com.civilcraft.economy.market.Fill;
import com.civilcraft.economy.market.MarketConfig;
import com.civilcraft.economy.market.MarketMaker;
import com.civilcraft.economy.market.MarketMaker.NpcTrader;
import com.civilcraft.economy.market.MarketMaker.Role;
import com.civilcraft.economy.market.StockMarket;
import com.civilcraft.economy.market.StockMarket.Event;
import com.civilcraft.economy.market.StockMarket.NewsItem;
import com.civilcraft.economy.market.StockMarket.Ticker;
import com.civilcraft.economy.stocks.Listings;
import com.civilcraft.economy.stocks.Listings.Listing;
import com.civilcraft.economy.stocks.Stocks;
import com.civilcraft.economy.stocks.StockMenus;
import com.civilcraft.politics.Perk;
import com.civilcraft.politics.Perks;
import com.civilcraft.world.station.NoticeBoard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Owns the NPC traders and the stock market, keeps them stepping on real time whoever is online, and is where other
 * features push external pressure on prices ({@link #addPressure}) and activity signals ({@link #signal}, {@link #pulse}).
 * Trader capital is real coins in treasury accounts, so everything an NPC pays or receives is on the ledger.
 */
public final class MarketMakerService {
	static class State {
		MarketMaker maker;
		StockMarket stocks;
		long marketStep;
		long stockStep;
		long marketClock;
		long stockClock;
		double treasuryRef;
		Map<String, Double> signals = new HashMap<>();
		/** Fair value of each product every ten minutes, newest last, for the Bazaar sparkline. */
		Map<String, List<Integer>> history = new HashMap<>();
	}

	public static final String HALDEN = "Halden & Sons";
	public static final String NYX = "Nyx Exchange";
	public static final long HALDEN_CAPITAL = 8_000_000;
	public static final long NYX_CAPITAL = 3_000_000;

	public static final long MARKET_MILLIS = 10_000;
	public static final long STOCK_MILLIS = 60_000;
	/** After downtime, at most this many steps are replayed; the rest of the gap is dropped. */
	public static final int MAX_MARKET_CATCH_UP = 120;
	public static final int MAX_STOCK_CATCH_UP = 30;
	private static final int PRICE_SAMPLE_STEPS = 60;
	private static final int HISTORY_POINTS = 48;
	private static final int DIVIDEND_STEPS = 10_080;
	private static final double SIGNAL_DECAY = 0.003;
	private static final double SIGNAL_MAX = 3;
	private static final int STEPS_PER_TICK = 1;

	private static final double BASE_HALF_SPREAD = 0.15;
	private static final double BASE_STOCK_HALF_SPREAD = 0.02;
	public static final MarketConfig CONFIG = tuned();
	static final JsonStore<State> STORE = JsonStore.open("markets.json", State.class, State::new);
	private static final List<Function<String, Double>> PRESSURE = new ArrayList<>();
	private static Set<String> pausedBidders = Set.of();

	public static LongSupplier clock = System::currentTimeMillis;
	public static RandomGenerator random = new Random();
	public static Consumer<String> announcer = Txt::broadcast;

	private MarketMakerService() {
	}

	/**
	 * Differences from the logic package's defaults: the Bazaar quotes 15% either side of fair value (85% / 115%, a
	 * round trip loses at least 30%), the traders' capital is a hard budget, stocks trade at a 2% spread with a 0.5%
	 * fee, and dividends are handled here (weekly, from the fee pool) so the logic's own are switched off per ticker.
	 */
	private static MarketConfig tuned() {
		MarketConfig cfg = new MarketConfig();
		cfg.halfSpread = BASE_HALF_SPREAD;
		cfg.coinRestockRate = 0;
		cfg.stockHalfSpread = BASE_STOCK_HALF_SPREAD;
		cfg.stockFeeBps = 50;
		return cfg;
	}

	public static void init() {
		Bazaar.notifier = MarketMakerService::tell;
		addPressure(MarketMakerService::scarcity);
		BazaarMenu.init();
		StockMenus.init();
		NoticeBoard.addLine(30, MarketMakerService::newsLine);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			ready();
			Tasks.every(20, MarketMakerService::tick);
			Tasks.every(200, () -> signal("activity", Math.max(0.5, Math.min(2, server.getPlayerList().getPlayerCount() / 6.0))));
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> blockBroken(state));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer) {
				pulse("deaths", 0.03);
			}
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("market").requires(Perms.admin())
				.then(Commands.literal("status").executes(c -> status(c.getSource())))
				.then(Commands.literal("step").then(Commands.argument("n", IntegerArgument.integer(1, 5_000))
					.executes(c -> {
						step(IntegerArgument.getInteger(c, "n"));
						c.getSource().sendSystemMessage(Component.literal("Stepped."));
						return 1;
					})))
				.then(Commands.literal("shock").then(Commands.argument("target", StringArgument.word())
					.then(Commands.argument("percent", DoubleArgument.doubleArg(-90, 500)).executes(c -> {
						c.getSource().sendSystemMessage(Component.literal(shock(StringArgument.getString(c, "target"),
							DoubleArgument.getDouble(c, "percent"))));
						return 1;
					})))))));
	}

	private static void blockBroken(BlockState state) {
		if (state.is(BlockTags.ORES)) {
			pulse("ore_mined", 0.0002);
		} else if (state.is(BlockTags.LOGS)) {
			pulse("logs_broken", 0.0002);
		} else if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
			pulse("crops_harvested", 0.0004);
		}
	}

	/** Loads or builds the markets and funds the traders the first time. Call once the stores are loaded. */
	public static void ready() {
		State s = STORE.get();
		if (s.maker == null) {
			build(s);
		}
		// A market read from its file has no settings until it is bound, and taking something in needs them.
		s.maker.bind(CONFIG);
		stock(s.maker);
		s.stocks.bind(CONFIG);
		long now = clock.getAsLong();
		if (s.marketClock == 0) {
			s.marketClock = now;
			s.stockClock = now;
		}
		STORE.markDirty();
	}

	private static void build(State s) {
		MarketMaker maker = new MarketMaker(CONFIG);
		stock(maker);
		trader(maker, "Odile Fenwright", Role.MERCHANT, 5_000_000);
		trader(maker, "Bram Coldhammer", Role.CRAFTER, 2_000_000, ids(Category.MINING, Category.REFINED));
		trader(maker, "Mother Pell", Role.CRAFTER, 1_500_000, ids(Category.FARMING));
		List<String> fish = new ArrayList<>(List.of("enchanted_cod", "enchanted_salmon", "brine_scale", "magma_scale"));
		trader(maker, "Tamsin Reed", Role.CRAFTER, 1_000_000, fish.toArray(String[]::new));
		trader(maker, "Kael Vantor", Role.MERCHANT, 4_000_000, ids(Category.SLAYER));
		s.maker = maker;

		StockMarket stocks = new StockMarket(CONFIG);
		for (Listing listing : Listings.ALL) {
			Ticker ticker = stocks.addTicker(listing.symbol(), listing.name(), listing.crypto(), false, listing.base(),
				listing.crypto() ? Listings.CRYPTO_DEPTH : Listings.STOCK_DEPTH,
				listing.crypto() ? Listings.CRYPTO_MAX_POSITION : Listings.STOCK_MAX_POSITION);
			ticker.weight(listing.signal(), listing.elasticity());
			if (listing.crypto()) {
				ticker.halfSpread = 0.05;
				ticker.feeBps = 100;
			}
		}
		s.stocks = stocks;
		npcAccount(HALDEN).give(HALDEN_CAPITAL, Reason.ADMIN, "npc capital");
		npcAccount(NYX).give(NYX_CAPITAL, Reason.ADMIN, "npc capital");
	}

	/** Takes in what the market does not sell yet. A world that was saved before something was added to the mod has never heard of it. */
	private static void stock(MarketMaker maker) {
		for (Product product : Products.all()) {
			if (!maker.sells(product.id())) {
				maker.addProduct(product.id(), product.base(), (int) Math.max(1, Math.min(CONFIG.maxLevelSize, Math.round(product.dailyVolume() / 8))));
			}
		}
	}

	private static void trader(MarketMaker maker, String name, Role role, long capital, String... products) {
		maker.addTrader(name, role, capital, products);
		npcAccount(name).give(capital, Reason.ADMIN, "npc capital");
	}

	private static String[] ids(Category... categories) {
		List<Category> wanted = List.of(categories);
		return Products.all().stream().filter(p -> wanted.contains(p.category())).map(Product::id).toArray(String[]::new);
	}

	public static MarketMaker maker() {
		return STORE.get().maker;
	}

	public static StockMarket stocks() {
		return STORE.get().stocks;
	}

	public static long marketStep() {
		return STORE.get().marketStep;
	}

	public static List<Integer> history(String product) {
		return STORE.get().history.getOrDefault(product, List.of());
	}

	public static Treasury npcAccount(String name) {
		return Treasury.account("npc:" + name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_"));
	}

	public static Treasury npcAccount(UUID trader) {
		for (NpcTrader candidate : maker().traders) {
			if (candidate.id.equals(trader)) {
				return npcAccount(candidate.name);
			}
		}
		throw new IllegalStateException("Unknown trader " + trader);
	}

	/**
	 * Seasons, wars and crises call this at startup with a function from product id to the multiplier they put on its
	 * anchor price (1 = no effect). The market maker reads every source on every step.
	 */
	public static void addPressure(Function<String, Double> source) {
		PRESSURE.add(source);
	}

	/** Scales the Bazaar and stock spreads (2 doubles them); 1 restores the normal ones. A Market Panic uses it. */
	public static void setSpreadMultiplier(double multiplier) {
		double factor = Math.max(1, multiplier);
		CONFIG.halfSpread = BASE_HALF_SPREAD * factor;
		CONFIG.stockHalfSpread = BASE_STOCK_HALF_SPREAD * factor;
	}

	/** The named traders stop posting bids, so the floor they give a product's price is gone. An empty set puts them back. */
	public static void pauseBids(Set<String> traderNames) {
		pausedBidders = Set.copyOf(traderNames);
	}

	/** Test hook: forget every pressure source, including the built-in scarcity one. */
	static void clearPressure() {
		PRESSURE.clear();
	}

	/** Sets an activity ratio for the stocks: 1 is normal, 2 is twice the usual. Names are in {@link Listings}. */
	public static void signal(String name, double ratio) {
		STORE.get().signals.put(name, Math.max(0.2, Math.min(SIGNAL_MAX, ratio)));
		STORE.markDirty();
	}

	/** Adds one event's worth of activity to a signal; it fades back to normal over a few hours. */
	public static void pulse(String name, double amount) {
		signal(name, STORE.get().signals.getOrDefault(name, 1.0) + amount);
	}

	/** Runs the steps that are due; a few per call so a long gap does not stall one tick. */
	public static void tick() {
		run(STEPS_PER_TICK);
	}

	/** Runs every due step, after trimming the gap to the catch-up limit. */
	static void catchUp() {
		run(Integer.MAX_VALUE);
	}

	private static void run(int most) {
		State s = STORE.get();
		if (s.maker == null) {
			return;
		}
		long now = clock.getAsLong();
		s.marketClock = Math.max(s.marketClock, now - MAX_MARKET_CATCH_UP * MARKET_MILLIS);
		s.stockClock = Math.max(s.stockClock, now - MAX_STOCK_CATCH_UP * STOCK_MILLIS);
		boolean stepped = false;
		for (int i = 0; i < most && now - s.marketClock >= MARKET_MILLIS; i++) {
			marketStep(s);
			s.marketClock += MARKET_MILLIS;
			stepped = true;
		}
		for (int i = 0; i < most && now - s.stockClock >= STOCK_MILLIS; i++) {
			stockStep(s);
			s.stockClock += STOCK_MILLIS;
			stepped = true;
		}
		if (stepped) {
			STORE.markDirty();
		}
	}

	/** Admin: advances both markets, ignoring the clock. */
	public static void step(int n) {
		State s = STORE.get();
		for (int i = 0; i < n; i++) {
			marketStep(s);
			if (i % 6 == 5) {
				stockStep(s);
			}
		}
		STORE.markDirty();
	}

	private static void marketStep(State s) {
		int fee = (int) Math.round(CONFIG.bazaarTaxBps * Perks.multiplier(Perk.TRADE_ACCORD));
		Map<String, Double> anchors = new HashMap<>();
		for (Product product : Products.all()) {
			s.maker.book(product.id()).feeBps = fee;
			double multiplier = 1;
			for (Function<String, Double> source : PRESSURE) {
				multiplier *= source.apply(product.id());
			}
			anchors.put(product.id(), multiplier);
		}
		s.maker.bidsPaused = pausedBidders;
		List<Fill> fills = s.maker.step(++s.marketStep, anchors, random);
		Bazaar.settle(fills);
		if (s.marketStep % PRICE_SAMPLE_STEPS == 0) {
			for (Product product : Products.all()) {
				List<Integer> points = s.history.computeIfAbsent(product.id(), id -> new ArrayList<>());
				points.add((int) Math.round(s.maker.fairValue(product.id())));
				if (points.size() > HISTORY_POINTS) {
					points.remove(0);
				}
			}
			Bazaar.prune();
			Stocks.prune();
		}
	}

	private static void stockStep(State s) {
		s.signals.replaceAll((name, ratio) -> 1 + (ratio - 1) * (1 - SIGNAL_DECAY));
		long treasury = Treasury.national().balance();
		s.treasuryRef = s.treasuryRef == 0 ? treasury : s.treasuryRef + (treasury - s.treasuryRef) / DIVIDEND_STEPS;
		s.signals.put("treasury", s.treasuryRef > 0 ? Math.max(0.2, Math.min(SIGNAL_MAX, treasury / s.treasuryRef)) : 1.0);
		for (Event event : s.stocks.step(++s.stockStep, s.signals, random)) {
			announcer.accept("&6Market &8» &f" + event.headline());
		}
		if (s.stockStep % DIVIDEND_STEPS == 0) {
			long paid = Stocks.payDividends();
			if (paid > 0) {
				announcer.accept("&6Market &8» &fDividends paid: &6" + Txt.num(paid) + " &fcoins from the Exchange Fee Pool.");
			}
		}
	}

	/** Few items sold to the market lately means scarcity (up to +8% on the anchor); a glut of sales weighs it down. */
	private static double scarcity(String product) {
		double expected = 3 * Math.max(1, Products.get(product).dailyVolume());
		double ratio = Math.min(2, Bazaar.soldRecently(product, 3) / expected);
		return 1 + 0.08 * (1 - ratio);
	}

	private static Component newsLine() {
		List<NewsItem> news = stocks().news;
		return Txt.of(news.isEmpty() ? "&7Market quiet" : "&6Market &f" + news.get(news.size() - 1).headline);
	}

	private static void tell(UUID player, String text) {
		ServerPlayer online = Tasks.server().getPlayerList().getPlayer(player);
		if (online != null) {
			Txt.send(online, text);
		}
	}

	private static int status(net.minecraft.commands.CommandSourceStack source) {
		State s = STORE.get();
		long lag = Math.max(0, clock.getAsLong() - s.marketClock) / MARKET_MILLIS;
		source.sendSystemMessage(Txt.of("&6Market step " + s.marketStep + " &7(behind by " + lag + "), stock step " + s.stockStep));
		for (NpcTrader trader : s.maker.traders) {
			int items = trader.inventory.values().stream().mapToInt(Integer::intValue).sum();
			source.sendSystemMessage(Txt.of("&f" + trader.name + " &7coins " + Txt.compact(trader.coins) + ", account "
				+ Txt.compact(npcAccount(trader.name).balance()) + ", " + Txt.num(items) + " items"));
		}
		source.sendSystemMessage(Txt.of("&f" + HALDEN + " &7account " + Txt.compact(npcAccount(HALDEN).balance())
			+ "&8, &f" + NYX + " &7" + Txt.compact(npcAccount(NYX).balance()) + "&8, &fFee pool &7" + Txt.compact(Stocks.pool().balance())));
		List<Product> far = new ArrayList<>(Products.all());
		far.sort((a, b) -> Double.compare(Math.abs(s.maker.fairValue(b.id()) / b.base() - 1), Math.abs(s.maker.fairValue(a.id()) / a.base() - 1)));
		for (Product product : far.subList(0, 5)) {
			source.sendSystemMessage(Txt.of("&7Fair " + product.id() + " &f" + Txt.num(s.maker.fairValue(product.id())) + " &8(base " + Txt.num(product.base()) + ")"));
		}
		for (Ticker ticker : s.stocks.tickers) {
			source.sendSystemMessage(Txt.of("&7" + ticker.symbol + " &f" + Txt.num(ticker.price) + " &8fundamental " + Txt.num(ticker.fundamental)));
		}
		return 1;
	}

	/** Moves a product's fair value or a ticker's price by a percentage. Returns what happened. */
	public static String shock(String target, double percent) {
		State s = STORE.get();
		double factor = 1 + percent / 100;
		for (Product product : Products.all()) {
			if (product.id().equals(target)) {
				s.maker.products.get(target).fair *= factor;
				STORE.markDirty();
				return product.id() + " fair value is now " + Txt.num(s.maker.fairValue(target));
			}
		}
		Ticker ticker = s.stocks.ticker(target.toUpperCase(Locale.ROOT));
		if (ticker == null) {
			return "Unknown product or ticker " + target;
		}
		ticker.price = Math.max(ticker.basePrice * 0.1, ticker.price * factor);
		STORE.markDirty();
		return ticker.symbol + " is now " + Txt.num(ticker.price);
	}
}
