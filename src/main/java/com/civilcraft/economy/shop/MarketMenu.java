package com.civilcraft.economy.shop;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.research.ResearchPerk;
import com.civilcraft.research.ResearchPerks;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.bazaar.Bazaar;
import com.civilcraft.economy.bazaar.BazaarMenu;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.shop.ShopCatalog.Category;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.Sfx;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Market: the site stores and the Bazaar on one screen, laid out on a grid so every row says what it is.
 *
 * <ul>
 * <li>Top bar: purse, Supply Lines, the sell crate and recent sales side by side, and chip tweaks.</li>
 * <li>Rows 1 and 2: the store shelves, five to a row. The label in the first column leads to every shelf at once.</li>
 * <li>Rows 3 and 4: the Bazaar order books, five to a row. Its label leads to every material.</li>
 * <li>Bottom bar: Back and Close in the corners, orders and claims between.</li>
 * </ul>
 */
public final class MarketMenu extends Menu {
	/** The first column of the five-wide block that holds the shelves, and the one before it that holds the row label. */
	private static final int FIRST = 2;
	private static final int PER_ROW = 5;

	private MarketMenu(ServerPlayer player) {
		super(player, "&8Site Market", 6);
	}

	public static void open(ServerPlayer player) {
		new MarketMenu(player).open();
	}

	@Override
	protected void draw() {
		int opened = ItemDiscovery.stackUnlockedIds(player).size();
		set(0, Icon.of(Items.GOLD_INGOT).name("&6Purse &f" + Txt.num(Coins.purse(player.getUUID())))
			.lore("&7Coins you carry. Bank them to keep", "&7them safe when you fall."));
		set(2, Icon.of(Items.CHEST).name("&6Supply Lines")
			.lore("&7Research opens what the stores otherwise", "&7only buy, such as 16 diamonds handed in once.",
				"&7Opened so far: &f" + opened, "", "&eClick: buy what is open", "&eRight click: the research tree"),
			click -> {
				if (click.isRight) {
					ResearchPerks.open(player, ResearchPerk.Section.SUPPLY);
				} else {
					new UnlockedStoreMenu(player).open();
				}
			});
		set(4, Icon.of(Items.HOPPER).name("&aSell crate")
			.lore("&7Drop goods in a crate and sell at once.", "&8Also /sell hand and /sell all"), () -> SellMenu.open(player));
		set(6, Icon.of(Items.CLOCK).name("&eRecent sales")
			.lore("&7Buy back what you just sold by mistake.", "&8Also /sell recent"), () -> RecentSalesMenu.open(player));
		set(8, Icon.of(Items.REDSTONE_LAMP).name("&dChip tweaks").lore("&7Temporary stat buffs until you fall."), () -> new ChipMenu(player).open());

		set(9, Icon.of(Items.BARREL).name("&6Site Stores")
			.lore("&7Fixed prices, run by the MFLUX AI.", "&7Rows 1 and 2: one shelf for each trade.", "", "&eClick: search every shelf"),
			() -> new ShopMenu(player, null).open());
		Category[] shelves = Category.values();
		for (int i = 0; i < shelves.length; i++) {
			Category shelf = shelves[i];
			set(slot(1, i), Icon.of(storeIcon(shelf)).name(shelf.title)
				.lore(shelfLore(shelf)), () -> new ShopMenu(player, shelf).open());
		}

		set(27, Icon.of(Items.EMERALD).name("&6Bazaar")
			.lore("&7Live order books: buy now, sell now", "&7or leave an order. Rows 3 and 4.", "", "&eClick: search every material"),
			() -> BazaarMenu.openCategory(player, null));
		Products.Category[] books = Products.Category.values();
		for (int i = 0; i < books.length; i++) {
			Products.Category book = books[i];
			long count = Products.all().stream().filter(p -> p.category() == book).count();
			set(slot(3, i), Icon.of(bazaarIcon(book)).name("&6" + book.label)
				.lore("&7" + bazaarBlurb(book), "&7" + count + " materials", "", "&aClick to open"), () -> BazaarMenu.openCategory(player, book));
		}

		set(bottom(2), Icon.of(Items.WRITABLE_BOOK).name("&eMy Bazaar orders").lore("&7Open orders, claims and cancellations."),
			() -> BazaarMenu.openOrders(player));
		Bazaar.Claim claim = Bazaar.claim(player.getUUID());
		Icon claimIcon = Icon.of(Items.CHEST_MINECART).name("&bClaim Bazaar returns");
		if (claim.isEmpty()) {
			set(bottom(6), claimIcon.lore("&7Nothing waiting to claim."));
		} else {
			set(bottom(6), claimIcon.lore("&7Coins: &6" + Txt.num(claim.refund + claim.proceeds),
				"&7Items: &f" + claim.items.values().stream().mapToInt(Integer::intValue).sum(), "", "&aClick to collect").glint(),
				() -> {
					BazaarMenu.collectClaims(player);
					refresh();
				});
		}
	}

	/** The slot of icon {@code index} in a section whose first row is {@code firstRow}: five to a row from the third column. */
	static int slot(int firstRow, int index) {
		return (firstRow + index / PER_ROW) * 9 + FIRST + index % PER_ROW;
	}

