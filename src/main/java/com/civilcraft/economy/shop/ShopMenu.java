package com.civilcraft.economy.shop;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.research.ResearchPerk;
import com.civilcraft.research.ResearchPerks;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.shop.ShopCatalog.Category;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItems;
import com.civilcraft.politics.Taxes;
import com.civilcraft.vfx.Sfx;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * One shelf of the stores, or every shelf when the category is null. Left click buys, right click sells, shift does a
 * stack and Q sells every one you carry. Selling here takes plain stacks from anywhere in the inventory.
 *
 * <p>The goods sit in a block seven wide and four deep with an empty column either side. The top bar holds the filter,
 * the crate, the purse once, the chip and Search; the bottom bar holds Back and Close in the corners with the page
 * arrows beside them. Plain blocks are only bought here. What the shelf sells is the basics and the enchanted
 * materials, which show as locked until this player has made one and done the research for it.
 */
final class ShopMenu extends Menu {
	private static final int WIDE = 7;
	private static final int DEEP = 4;
	private static final int PAGE = WIDE * DEEP;
	private static final List<String> FILTERS = List.of("Everything", "For sale", "Bought here");
	private static final List<Predicate<Entry>> FILTER_TESTS = List.of(entry -> true, Entry::sold, Entry::bought);

	private final @Nullable Category category;
	private int lastClick = -100;
	private int page;
	private int filter;
	private @Nullable String query;

	ShopMenu(ServerPlayer player, @Nullable Category category) {
		super(player, "&8" + (category == null ? "Site Stores" : category.label), 6);
		this.category = category;
		autoRefresh(40);
	}

	/** The slot of the {@code index}th good on a page: the block sits in columns 1 to 7 of rows 1 to 4. */
	static int slotOf(int index) {
		return (1 + index / WIDE) * 9 + 1 + index % WIDE;
	}

