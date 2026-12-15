package com.civilcraft.economy.auction;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.bazaar.Products.Product;
import com.civilcraft.economy.market.AuctionRules;
import com.civilcraft.economy.market.ConsignmentBoard;
import com.civilcraft.economy.market.ConsignmentBoard.Candidate;
import com.civilcraft.economy.market.MarketConfig;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.mobs.Loot;
import com.civilcraft.politics.Taxes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.random.RandomGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;

/**
 * The player auction house. A listing holds one item stack (as {@link StackCodec} text) and is exactly one of buy-it-now
 * or a timed auction. Bid coins sit in the "auction" treasury account together with finished sales until they are
 * claimed, so the account always equals the standing bids plus the coins in claims. Items move between a listing, a
 * claims box and a player's inventory, never two at once: the menu takes the item before calling {@link #list}, and
 * a finished or cancelled listing hands its item to a claim in the same step it disappears.
 */
public final class AuctionHouse {
	public static final int[] HOURS = {6, 12, 24, 48};
	public static final long MAX_PRICE = 1_000_000_000_000L;

	public enum Category {
		WEAPONS("Weapons"), ARMOR("Armor"), TOOLS("Tools"), RELICS("Relics and pets"), BOOKS("Books"), MATERIALS("Materials"), OTHER("Other");

		public final String label;

		Category(String label) {
			this.label = label;
		}

		public static Category of(ItemStack stack) {
			CustomItem custom = CustomItems.of(stack);
			if (custom == null) {
				return OTHER;
			}
			return switch (custom.kind()) {
				case SWORD, DAGGER, SPEAR, AXE, MACE, BOW, STAFF -> WEAPONS;
				case HELMET, CHESTPLATE, LEGGINGS, BOOTS -> ARMOR;
				case PICKAXE, TOOL_AXE, HOE, SHOVEL, FISHING_ROD -> TOOLS;
				case RELIC, PET -> RELICS;
				case MATERIAL -> custom.id().startsWith("enchant_book") ? BOOKS : MATERIALS;
				default -> OTHER;
			};
		}
	}

	public static final class Listing {
		public long id;
		/** Null for an NPC consignment. */
		public UUID seller;
		public String sellerName;
		/** Id on the {@link ConsignmentBoard} for NPC listings, else 0. */
		public long consignment;
		public String item;
		public String name;
		public Category category;
		public int count;
		public boolean auction;
		/** The buy-it-now price, or the opening bid of an auction. */
		public long price;
		public long bid;
		public UUID bidder;
		public String bidderName;
		public int bids;
		public long created;
		public long endsAt;
		public int extensions;

		public boolean npc() {
			return seller == null;
		}

		/** What the item costs right now. */
		public long current() {
			return bid > 0 ? bid : price;
		}

		public long minNextBid() {
			return AuctionRules.minNextBid(CONFIG, price, bid);
		}
	}

	/** Everything owed to one player. Refunds are untaxed, proceeds pay the sales tax when collected. */
	public static final class Claim {
		public long refund;
		public long proceeds;
		public List<String> items = new ArrayList<>();

		public boolean isEmpty() {
			return refund == 0 && proceeds == 0 && items.isEmpty();
		}
	}

	public record Paid(long refund, long proceeds, long tax) {
		public long total() {
			return refund + proceeds - tax;
		}
	}

	/** An item ready to list: the text form plus what the browser needs to show and filter it. */
	public record Packed(String item, String name, Category category, int count) {
	}

	static class State {
		long nextId = 1;
		List<Listing> listings = new ArrayList<>();
		Map<UUID, Claim> claims = new HashMap<>();
		ConsignmentBoard board = new ConsignmentBoard();
	}

	/** Increments follow the shared band table; the anti-snipe window is minutes here rather than seconds. */
	public static final MarketConfig CONFIG = tuned();
	static final Treasury ESCROW = Treasury.account("auction");
	private static final JsonStore<State> STORE = JsonStore.open("auctions.json", State.class, State::new);
	private static final long SNIPE_STEP_MILLIS = 1_000;
	private static final long BOARD_STEP_MILLIS = 10_000;

