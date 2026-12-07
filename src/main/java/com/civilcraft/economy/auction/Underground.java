package com.civilcraft.economy.auction;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.market.CollectorLot;
import com.civilcraft.economy.market.CollectorLot.Collector;
import com.civilcraft.economy.market.CollectorLot.NpcBid;
import com.civilcraft.economy.market.MarketConfig;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import java.util.random.RandomGenerator;

/**
 * The scheduled live auction: the rules, the clock and the money. One session sells a short list of lots, one at a
 * time, to whoever bids most; the Collectors' Circle bid too, so a lot sells near its fair value however few players
 * are in the room. What the room sees and hears is a {@link Listener}.
 *
 * Time is counted in steps of one second since the session began and is derived from the clock on every call, so a
 * restart simply carries on from the right step. Player bids are held in the "underground" treasury account while
 * they lead; a winning player's coins are destroyed, a winning collector's coins are destroyed from its own budget
 * account, and the item goes to the player's claims box or is gone for good.
 */
public final class Underground {
	public static final class Lot {
		public String item;
		public String name;
		public int count;
		/** What the whole lot is worth; the reserve and the collectors' valuations come from it. */
		public long fair;
	}

	public static final class Session {
		public long startedAt;
		public long step;
		/** The session stops opening lots at this step. */
		public long endStep;
		public List<Lot> lots = new ArrayList<>();
		public int next;
		public Lot lot;
		public CollectorLot bidding;
		public String leaderName;
		public long nextLotStep;

		public long remaining() {
			return bidding == null ? 0 : Math.max(0, bidding.endStep - step);
		}
	}

	static class State {
		boolean placed;
		String dimension;
		int x;
		int y;
		int z;
		/** The scheduled start that was last started or skipped. */
		long handled;
		long announcedAt;
		int announcedMinutes = Integer.MAX_VALUE;
		String budgetMonth = "";
		Session session;
	}

	/** One collector of the Circle: its name and how much it may spend in a month. */
	public record Circle(String name, ToLongFunction<Config> budget) {
		public Treasury account() {
			return MarketMakerService.npcAccount(name);
		}
	}

	/** What the room sees: the lot on display, bids, calls and the hammer. Every method may be left out. */
	public interface Listener {
		default void opened(Session session) {
		}

		default void bid(Session session, String who, long amount, boolean collector) {
		}

		/** 1 for going once, 2 for going twice. */
		default void call(Session session, int number) {
		}

		default void closed(Session session, Lot lot, CollectorLot.Sale sale, String winner) {
		}

		/** Every step while a lot is up. */
		default void tick(Session session) {
		}

		default void ended() {
		}
	}

	public static final List<Circle> CIRCLE = List.of(
		new Circle("Varra", cfg -> cfg.undergroundBudgetVarra),
		new Circle("Ostrin", cfg -> cfg.undergroundBudgetOstrin),
		new Circle("Pell-Moreau", cfg -> cfg.undergroundBudgetPellMoreau));
	public static final MarketConfig CONFIG = tuned();
	public static final int LOT_STEPS = 180;
	/** Pause between a hammer and the next lot. */
	public static final int BREAK_STEPS = 12;
	static final Treasury ESCROW = Treasury.account("underground");
	private static final int INTRO_STEPS = 10;
	private static final int MAX_CATCH_UP = 60;
	private static final long LATE_START_MILLIS = 10 * 60_000L;
	private static final JsonStore<State> STORE = JsonStore.open("underground.json", State.class, State::new);

	public static LongSupplier clock = System::currentTimeMillis;
	public static RandomGenerator random = new Random();
	public static ZoneId zone = ZoneId.systemDefault();
	public static Listener listener = new Listener() {
	};
	public static Consumer<String> announcer = Txt::broadcast;

	private Underground() {
	}

	/** 5% minimum raise, +30 s on any bid in the last 30 s, a 60% reserve and collector limits of 70 to 110% of fair value. */
	private static MarketConfig tuned() {
		MarketConfig cfg = new MarketConfig();
		cfg.incrementBandUpTo = new long[] {Long.MAX_VALUE};
		cfg.incrementBps = new int[] {500};
		cfg.snipeWindowSteps = 30;
		cfg.snipeExtendSteps = 30;
		cfg.maxExtensions = 20;
		cfg.collectorCount = CIRCLE.size();
		cfg.startPriceShare = 0.60;
		cfg.minValuation = 0.70;
		cfg.maxValuation = 1.10;
		cfg.collectorMinPace = 3;
		cfg.collectorMaxPace = 9;
		return cfg;
	}

	static State state() {
		return STORE.get();
	}

	public static Session session() {
		return STORE.get().session;
	}

	public static boolean live() {
		return STORE.get().session != null;
	}

	public static boolean placed() {
		return STORE.get().placed;
	}

	public static void setStage(String dimension, int x, int y, int z) {
		State state = STORE.get();
		state.placed = true;
		state.dimension = dimension;
		state.x = x;
		state.y = y;
		state.z = z;
		STORE.markDirty();
	}