	private List<Entry> entries() {
		List<Entry> all = new ArrayList<>(category == null ? ShopCatalog.all() : ShopCatalog.in(category));
		for (Entry enchanted : ItemDiscovery.enchantedEntries()) {
			if (category == null || enchanted.category() == category) {
				all.add(enchanted);
			}
		}
		if (category == null || category == ShopCatalog.Category.BUILDING) {
			// Any block the player has had one of, at the price a Supply Line would give it. Not sold as a catalogue entry, so buy is 0.
			for (String block : ItemDiscovery.discoveredBlocks(player)) {
				all.add(new Entry(ShopCatalog.Category.BUILDING, block, Shop.sellPrice(block), 0, 1));
			}
		}
		return all.stream().filter(Shop::available).filter(FILTER_TESTS.get(filter))
			.filter(entry -> query == null || Selling.name(entry.id()).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
	}

	private Icon icon(Entry entry) {
		List<String> lore = new ArrayList<>();
		if (category == null) {
			lore.add("&8" + entry.category().label);
		}
		String id = entry.id();
		boolean enchanted = ItemDiscovery.isEnchanted(id);
		boolean stackUnlocked = ItemDiscovery.isStackUnlocked(player, id);
		String lock = entry.sold() || stackUnlocked ? ItemDiscovery.lock(player, id) : null;
		boolean open = (entry.sold() || stackUnlocked) && lock == null;
		long buyUnit = entry.sold() ? Shop.buyCost(entry.buy(), 1, Shop.buyPermille())
			: stackUnlocked ? Shop.buyCost(ItemDiscovery.stackUnlockBuyPrice(id), 1, Shop.buyPermille()) : 0;
		if (open) {
			lore.add("&7Buy " + (entry.sold() && entry.per() > 1 ? "&fx" + entry.per() + " " : "") + "&6" + Txt.num(buyUnit)
				+ (entry.sold() && entry.per() > 1 ? "" : " &8each") + (stackUnlocked && !entry.sold() ? ItemDiscovery.isBlock(id) ? " &a(you have had one)" : " &a(supply line)" : ""));
		} else if (entry.sold() || stackUnlocked) {
			lore.add("&cLocked");
			lore.add("&7" + lock);
			lore.add("&8Price when open: " + Txt.num(buyUnit) + " coins");
		} else if (ResearchPerks.supplyFor(id) != null) {
			lore.add("&8Not sold yet");
			lore.add("&7Research &f" + ResearchPerks.supplyFor(id).name() + " &7to buy it here");
			lore.add("&7for &6" + Txt.num(ItemDiscovery.stackUnlockBuyPrice(id)) + " &8each");
		} else {
			lore.add("&8Not for sale");
		}
		long unit = Shop.sellPrice(id);
		if (unit > 0) {
			lore.add("&7Sells for &6" + Txt.num(unit) + " &8each, less " + Taxes.Kind.SHOP_SELL.format(Taxes.rate(Taxes.Kind.SHOP_SELL)) + " tax");
			Shop.Raw raw = Shop.raw(id);
			if (raw != null) {
				lore.add("&8Sold today " + Txt.num(Shop.soldToday(player.getUUID(), raw.id())) + "/" + Txt.num(Config.get().shopDailyCap)
					+ ", then " + Config.get().shopOverCapPercent + "%");
			}
			int carried = carried(id);
			if (carried > 0) {
				lore.add("&7You carry &f" + Txt.num(carried));
			}
		} else {
			lore.add("&8Not bought");
		}
		lore.add("");
		if (open) {
			lore.add("&eClick: buy " + (entry.sold() && entry.per() > 1 ? "x" + entry.per() : "1") + " &8| &eShift: a stack");
		} else if (!entry.sold() && !stackUnlocked && ResearchPerks.supplyFor(id) != null) {
			lore.add("&eClick: open its Supply Line in the research tree");
		}
		if (unit > 0) {
			lore.add("&eRight click: sell 1 &8| &eShift: a stack");
			lore.add("&eQ: sell every one you carry");
		}
		if (enchanted && lock != null) {
			return Icon.gui("locked").name("&7" + Selling.name(id)).lore(lore);
		}
		return Icon.of(CustomItems.resolve(id, 1)).lore(lore);
	}

	private void clicked(Entry entry, ClickType click) {
		// Two clicks in the same instant are one click; a double click also sends a pick-all that is ignored here.
		if (player.tickCount - lastClick < 2) {
			return;
		}
		if (click == ClickType.DROP || click == ClickType.CTRL_DROP) {
			lastClick = player.tickCount;
			sell(entry, Integer.MAX_VALUE);
		} else if (click.isLeft) {
			lastClick = player.tickCount;
			buy(entry, click.shift);
		} else if (click.isRight) {
			lastClick = player.tickCount;
			sell(entry, click.shift ? CustomItems.resolve(entry.id(), 1).getMaxStackSize() : 1);
		}
		refresh();
	}

	@Override
	protected void draw() {
		List<Entry> shown = entries();
		int pages = Math.max(1, (shown.size() + PAGE - 1) / PAGE);
		page = Math.min(page, pages - 1);
		for (int i = 0; i < PAGE && page * PAGE + i < shown.size(); i++) {
			Entry entry = shown.get(page * PAGE + i);
			set(slotOf(i), icon(entry), click -> clicked(entry, click));
		}
		if (shown.isEmpty()) {
			set(22, Icon.of(Items.COBWEB).name(query == null ? "&7Nothing here" : "&7Nothing matches &f" + query));
		}
		// Top bar: filter, crate, purse, chip, search. The purse is shown here and nowhere else.
		cycle(0, Icon.of(Items.BOOK), "Showing", FILTERS, filter, index -> {
			filter = index;
			page = 0;
			refresh();
		});
		set(2, Icon.of(Items.HOPPER).name("&aHand in goods").lore("&7Put goods in a crate", "&7and sell them in one go.", "&8Also /sell"), () -> SellMenu.open(player));
		set(4, Icon.of(Items.GOLD_INGOT).name("&6Purse &f" + Txt.num(Coins.purse(player.getUUID()))));
		set(6, Icon.of(Items.REDSTONE_LAMP).name("&dChip tweaks").lore("&7Small changes to your chip", "&7that last until you fall."), () -> new ChipMenu(player).open());
		set(8, Icon.gui("search").name("&eSearch")
			.lore(query == null ? "&7Click to type a search" : "&7Showing: &f" + query, "&8Right click to clear"), this::searchClicked);
		// Bottom bar: Back and Close in the corners, the page arrows next to them.
		button(bottom(0), Icon.gui("back").name("&eBack to Market"), () -> MarketMenu.open(player));
		if (page > 0) {
			set(bottom(1), Icon.gui("prev").name("&ePrevious page"), () -> turn(-1));
		}
		set(bottom(4), Icon.of(Items.PAPER).name("&fPage " + (page + 1) + " of " + pages)
			.lore("&7" + shown.size() + (shown.size() == 1 ? " good" : " goods")).count(Math.min(page + 1, 64)));
		if (page < pages - 1) {
			set(bottom(7), Icon.gui("next").name("&eNext page"), () -> turn(1));
		}
	}

	private void searchClicked(ClickType click) {
		if (click.isRight) {
			query = null;
			page = 0;
			refresh();
			return;
		}
		TextInput.ask(player, "&8Search", query == null ? "" : query, text -> {
			query = text.isBlank() ? null : text;
			page = 0;
			open();
		});
	}

	private void turn(int delta) {
		page += delta;
		refresh();
	}

	private void buy(Entry entry, boolean stack) {
		String id = entry.id();
		if (ItemDiscovery.isEnchanted(id)) {
			bought(id, ItemDiscovery.buyEnchanted(player, id, stack ? CustomItems.resolve(id, 1).getMaxStackSize() : 1), 1);
			return;
		}
		if (!entry.sold()) {
			if (ItemDiscovery.isStackUnlocked(player, id)) {
				int count = stack ? CustomItems.resolve(id, 1).getMaxStackSize() : 1;
				bought(id, ItemDiscovery.buyStackUnlocked(player, id, count), 1);
				return;
			}
			ResearchPerk line = ResearchPerks.supplyFor(id);
			if (line != null) {
				ResearchPerks.open(player, line);
				return;
			}
			Selling.fail(player, "The stores do not sell that.");
			return;
		}
		int packs = stack ? Math.max(1, CustomItems.resolve(id, 1).getMaxStackSize() / entry.per()) : 1;
		bought(id, Shop.buy(player, entry, packs), packs * entry.per());
	}

	private void bought(String id, Shop.Bought bought, int wanted) {
		if (bought.error() != null) {
			Selling.fail(player, bought.error());
			return;
		}
		Txt.send(player, "&aBought &f" + Txt.num(bought.items()) + " " + Selling.name(id) + " &afor &6" + Txt.num(bought.paid()) + "&a."
			+ (bought.items() < wanted ? " &8Only that much fit in your pack." : ""));
		Sfx.playTo(player, SoundEvents.ITEM_PICKUP, 0.6f, 1.2f);
	}

	private void sell(Entry entry, int limit) {
		if (Shop.sellPrice(entry.id()) <= 0) {
			Selling.fail(player, Selling.NOT_BOUGHT);
			return;
		}
		List<Selling.Take> plan = Selling.plan(player.getInventory(), 0, Inventory.INVENTORY_SIZE, entry.id(), limit);
		if (plan.isEmpty()) {
			Selling.fail(player, "You carry no plain " + Selling.name(entry.id()) + " to sell.");
			return;
		}
		Selling.report(player, Selling.sell(player, player.getInventory(), plan));
	}

	/** Plain stacks of this item in the inventory, the ones the stores would take. */
	private int carried(String id) {
		int count = 0;
		for (Selling.Take take : Selling.plan(player.getInventory(), 0, Inventory.INVENTORY_SIZE, id, Integer.MAX_VALUE)) {
			count += take.count();
		}
		return count;
	}
}