	public static LongSupplier clock = System::currentTimeMillis;
	public static RandomGenerator random = new Random();
	/** Tells a player something happened to a listing of theirs; the server wires this up. */
	public static BiConsumer<UUID, String> notifier = (player, text) -> {
	};
	/** Turns a board listing into a real item; tests replace it. */
	static Function<ConsignmentBoard.Listing, Packed> packer = AuctionHouse::pack;

	private AuctionHouse() {
	}

	private static MarketConfig tuned() {
		MarketConfig cfg = new MarketConfig();
		cfg.snipeWindowSteps = 300;
		cfg.snipeExtendSteps = 300;
		cfg.maxExtensions = 20;
		return cfg;
	}

	public static List<Listing> active() {
		return List.copyOf(STORE.get().listings);
	}

	public static Listing find(long id) {
		for (Listing listing : STORE.get().listings) {
			if (listing.id == id) {
				return listing;
			}
		}
		return null;
	}

	public static int activeCount(UUID seller) {
		int count = 0;
		for (Listing listing : STORE.get().listings) {
			if (seller.equals(listing.seller)) {
				count++;
			}
		}
		return count;
	}

	public static long listingFee(long price) {
		return AuctionRules.listingFee(price, Config.get().auctionListingFeeBps, Config.get().auctionMinListingFee);
	}

	public static long saleFee(long price) {
		return AuctionRules.salesTax(price, Config.get().auctionSaleFeeBps);
	}

	public static Claim claim(UUID player) {
		Claim claim = STORE.get().claims.get(player);
		return claim == null ? new Claim() : claim;
	}

	/** The caller has already taken the item out of the player's hands. Returns an error to show, or null; an error leaves the item with the caller. */
	public static String list(UUID seller, String sellerName, Packed packed, boolean auction, long price, int hours) {
		if (price < 1 || price > MAX_PRICE) {
			return "Enter a price between 1 and " + MAX_PRICE + ".";
		}
		if (Arrays.stream(HOURS).noneMatch(allowed -> allowed == hours)) {
			return "Pick a duration of 6, 12, 24 or 48 hours.";
		}
		int limit = Config.get().auctionMaxListings;
		if (activeCount(seller) >= limit) {
			return "You already have " + limit + " active listings.";
		}
		long fee = listingFee(price);
		if (!Funds.fee(seller, fee, "listing fee")) {
			return "The listing fee is " + fee + " coins.";
		}
		long now = clock.getAsLong();
		Listing listing = newListing(packed, auction, price, now + hours * 3_600_000L);
		listing.seller = seller;
		listing.sellerName = sellerName;
		return null;
	}

	/** Outbids the current leader. A leader may raise their own bid; only the difference is locked. */
	public static String bid(UUID bidder, String bidderName, long id, long amount) {
		Listing listing = find(id);
		long now = clock.getAsLong();
		if (listing == null || !listing.auction || now >= listing.endsAt) {
			return "That auction is over.";
		}
		if (bidder.equals(listing.seller)) {
			return "You cannot bid on your own listing.";
		}
		long lowest = listing.minNextBid();
		if (amount < lowest) {
			return "The lowest bid is " + lowest + " coins.";
		}
		boolean raise = bidder.equals(listing.bidder);
		long extra = raise ? amount - listing.bid : amount;
		if (!Funds.lock(ESCROW, bidder, extra, "bid " + id)) {
			return "You need " + extra + " coins in your purse or bank.";
		}
		UUID previous = raise ? null : listing.bidder;
		long previousBid = listing.bid;
		listing.bid = amount;
		listing.bidder = bidder;
		listing.bidderName = bidderName;
		listing.bids++;
		long end = AuctionRules.extendedEnd(CONFIG, listing.endsAt / SNIPE_STEP_MILLIS, now / SNIPE_STEP_MILLIS, listing.extensions) * SNIPE_STEP_MILLIS;
		if (end > listing.endsAt) {
			listing.endsAt = end;
			listing.extensions++;
		}
		STORE.markDirty();
		if (previous != null) {
			refund(previous, previousBid, "outbid on " + listing.name);
			notifier.accept(previous, "&eYou were outbid on &f" + listing.name + "&e.");
		}
		return null;
	}