	/** Opens a session with these lots. Null on success, else why not. */
	public static String start(List<Lot> lots) {
		State state = STORE.get();
		if (state.session != null) {
			return "An Underground Auction is already running.";
		}
		if (lots.isEmpty()) {
			return "There are no lots to sell.";
		}
		long now = clock.getAsLong();
		refreshBudgets(now);
		Session session = new Session();
		session.startedAt = now;
		session.endStep = Config.get().undergroundMinutes * 60L;
		session.lots = new ArrayList<>(lots);
		session.nextLotStep = INTRO_STEPS;
		state.session = session;
		STORE.markDirty();
		return null;
	}

	/** Ends the session now, returning the leader's coins. */
	public static void abort() {
		Session session = STORE.get().session;
		if (session == null) {
			return;
		}
		if (session.bidding != null && session.bidding.leader != null) {
			refund(session.bidding.leader, session.bidding.currentBid, "auction cancelled");
		}
		finish();
	}

	/** Runs every step that has passed since the last call, a bounded number at a time after a long pause. */
	public static void advance() {
		Session session = STORE.get().session;
		if (session == null) {
			return;
		}
		long target = (clock.getAsLong() - session.startedAt) / 1000;
		for (int done = 0; session.step < target && done < MAX_CATCH_UP; done++) {
			session.step++;
			stepOnce(session);
			if (STORE.get().session == null) {
				return;
			}
		}
		STORE.markDirty();
	}

	/** A player's bid. Whether they stand in the room is for the caller to check. Null on success, else why not. */
	public static String bid(UUID player, String name, long amount) {
		Session session = STORE.get().session;
		if (session == null || session.bidding == null) {
			return "Nothing is up for bid right now.";
		}
		CollectorLot lot = session.bidding;
		long step = (clock.getAsLong() - session.startedAt) / 1000;
		if (lot.isOver(step)) {
			return "The hammer is falling.";
		}
		long lowest = lot.minNextBid(CONFIG);
		if (amount < lowest) {
			return "The lowest bid is " + Txt.num(lowest) + ".";
		}
		boolean raise = player.equals(lot.leader);
		long extra = raise ? amount - lot.currentBid : amount;
		if (!Funds.lock(ESCROW, player, extra, "bid " + session.lot.name)) {
			return "You need " + Txt.num(extra) + " coins in your purse or bank.";
		}
		CollectorLot.BidResult result = lot.bid(CONFIG, player, amount, step);
		if (result.rejected() != null) {
			refund(player, extra, "bid refused");
			return result.rejected();
		}
		if (result.outbid() != null && !raise) {
			refund(result.outbid(), result.outbidAmount(), "outbid");
		}
		session.leaderName = name;
		STORE.markDirty();
		listener.bid(session, name, amount, false);
		return null;
	}

	private static void stepOnce(Session session) {
		long step = session.step;
		if (session.bidding == null) {
			if (step >= session.nextLotStep) {
				if (session.next < session.lots.size() && step < session.endStep) {
					open(session);
				} else {
					finish();
				}
			}
			return;
		}
		CollectorLot lot = session.bidding;
		NpcBid raised = lot.advance(CONFIG, step, random);
		if (raised != null) {
			if (raised.outbid() != null) {
				refund(raised.outbid(), raised.outbidAmount(), "outbid by " + raised.collector());
			}
			session.leaderName = null;
			listener.bid(session, raised.collector(), raised.amount(), true);
		}
		long left = lot.endStep - step;
		if (left == 20) {
			listener.call(session, 1);
		} else if (left == 10) {
			listener.call(session, 2);
		}
		if (left <= 0) {
			close(session);
		} else {
			listener.tick(session);
		}
	}

	private static void open(Session session) {
		Lot lot = session.lots.get(session.next++);
		CollectorLot bidding = CollectorLot.open(CONFIG, "lot" + session.next, lot.fair, session.step, LOT_STEPS, random);
		for (int i = 0; i < bidding.collectors.size(); i++) {
			Collector collector = bidding.collectors.get(i);
			Circle circle = CIRCLE.get(i);
			collector.name = circle.name();
			// A collector never bids more than its account holds, so a broke one just sits out.
			collector.valuation = Math.min(collector.valuation, circle.account().balance());
			collector.retired = collector.valuation < bidding.startPrice;
		}
		session.lot = lot;
		session.bidding = bidding;
		session.leaderName = null;
		STORE.markDirty();
		listener.opened(session);
	}

	private static void close(Session session) {
		CollectorLot.Sale sale = session.bidding.sale();
		Lot lot = session.lot;
		String winner = null;
		if (sale.player() != null) {
			ESCROW.take(sale.price(), Reason.AUCTION_FEE, "underground " + lot.name);
			AuctionHouse.addItem(sale.player(), lot.item);
			winner = session.leaderName;
		} else if (sale.collector() != null) {
			Circle circle = circle(sale.collector());
			circle.account().take(sale.price(), Reason.AUCTION_FEE, "underground " + lot.name);
			winner = sale.collector();
		}
		session.bidding = null;
		session.nextLotStep = session.step + BREAK_STEPS;
		STORE.markDirty();
		listener.closed(session, lot, sale, winner);
	}

