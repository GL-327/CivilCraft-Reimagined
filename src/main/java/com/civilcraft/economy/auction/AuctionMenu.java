package com.civilcraft.economy.auction;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.auction.AuctionHouse.Category;
import com.civilcraft.economy.auction.AuctionHouse.Claim;
import com.civilcraft.economy.auction.AuctionHouse.Listing;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Everything a player clicks in the auction house: browsing, a listing's page, selling, and the claims box. */
public final class AuctionMenu {
	private AuctionMenu() {
	}

	static void init() {
		StationTypes.register(StationType.of("auction_master", "&6Auction Master")
			.npc(VillagerProfession.CARTOGRAPHER)
			.prompt("Auctions")
			.dress((host, station) -> Dressing.label(host, 2.3, List.of(Txt.of("&6&lAuction Master Ilse"), Txt.of("&7Buy, bid and sell"))))
			.onUse((player, station) -> open(player)));
		MainMenu.add(13, Icon.of(Items.GOLD_BLOCK).name("&6Auction House").lore("&7Buy it now and timed auctions", "&7for any item"), AuctionMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			for (String name : new String[] {"ah", "auction"}) {
				dispatcher.register(Commands.literal(name).executes(c -> {
					open(c.getSource().getPlayerOrException());
					return 1;
				}));
			}
		});
	}

	public static void open(ServerPlayer player) {
		new ListingList(player, "&8Auction House", listing -> true, true).open();
	}

	/** Pays out the coins owed to the player and hands over every claimed item that fits. */
	public static void deliver(ServerPlayer player) {
		UUID id = player.getUUID();
		AuctionHouse.Paid paid = AuctionHouse.claimCoins(id);
		if (paid.refund() + paid.proceeds() > 0) {
			Txt.send(player, "&aCollected &6" + Txt.num(paid.total()) + " &acoins" + (paid.tax() > 0 ? " &7(sales tax " + Txt.num(paid.tax()) + ")" : "") + ".");
		}
		for (String text : List.copyOf(AuctionHouse.claim(id).items)) {
			ItemStack stack = StackCodec.decode(text);
			if (stack.isEmpty()) {
				// An entry that no longer decodes (its item was removed from the mod) would otherwise sit in the box for ever.
				AuctionHouse.itemTaken(id, text);
				continue;
			}
			if (!fits(player, stack)) {
				Txt.send(player, "&cYour inventory is full: the rest waits in the auction house.");
				break;
			}
			String name = stack.getHoverName().getString();
			int count = stack.getCount();
			player.getInventory().add(stack);
			if (!stack.isEmpty()) {
				player.drop(stack, false, Prediction.PREDICTED);
			}
			AuctionHouse.itemTaken(id, text);
			Txt.send(player, "&aReceived &f" + count + "x " + name + "&a.");
		}
	}

	private static boolean fits(ServerPlayer player, ItemStack stack) {
		int room = 0;
		for (ItemStack slot : player.getInventory().getNonEquipmentItems()) {
			if (slot.isEmpty()) {
				room += stack.getMaxStackSize();
			} else if (ItemStack.isSameItemSameComponents(slot, stack)) {
				room += Math.max(0, slot.getMaxStackSize() - slot.getCount());
			}
		}
		return room >= stack.getCount();
	}

	private static String ends(Listing listing) {
		return Txt.time(Math.max(0, (listing.endsAt - AuctionHouse.clock.getAsLong()) / 1000));
	}

	private static List<String> details(Listing listing, UUID viewer) {
		List<String> lines = new ArrayList<>();
		if (listing.auction) {
			lines.add(listing.bidder == null ? "&7Opening bid: &6" + Txt.num(listing.price) : "&7High bid: &6" + Txt.num(listing.bid) + " &7by &f" + listing.bidderName);
			lines.add("&7Bids: &f" + listing.bids);
		} else {
			lines.add("&7Price: &6" + Txt.num(listing.price));
		}
		lines.add("&7Seller: &f" + listing.sellerName);
		lines.add("&7Ends in: &f" + ends(listing));
		if (viewer.equals(listing.bidder)) {
			lines.add("&aYou are the high bidder");
		}
		return lines;
	}

	/** The browser, and the same list narrowed to one player's listings or bids. */
	private static final class ListingList extends PagedMenu<Listing> {
		private enum Sort {
			ENDING("Ending soon", Comparator.comparingLong((Listing l) -> l.endsAt)),
			PRICE_LOW("Price, low to high", Comparator.comparingLong(Listing::current)),
			PRICE_HIGH("Price, high to low", Comparator.comparingLong(Listing::current).reversed()),
			NEWEST("Newest", Comparator.comparingLong((Listing l) -> l.created).reversed());

			final String label;
			final Comparator<Listing> order;

			Sort(String label, Comparator<Listing> order) {
				this.label = label;
				this.order = order;
			}
		}

		private final Predicate<Listing> filter;
		private final boolean browse;
		private Sort sort = Sort.ENDING;

		ListingList(ServerPlayer player, String title, Predicate<Listing> filter, boolean browse) {
			super(player, title, 6);
			this.filter = filter;
			this.browse = browse;
			autoRefresh(100);
		}

		@Override
		protected List<Listing> entries() {
			return AuctionHouse.active().stream().filter(filter).sorted(sort.order).toList();
		}

		@Override
		protected List<Tab<Listing>> tabs() {
			if (!browse) {
				return List.of();
			}
			List<Tab<Listing>> tabs = new ArrayList<>();
			tabs.add(new Tab<>(Icon.of(Items.CHEST).name("&fAll"), listing -> true));
			for (Category category : Category.values()) {
				tabs.add(new Tab<>(Icon.of(icon(category)).name("&f" + category.label), listing -> listing.category == category));
			}
			return tabs;
		}

		private static net.minecraft.world.item.Item icon(Category category) {
			return switch (category) {
				case WEAPONS -> Items.IRON_SWORD;
				case ARMOR -> Items.IRON_CHESTPLATE;
				case TOOLS -> Items.IRON_PICKAXE;
				case RELICS -> Items.TOTEM_OF_UNDYING;
				case BOOKS -> Items.ENCHANTED_BOOK;
				case MATERIALS -> Items.IRON_INGOT;
				case OTHER -> Items.BUNDLE;
			};
		}

		@Override
		protected boolean searchable() {
			return true;
		}

		@Override
		protected String searchText(Listing listing) {
			return listing.name;
		}

		@Override
		protected Icon icon(Listing listing) {
			ItemStack stack = StackCodec.decode(listing.item);
			if (stack.isEmpty()) {
				return Icon.of(Items.BARRIER).name("&cUnavailable").lore("&7" + listing.name);
			}
			List<String> lore = details(listing, player.getUUID());
			lore.add("&8Click to open");
			return Icon.of(stack).lore(lore);
		}

		@Override
		protected void clicked(Listing listing, ClickType click) {
			new ListingPage(player, listing.id).open();
		}

		@Override
		protected void draw() {
			super.draw();
			if (browse) {
				set(46, Icon.of(Items.EMERALD).name("&aSell an item").lore("&7List a stack for a price", "&7or put it up for auction"), () -> new Setup(player).open());
				set(51, Icon.of(Items.COMPARATOR).name("&eSort: &f" + sort.label).lore("&7Click to change"), () -> {
					sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
					refresh();
				});
				set(52, Icon.of(Items.WRITABLE_BOOK).name("&eMy auctions").lore("&7Your listings, bids and claims"), () -> new Mine(player).open());
			}
		}
	}

	/** One listing: the real item and the buttons that apply to this viewer. */
	private static final class ListingPage extends Menu {
		private final long id;

		ListingPage(ServerPlayer player, long id) {
			super(player, "&8Auction", 5);
			this.id = id;
			autoRefresh(20);
		}

		@Override
		protected void draw() {
			fill(Icon.filler());
			backButton(36);
			closeButton(44);
			Listing listing = AuctionHouse.find(id);
			if (listing == null) {
				set(22, Icon.of(Items.BARRIER).name("&7This listing is gone"));
				return;
			}
			UUID me = player.getUUID();
			ItemStack stack = StackCodec.decode(listing.item);
			set(13, stack.isEmpty() ? Icon.of(Items.BARRIER).name("&cUnavailable") : Icon.of(stack));
			set(11, Icon.of(Items.PAPER).name("&6" + (listing.auction ? "Auction" : "Buy it now")).lore(details(listing, me)));
			if (me.equals(listing.seller)) {
				if (listing.bidder == null) {
					set(31, Icon.of(Items.DYE.red()).name("&cTake it down").lore("&7The item returns to your claims", "&7The listing fee is not refunded"), this::cancel);
				} else {
					set(31, Icon.of(Items.BARRIER).name("&7It has bids").lore("&7It will sell when the time runs out"));
				}
			} else if (listing.auction) {
				long minimum = listing.minNextBid();
				set(30, Icon.of(Items.GOLD_NUGGET).name("&aBid " + Txt.num(minimum)).lore("&7The lowest bid allowed",
					"&7You carry: &6" + Txt.num(Funds.available(me))), () -> bid(minimum));
				set(32, Icon.of(Items.NAME_TAG).name("&eBid another amount"), () -> TextInput.askAmount(player, "&8Your bid", Long.toString(minimum), amount -> {
					bid(amount);
					open();
				}));
			} else {
				set(31, Icon.of(Items.EMERALD).name("&aBuy for " + Txt.num(listing.price)).lore("&7You carry: &6" + Txt.num(Funds.available(me))),
					() -> Confirm.ask(player, "&8Buy", Icon.of(Items.EMERALD).name("&6Buy for " + Txt.num(listing.price)).lore("&f" + listing.name), this::buy));
			}
		}

		private void bid(long amount) {
			String error = AuctionHouse.bid(player.getUUID(), player.getPlainTextName(), id, amount);
			Txt.send(player, error == null ? "&aBid placed: &6" + Txt.num(amount) + "&a." : "&c" + error);
			refresh();
		}

		private void buy() {
			String error = AuctionHouse.buy(player.getUUID(), player.getPlainTextName(), id);
			if (error != null) {
				Txt.send(player, "&c" + error);
				return;
			}
			deliver(player);
		}

		private void cancel() {
			String error = AuctionHouse.cancel(player.getUUID(), id);
			Txt.send(player, error == null ? "&aListing taken down." : "&c" + error);
			deliver(player);
			back();
		}
	}

	/** My listings, my bids and the claims box. */
	private static final class Mine extends Menu {
		Mine(ServerPlayer player) {
			super(player, "&8My Auctions", 3);
			autoRefresh(40);
		}

		@Override
		protected void draw() {
			fill(Icon.filler());
			UUID me = player.getUUID();
			int active = AuctionHouse.activeCount(me);
			set(11, Icon.of(Items.CHEST).name("&6My listings").lore("&7Active: &f" + active + "&8/&f" + com.civilcraft.core.config.Config.get().auctionMaxListings),
				() -> new ListingList(player, "&8My listings", listing -> me.equals(listing.seller), false).open());
			set(13, Icon.of(Items.GOLD_NUGGET).name("&6My bids").lore("&7Auctions you lead"),
				() -> new ListingList(player, "&8My bids", listing -> me.equals(listing.bidder), false).open());
			Claim claim = AuctionHouse.claim(me);
			Icon claims = Icon.of(Items.HOPPER).name("&aClaims");
			if (claim.isEmpty()) {
				set(15, claims.lore("&7Nothing waiting"));
			} else {
				set(15, claims.lore("&7Coins: &6" + Txt.num(claim.refund + claim.proceeds), "&7Items: &f" + claim.items.size(), "&eClick to collect").glint(), () -> {
					deliver(player);
					refresh();
				});
			}
			backButton(18);
			closeButton(26);
		}
	}

	/** Type, price and duration of a new listing; the item comes next. */
	private static final class Setup extends Menu {
		private boolean auction;
		private long price;
		private int hours = 2;

		Setup(ServerPlayer player) {
			super(player, "&8Sell an item", 3);
		}

		@Override
		protected void draw() {
			fill(Icon.filler());
			set(10, Icon.of(auction ? Items.CLOCK : Items.EMERALD).name(auction ? "&6Timed auction" : "&aBuy it now")
				.lore(auction ? "&7Bidders compete, the price starts at yours" : "&7Sold at once for your price", "&eClick to switch"), () -> {
					auction = !auction;
					refresh();
				});
			set(12, Icon.of(Items.GOLD_INGOT).name("&6" + (auction ? "Opening bid: " : "Price: ") + (price > 0 ? Txt.num(price) : "not set"))
				.lore("&eClick to type an amount"), () -> TextInput.askAmount(player, "&8Price", price > 0 ? Long.toString(price) : "", amount -> {
					price = amount;
					open();
				}));
			set(14, Icon.of(Items.CLOCK).name("&6Duration: &f" + AuctionHouse.HOURS[hours] + " hours").lore("&eClick to change"), () -> {
				hours = (hours + 1) % AuctionHouse.HOURS.length;
				refresh();
			});
			long fee = price > 0 ? AuctionHouse.listingFee(price) : 0;
			set(16, Icon.of(Items.BOOK).name("&6Fees").lore("&7Listing fee: &6" + Txt.num(fee) + " &7(not refunded)",
				"&7When it sells: &f3% &7plus sales tax"));
			set(22, Icon.of(Items.HOPPER).name("&aChoose the item").lore(price > 0 ? "&7Place it in the slot next" : "&cSet a price first"), () -> {
				if (price > 0) {
					new Place(player, auction, price, AuctionHouse.HOURS[hours]).open();
				}
			});
			backButton(18);
			closeButton(26);
		}
	}

	/** The item slot. The item stays in a real container, so it is never in two places, and goes back if the menu closes. */
	private static final class Place extends Menu {
		private final boolean auction;
		private final long price;
		private final int hours;
		private final SimpleContainer box = new SimpleContainer(1);

		Place(ServerPlayer player, boolean auction, long price, int hours) {
			super(player, "&8Place the item", 3);
			this.auction = auction;
			this.price = price;
			this.hours = hours;
		}

		@Override
		protected void draw() {
			fill(Icon.filler());
			setSlot(13, new Slot(box, 0, 0, 0));
			set(11, Icon.of(Items.PAPER).name("&6" + (auction ? "Auction from " : "For sale at ") + Txt.num(price))
				.lore("&7Duration: &f" + hours + " hours", "&7Listing fee: &6" + Txt.num(AuctionHouse.listingFee(price))));
			set(15, Icon.of(Items.EMERALD).name("&aList it").lore("&7Click once the item is in the slot"), this::list);
			backButton(18);
			closeButton(26);
		}

		private void list() {
			if (box.getItem(0).isEmpty()) {
				Txt.send(player, "&cPlace the item to sell in the slot first.");
				return;
			}
			AuctionHouse.Packed packed = AuctionHouse.pack(box.getItem(0));
			ItemStack taken = box.removeItemNoUpdate(0);
			String error = AuctionHouse.list(player.getUUID(), player.getPlainTextName(), packed, auction, price, hours);
			if (error != null) {
				box.setItem(0, taken);
				Txt.send(player, "&c" + error);
				return;
			}
			Txt.send(player, "&aListed &f" + packed.name() + " &afor &6" + Txt.num(price) + "&a.");
			close();
		}

		@Override
		public void onRemoved() {
			// Runs on every way out, including disconnects and dying, and may run more than once.
			ItemStack left = box.removeItemNoUpdate(0);
			if (left.isEmpty()) {
				return;
			}
			boolean gone = player.hasDisconnected() || player.isRemoved() && player.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION;
			if (gone) {
				player.drop(left, false, Prediction.SERVER_ONLY);
			} else {
				player.getInventory().placeItemBackInInventory(left, Prediction.SERVER_ONLY);
			}
		}
	}
}