	public static String buy(UUID buyer, String buyerName, long id) {
		Listing listing = find(id);
		if (listing == null || listing.auction || clock.getAsLong() >= listing.endsAt) {
			return "That listing is gone.";
		}
		if (buyer.equals(listing.seller)) {
			return "That is your own listing.";
		}
		if (!Funds.lock(ESCROW, buyer, listing.price, "buy " + id)) {
			return "You need " + listing.price + " coins in your purse or bank.";
		}
		STORE.get().listings.remove(listing);
		sold(listing, buyer, buyerName, listing.price);
		return null;
	}

	/** The seller takes a listing down; an auction with bids cannot be withdrawn. The item waits in their claims. */
	public static String cancel(UUID seller, long id) {
		Listing listing = find(id);
		if (listing == null || !seller.equals(listing.seller)) {
			return "That listing is gone.";
		}
		if (listing.bidder != null) {
			return "It already has bids.";
		}
		STORE.get().listings.remove(listing);
		claimFor(seller).items.add(listing.item);
		STORE.markDirty();
		return null;
	}

	/** Closes every listing whose time is up: auctions with a bid are sold, everything else goes back to its seller. */
	public static void settleEnded() {
		long now = clock.getAsLong();
		for (Listing listing : List.copyOf(STORE.get().listings)) {
			if (listing.endsAt > now) {
				continue;
			}
			STORE.get().listings.remove(listing);
			if (listing.auction && listing.bidder != null) {
				sold(listing, listing.bidder, listing.bidderName, listing.bid);
			} else if (!listing.npc()) {
				claimFor(listing.seller).items.add(listing.item);
				notifier.accept(listing.seller, "&e" + listing.name + " &7did not sell. It waits in your claims.");
			}
			STORE.markDirty();
		}
	}

	/** Pays out the coins owed to the player; sales tax comes off the proceeds once they are in the purse. */
	public static Paid claimCoins(UUID player) {
		Claim claim = STORE.get().claims.get(player);
		if (claim == null || claim.refund + claim.proceeds == 0) {
			return new Paid(0, 0, 0);
		}
		long refund = claim.refund;
		long proceeds = claim.proceeds;
		if (!ESCROW.payTo(player, refund + proceeds, Reason.AUCTION, "claim")) {
			return new Paid(0, 0, 0);
		}
		claim.refund = 0;
		claim.proceeds = 0;
		long tax = Taxes.onSale(player, proceeds, Taxes.Kind.SALES);
		prune(player, claim);
		return new Paid(refund, proceeds, tax);
	}

	/** The caller has handed the item to the player. */
	public static void itemTaken(UUID player, String item) {
		Claim claim = STORE.get().claims.get(player);
		if (claim != null && claim.items.remove(item)) {
			prune(player, claim);
		}
	}

	/** Gives a player an item through their claims box, for sources outside the auction house. */
	static void addItem(UUID player, String item) {
		claimFor(player).items.add(item);
		STORE.markDirty();
	}

	/** Coins that could not go back to a purse wait in the claims box; the caller has already moved them into the auction account. */
	static void addRefund(UUID player, long amount) {
		claimFor(player).refund += amount;
		STORE.markDirty();
	}