	private static void finish() {
		STORE.get().session = null;
		STORE.markDirty();
		listener.ended();
	}

	private static void refund(UUID player, long amount, String note) {
		if (!ESCROW.payTo(player, amount, Reason.AUCTION, note) && ESCROW.transferTo(AuctionHouse.ESCROW, amount, Reason.AUCTION, note)) {
			AuctionHouse.addRefund(player, amount);
		}
	}

	private static Circle circle(String name) {
		for (Circle circle : CIRCLE) {
			if (circle.name().equals(name)) {
				return circle;
			}
		}
		throw new IllegalArgumentException("Unknown collector " + name);
	}

	/** At the start of each month the collectors' purses are reset: what they did not spend lapses. */
	static void refreshBudgets(long now) {
		State state = STORE.get();
		String month = YearMonth.from(Instant.ofEpochMilli(now).atZone(zone)).toString();
		if (month.equals(state.budgetMonth)) {
			return;
		}
		for (Circle circle : CIRCLE) {
			Treasury account = circle.account();
			if (account.balance() > 0) {
				account.take(account.balance(), Reason.ADMIN, "monthly budget lapsed");
			}
			account.give(circle.budget().applyAsLong(Config.get()), Reason.ADMIN, "monthly budget");
		}
		state.budgetMonth = month;
		STORE.markDirty();
	}

	/** Once a second: runs the session if there is one, otherwise announces and starts the next scheduled event. */
	public static void tick(Supplier<List<Lot>> lots) {
		advance();
		State state = STORE.get();
		if (state.session != null || !state.placed) {
			return;
		}
		long now = clock.getAsLong();
		if (state.handled == 0) {
			state.handled = now;
			STORE.markDirty();
		}
		ZonedDateTime next = nextStart(Instant.ofEpochMilli(state.handled).atZone(zone), Config.get().undergroundSchedule);
		if (next == null) {
			return;
		}
		long at = next.toInstant().toEpochMilli();
		if (now < at) {
			announce(state, at, now, next);
			return;
		}
		state.handled = at;
		STORE.markDirty();
		if (now - at <= LATE_START_MILLIS) {
			start(lots.get());
			announcer.accept("&6&lThe Underground Auction is open! &7Head down to the vault beneath the Capitol market.");
		}
	}

	/** The first scheduled time after {@code after}. Slots read "WED 20:00"; unreadable ones are ignored, null if none is left. */
	public static ZonedDateTime nextStart(ZonedDateTime after, List<String> slots) {
		ZonedDateTime best = null;
		for (String slot : slots) {
			String[] parts = slot.trim().split("\\s+");
			if (parts.length != 2) {
				continue;
			}
			try {
				DayOfWeek day = DayOfWeek.valueOf(switch (parts[0].toUpperCase(Locale.ROOT).substring(0, 3)) {
					case "MON" -> "MONDAY";
					case "TUE" -> "TUESDAY";
					case "WED" -> "WEDNESDAY";
					case "THU" -> "THURSDAY";
					case "FRI" -> "FRIDAY";
					case "SAT" -> "SATURDAY";
					case "SUN" -> "SUNDAY";
					default -> throw new IllegalArgumentException(parts[0]);
				});
				LocalTime time = LocalTime.parse(parts[1]);
				ZonedDateTime candidate = after.with(time).with(TemporalAdjusters.nextOrSame(day));
				if (!candidate.isAfter(after)) {
					candidate = candidate.plusWeeks(1).with(time);
				}
				if (best == null || candidate.isBefore(best)) {
					best = candidate;
				}
			} catch (RuntimeException e) {
				continue;
			}
		}
		return best;
	}

	/** The next scheduled start, or null with no stage or no readable schedule. */
	public static ZonedDateTime upcoming() {
		State state = STORE.get();
		if (!state.placed) {
			return null;
		}
		long from = state.handled == 0 ? clock.getAsLong() : state.handled;
		return nextStart(Instant.ofEpochMilli(from).atZone(zone), Config.get().undergroundSchedule);
	}

	/** One chat line when the next closing-in announcement time has passed, each only once per event. */
	private static void announce(State state, long at, long now, ZonedDateTime when) {
		int due = Integer.MAX_VALUE;
		for (int minutes : Config.get().undergroundAnnounceMinutes) {
			if (now >= at - minutes * 60_000L) {
				due = Math.min(due, minutes);
			}
		}
		if (due == Integer.MAX_VALUE || state.announcedAt == at && due >= state.announcedMinutes) {
			return;
		}
		state.announcedAt = at;
		state.announcedMinutes = due;
		STORE.markDirty();
		long left = Math.max(1, (at - now) / 60_000);
		announcer.accept("&6Underground Auction &7opens at &f" + when.format(DateTimeFormatter.ofPattern("EEE HH:mm"))
			+ " &7(in " + left + " min). Rare components, sold to the room.");
	}

	/** The minimum bid on the lot in play, for menus. */
	public static long minNextBid() {
		Session session = STORE.get().session;
		return session == null || session.bidding == null ? 0 : session.bidding.minNextBid(CONFIG);
	}

}
