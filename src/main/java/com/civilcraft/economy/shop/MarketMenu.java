package com.civilcraft.economy.shop;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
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
 * The single unified Market UI combining Site Stores (NPC buy/sell, discovery unlocks and 10x stack-unlocks)
 * and the Bazaar (live order books for materials, claims and open orders) in one screen.
 */
public final class MarketMenu extends Menu {
	private MarketMenu(ServerPlayer player) {
		super(player, "&8Site Market (Shop & Bazaar)", 6);
	}

	public static void open(ServerPlayer player) {
		new MarketMenu(player).open();
	}

	@Override
	protected void draw() {
		// Row 0: Unified Market Header Controls
		set(0, Icon.of(Items.GOLD_INGOT).name("&6Purse: &f" + Txt.num(Coins.purse(player.getUUID())))
			.lore("&7All items require finding or crafting 1", "&7before you can buy them.", "&7Pay a full stack to unlock buying any", "&7sellable item at 10x its sell price!"));
		set(1, Icon.of(Items.SPYGLASS).name("&eSearch Store Goods").lore("&7Browse all NPC store items."), () -> new ShopMenu(player, null).open());
		set(2, Icon.of(Items.NETHER_STAR).name("&aStack Requisition &7(10x Unlock)")
			.lore("&7Hand in 1 full stack (64) of any sellable", "&7item to permanently buy it here at", "&610x its sell price &8(anti-dupe protected).",
				"&7Unlocked: &f" + ItemDiscovery.stackUnlockedIds(player).size(), "", "&aClick to open"),
			() -> new StackUnlockMenu(player).open());
		set(4, Icon.of(Items.HOPPER).name("&aSell Crate &7(/sell)")
			.lore("&7Drop goods in a crate to sell at once,", "&7or use &f/sell hand &7and &f/sell all&7."),
			() -> SellMenu.open(player));
		set(6, Icon.of(Items.WRITABLE_BOOK).name("&eMy Bazaar Orders").lore("&7Open orders, claims and cancellations."),
			() -> BazaarMenu.openOrders(player));
		Bazaar.Claim claim = Bazaar.claim(player.getUUID());
		Icon claimIcon = Icon.of(Items.CHEST_MINECART).name("&bClaim Bazaar Returns");
		if (claim.isEmpty()) {
			set(7, claimIcon.lore("&7Nothing waiting to claim."));
		} else {
			set(7, claimIcon.lore("&7Coins: &6" + Txt.num(claim.refund + claim.proceeds),
				"&7Items: &f" + claim.items.values().stream().mapToInt(Integer::intValue).sum(), "", "&aClick to collect").glint(),
				() -> {
					BazaarMenu.collectClaims(player);
					refresh();
				});
		}
		set(8, Icon.of(Items.REDSTONE_LAMP).name("&dChip Tweaks").lore("&7Temporary stat buffs until death."), () -> new ChipMenu(player).open());

		// Rows 1-2: NPC Supply Store Shelves (10 categories)
		Category[] storeCats = Category.values();
		int[] storeSlots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21};
		for (int i = 0; i < storeCats.length && i < storeSlots.length; i++) {
			Category cat = storeCats[i];
			long total = ShopCatalog.in(cat).stream().filter(Shop::available).count();
			long unlocked = ShopCatalog.in(cat).stream().filter(Shop::available)
				.filter(e -> e.sold() && ItemDiscovery.canBuy(player, e.id())).count();
			set(storeSlots[i], Icon.of(storeIcon(cat)).name(cat.title + " &8(Store)")
				.lore("&7" + total + " goods &8| &a" + unlocked + " &7unlocked to buy", "", "&aClick to trade"),
				() -> new ShopMenu(player, cat).open());
		}
		set(23, Icon.of(Items.BUNDLE).name("&6My Stack-Unlocked Goods")
			.lore("&7Buy items you permanently unlocked", "&7by turning in a full stack.",
				"&7Unlocked: &f" + ItemDiscovery.stackUnlockedIds(player).size(), "", "&aClick to buy"),
			() -> new UnlockedStoreMenu(player).open());
		set(25, Icon.of(Items.CLOCK).name("&7Recent Sales &7(/sell recent)")
			.lore("&7Buy back items you just sold by mistake."), () -> RecentSalesMenu.open(player));