	private List<String> shelfLore(Category shelf) {
		List<ShopCatalog.Entry> goods = new ArrayList<>(ShopCatalog.in(shelf).stream().filter(Shop::available).toList());
		for (ShopCatalog.Entry enchanted : ItemDiscovery.enchantedEntries()) {
			if (enchanted.category() == shelf) {
				goods.add(enchanted);
			}
		}
		long open = goods.stream().filter(e -> e.sold() && ItemDiscovery.lock(player, e.id()) == null).count();
		return List.of("&7" + storeBlurb(shelf), "&7" + goods.size() + (goods.size() == 1 ? " good" : " goods") + " &8| &a" + open + " &7open to buy", "", "&aClick to trade");
	}

	private static String storeBlurb(Category shelf) {
		return switch (shelf) {
			case MINING -> "Ores, ingots and gems";
			case FARMING -> "Crops, seeds and wool";
			case FORAGING -> "Logs, saplings and sticks";
			case FISHING -> "Fish and what the sea gives";
			case MOB_DROPS -> "What mobs leave behind";
			case BREWING -> "Dusts, rods and bottles";
			case BUILDING -> "Clay, bricks and glass";
			case FOOD -> "Cooked meals and raw meat";
			case TOOLS -> "Tools and utility";
			case STATIONS -> "Claim stones and stations";
		};
	}

	private static String bazaarBlurb(Products.Category book) {
		return switch (book) {
			case MINING -> "Mined and compressed ores";
			case FARMING -> "Crops and farm goods";
			case FORAGING -> "Timber and forest goods";
			case FISHING -> "Catches and sea finds";
			case MOB -> "Mob drops";
			case REFINED -> "Refined metals and gems";
			case BOSS -> "Boss drops";
			case SLAYER -> "Slayer drops";
			case RIFT -> "Rift finds";
			case COPIES -> "Ore from past the tunnels";
		};
	}

	private static Item storeIcon(Category category) {
		return switch (category) {
			case MINING -> Items.IRON_PICKAXE;
			case FARMING -> Items.WHEAT;
			case FORAGING -> Items.OAK_LOG;
			case FISHING -> Items.COD;
			case MOB_DROPS -> Items.BONE;
			case BREWING -> Items.GLASS_BOTTLE;
			case BUILDING -> Items.STONE_BRICKS;
			case FOOD -> Items.BREAD;
			case TOOLS -> Items.SHEARS;
			case STATIONS -> Items.LODESTONE;
		};
	}

	private static Item bazaarIcon(Products.Category category) {
		return switch (category) {
			case MINING -> Items.DIAMOND_PICKAXE;
			case FARMING -> Items.HAY_BLOCK;
			case FORAGING -> Items.DARK_OAK_LOG;
			case FISHING -> Items.PRISMARINE_SHARD;
			case MOB -> Items.ROTTEN_FLESH;
			case REFINED -> Items.IRON_BLOCK;
			case BOSS -> Items.NETHER_STAR;
			case SLAYER -> Items.ZOMBIE_HEAD;
			case RIFT -> Items.AMETHYST_SHARD;
			case COPIES -> Items.ENDER_EYE;
		};
	}

	/** Buy menu for every item a Supply Line has opened for the player. */
	static final class UnlockedStoreMenu extends PagedMenu<String> {
		UnlockedStoreMenu(ServerPlayer player) {
			super(player, "&8Supply Line goods");
		}

		@Override
		protected boolean searchable() {
			return true;
		}

		@Override
		protected String searchText(String id) {
			return Selling.name(id);
		}

		@Override
		protected List<String> entries() {
			return ItemDiscovery.stackUnlockedIds(player);
		}

		@Override
		protected Icon icon(String id) {
			long unit = Shop.buyCost(ItemDiscovery.stackUnlockBuyPrice(id), 1, Shop.buyPermille());
			return Icon.of(CustomItems.resolve(id, 1)).lore(
				"&7Buy Price: &6" + Txt.num(unit) + " &8each",
				"&7Sells for: &6" + Txt.num(Shop.sellPrice(id)),
				"",
				"&eLeft click: buy 1 &8| &eShift-click: buy a stack");
		}

		@Override
		protected void clicked(String id, ClickType click) {
			int amount = click.shift ? CustomItems.resolve(id, 1).getMaxStackSize() : 1;
			Shop.Bought bought = ItemDiscovery.buyStackUnlocked(player, id, amount);
			if (bought.error() != null) {
				Selling.fail(player, bought.error());
				return;
			}
			Txt.send(player, "&aBought &f" + Txt.num(bought.items()) + " " + Selling.name(id) + " &afor &6" + Txt.num(bought.paid()) + "&a.");
			Sfx.playTo(player, SoundEvents.ITEM_PICKUP, 0.6f, 1.2f);
			refresh();
		}

		@Override
		protected void draw() {
			super.draw();
			set(4, Icon.of(Items.GOLD_INGOT).name("&6Purse &f" + Txt.num(Coins.purse(player.getUUID()))));
			button(bottom(0), Icon.gui("back").name("&eBack to Market"), () -> MarketMenu.open(player));
		}
	}
}