	/** Keeps the NPC consignment listings topped up. Call about every ten seconds. */
	public static void restock() {
		State state = STORE.get();
		long now = clock.getAsLong();
		state.board.step(CONFIG, now / BOARD_STEP_MILLIS, pool(), random);
		boolean changed = state.listings.removeIf(listing -> listing.consignment != 0
			&& state.board.listings.stream().noneMatch(entry -> entry.id == listing.consignment));
		for (ConsignmentBoard.Listing entry : List.copyOf(state.board.listings)) {
			if (state.listings.stream().anyMatch(listing -> listing.consignment == entry.id)) {
				continue;
			}
			Packed packed = packer.apply(entry);
			if (packed == null) {
				state.board.take(entry.id);
				continue;
			}
			Listing listing = newListing(packed, false, entry.unitPrice * packed.count(), entry.expiresStep * BOARD_STEP_MILLIS);
			listing.sellerName = sellerFor(entry.product);
			listing.consignment = entry.id;
			changed = true;
		}
		if (changed) {
			STORE.markDirty();
		}
	}

	private static Listing newListing(Packed packed, boolean auction, long price, long endsAt) {
		State state = STORE.get();
		Listing listing = new Listing();
		listing.id = state.nextId++;
		listing.item = packed.item();
		listing.name = packed.name();
		listing.category = packed.category();
		listing.count = packed.count();
		listing.auction = auction;
		listing.price = price;
		listing.created = clock.getAsLong();
		listing.endsAt = endsAt;
		state.listings.add(listing);
		STORE.markDirty();
		return listing;
	}

	/** The item changes hands: the house keeps its fee, the seller's share waits to be collected. */
	private static void sold(Listing listing, UUID buyer, String buyerName, long price) {
		long fee = saleFee(price);
		ESCROW.take(fee, Reason.AUCTION_FEE, "sale fee " + listing.name);
		long proceeds = price - fee;
		if (listing.npc()) {
			ESCROW.transferTo(MarketMakerService.npcAccount(listing.sellerName), proceeds, Reason.AUCTION, "sold " + listing.name);
			STORE.get().board.take(listing.consignment);
		} else {
			claimFor(listing.seller).proceeds += proceeds;
			notifier.accept(listing.seller, "&a" + listing.name + " &asold to &f" + buyerName + " &afor &6" + Math.max(0, proceeds) + "&a. Collect it in the auction house.");
		}
		claimFor(buyer).items.add(listing.item);
		notifier.accept(buyer, "&aYou won &f" + listing.name + " &afor &6" + price + "&a. Collect it in the auction house.");
		STORE.markDirty();
	}

	private static void refund(UUID player, long amount, String note) {
		if (!ESCROW.payTo(player, amount, Reason.AUCTION, note)) {
			claimFor(player).refund += amount;
		}
	}

	private static Claim claimFor(UUID player) {
		STORE.markDirty();
		return STORE.get().claims.computeIfAbsent(player, id -> new Claim());
	}

	private static void prune(UUID player, Claim claim) {
		if (claim.isEmpty()) {
			STORE.get().claims.remove(player);
		}
		STORE.markDirty();
	}

	/** The Bazaar products at their current fair value, as candidates for the NPC sellers. */
	private static List<Candidate> pool() {
		List<Candidate> pool = new ArrayList<>();
		for (Product product : Products.all()) {
			long fair = Math.max(1, Math.round(MarketMakerService.maker().fairValue(product.id())));
			int typical = product.base() < 1_000 ? 32 : product.base() < 5_000 ? 8 : product.base() < 50_000 ? 2 : 1;
			pool.add(new Candidate(product.id(), fair, typical));
		}
		return pool;
	}

	static Packed pack(ConsignmentBoard.Listing entry) {
		ItemStack stack = Loot.resolve(entry.product, entry.quantity);
		if (stack == null) {
			return null;
		}
		stack.setCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
		return pack(stack);
	}

	public static Packed pack(ItemStack stack) {
		String name = ChatFormatting.stripFormatting(stack.getHoverName().getString());
		return new Packed(StackCodec.encode(stack), name == null ? "" : name, Category.of(stack), stack.getCount());
	}

	private static String sellerFor(String product) {
		return switch (Products.get(product).category()) {
			case MINING, REFINED -> "Bram Coldhammer";
			case FARMING -> "Mother Pell";
			case FISHING -> "Tamsin Reed";
			case SLAYER, BOSS, RIFT -> "Kael Vantor";
			default -> "Odile Fenwright";
		};
	}
}