		// Rows 3-4: Bazaar Order Books (9 categories + Search All)
		Products.Category[] bzCats = Products.Category.values();
		int[] bzSlots = {28, 29, 30, 31, 32, 33, 34, 37, 38};
		for (int i = 0; i < bzCats.length && i < bzSlots.length; i++) {
			Products.Category cat = bzCats[i];
			long count = Products.all().stream().filter(p -> p.category() == cat).count();
			set(bzSlots[i], Icon.of(bazaarIcon(cat)).name("&6" + cat.label + " &8(Bazaar)")
				.lore("&7" + count + " live order-book materials", "&8Buy instant, sell instant or place orders.", "", "&aClick to open"),
				() -> BazaarMenu.openCategory(player, cat));
		}
		set(40, Icon.of(Items.EMERALD).name("&eAll Bazaar Materials")
			.lore("&7Search all " + Products.all().size() + " Bazaar order books."),
			() -> BazaarMenu.openCategory(player, null));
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
			case TOOLS -> Items.IRON_AXE;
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
		};
	}

	/** Lets players turn in 1 full stack of any eligible item in their inventory to unlock buying it at 10x+ sell price. */
	static final class StackUnlockMenu extends PagedMenu<String> {
		StackUnlockMenu(ServerPlayer player) {
			super(player, "&8Stack Requisition (Pay 64 -> Buy 10x)");
		}

		@Override
		protected List<String> entries() {
			Set<String> ids = new LinkedHashSet<>();
			Inventory inv = player.getInventory();
			for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
				ItemStack stack = inv.getItem(i);
				String id = Selling.sellableId(stack);
				if (id != null && ItemDiscovery.canStackUnlock(id) && !ItemDiscovery.isStackUnlocked(player, id)) {
					ids.add(id);
				}
			}
			return new ArrayList<>(ids);
		}

		@Override
		protected Icon icon(String id) {
			int need = ItemDiscovery.stackUnlockCost(id);
			int have = Selling.plan(player.getInventory(), 0, Inventory.INVENTORY_SIZE, id, Integer.MAX_VALUE)
				.stream().mapToInt(Selling.Take::count).sum();
			long sell = Shop.sellPrice(id);
			long buy = ItemDiscovery.stackUnlockBuyPrice(id);
			boolean ready = have >= need;
			return Icon.of(CustomItems.resolve(id, 1))
				.lore(
					"&7NPC Sell Price: &6" + Txt.num(sell),
					"&7Unlocked Buy Price: &6" + Txt.num(buy) + " &8(>= 10x sell)",
					"&7Required Stack: " + (ready ? "&a" : "&c") + have + "&7/&f" + need,
					"",
					ready ? "&aClick to turn in " + need + " & unlock forever!" : "&cGather a full stack of " + need + " first");
		}

		@Override
		protected void clicked(String id, ClickType click) {
			String err = ItemDiscovery.unlockWithStack(player, id);
			if (err != null) {
				Selling.fail(player, err);
			}
			refresh();
		}

		@Override
		protected void draw() {
			super.draw();
			set(4, Icon.of(Items.BOOK).name("&eHow Stack Requisition Works")
				.lore("&7Carry a full stack of any sellable item", "&7(64 for standard items, 16 for pearls).",
					"&7Click it below to turn in the stack", "&7and permanently unlock buying it here", "&7at &610x+ its sell price&7!"));
			set(45, Icon.of(Items.ARROW).name("&7Back to Market"), () -> MarketMenu.open(player));
		}
	}

	/** Buy menu for every item the player has permanently unlocked via Stack Requisition. */
	static final class UnlockedStoreMenu extends PagedMenu<String> {
		UnlockedStoreMenu(ServerPlayer player) {
			super(player, "&8My Stack-Unlocked Goods");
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
			Sfx.play(player.level(), player.position(), SoundEvents.ITEM_PICKUP, 0.6f, 1.2f);
			refresh();
		}

		@Override
		protected void draw() {
			super.draw();
			set(4, Icon.of(Items.GOLD_INGOT).name("&6Purse: &f" + Txt.num(Coins.purse(player.getUUID()))));
			set(45, Icon.of(Items.ARROW).name("&7Back to Market"), () -> MarketMenu.open(player));
		}
	}
}
