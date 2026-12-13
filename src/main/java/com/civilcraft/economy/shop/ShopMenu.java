package com.civilcraft.economy.shop;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * One shelf of the stores, or every shelf when the category is null. Left click buys, right click sells, shift does a
 * stack and Q sells every one you carry. Selling here takes plain stacks from anywhere in the inventory.
 */
final class ShopMenu extends PagedMenu<Entry> {
	private final @Nullable Category category;
	private int lastClick = -100;

	ShopMenu(ServerPlayer player, @Nullable Category category) {
		super(player, "&8" + (category == null ? "Site Stores" : category.label));
		this.category = category;
		autoRefresh(40);
	}

	@Override
	protected List<Entry> entries() {
		return (category == null ? ShopCatalog.all() : ShopCatalog.in(category)).stream().filter(Shop::available).toList();
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String searchText(Entry entry) {
		return Selling.name(entry.id());
	}

	@Override
	protected List<Tab<Entry>> tabs() {
		return List.of(new Tab<>(Icon.of(Items.BOOK).name("&fEverything"), entry -> true),
			new Tab<>(Icon.of(Items.GOLD_NUGGET).name("&fFor sale"), Entry::sold),
			new Tab<>(Icon.of(Items.HOPPER).name("&fBought here"), Entry::bought));
	}

	@Override
	protected int tabSlots() {
		// One button that steps through the tabs, so the top bar keeps room for the purse and the buttons.
		return 1;
	}

	@Override
	protected Icon icon(Entry entry) {
		List<String> lore = new ArrayList<>();
		if (category == null) {
			lore.add("&8" + entry.category().label);
		}
		boolean discovered = ItemDiscovery.canBuy(player, entry.id());
		boolean stackUnlocked = ItemDiscovery.isStackUnlocked(player, entry.id());
		boolean canBuyEntry = entry.sold() || stackUnlocked;
		long buyUnit = entry.sold() ? Shop.buyCost(entry.buy(), 1, Shop.buyPermille())
			: stackUnlocked ? Shop.buyCost(ItemDiscovery.stackUnlockBuyPrice(entry.id()), 1, Shop.buyPermille()) : 0;
		if (canBuyEntry && discovered) {
			lore.add("&7Buy " + (entry.sold() && entry.per() > 1 ? "&fx" + entry.per() + " " : "") + "&6" + Txt.num(buyUnit)
				+ (entry.sold() && entry.per() > 1 ? "" : " &8each") + (stackUnlocked && !entry.sold() ? " &a(supply line)" : ""));
		} else if (entry.sold()) {
			lore.add("&cLocked: Make or find 1 first to buy!");
			lore.add("&8(Base price: " + Txt.num(buyUnit) + " coins)");
		} else if (ResearchPerks.supplyFor(entry.id()) != null) {
			lore.add("&8Not sold yet");
			lore.add("&7Research &f" + ResearchPerks.supplyFor(entry.id()).name() + " &7to buy it here");
			lore.add("&7for &6" + Txt.num(ItemDiscovery.stackUnlockBuyPrice(entry.id())) + " &8each");
		} else {
			lore.add("&8Not for sale");
		}
		long unit = Shop.sellPrice(entry.id());
		if (unit > 0) {
			lore.add("&7Sells for &6" + Txt.num(unit) + " &8each, less " + Taxes.Kind.SHOP_SELL.format(Taxes.rate(Taxes.Kind.SHOP_SELL)) + " tax");
			Shop.Raw raw = Shop.raw(entry.id());
			if (raw != null) {
				lore.add("&8Sold today " + Txt.num(Shop.soldToday(player.getUUID(), raw.id())) + "/" + Txt.num(Config.get().shopDailyCap)
					+ ", then " + Config.get().shopOverCapPercent + "%");
			}
			int carried = carried(entry.id());
			if (carried > 0) {
				lore.add("&7You carry &f" + Txt.num(carried));
			}
		} else {
			lore.add("&8Not bought");
		}
		lore.add("");
		if (canBuyEntry && discovered) {
			lore.add("&eClick: buy " + (entry.sold() && entry.per() > 1 ? "x" + entry.per() : "1") + " &8| &eShift: a stack");
		} else if (!entry.sold() && ResearchPerks.supplyFor(entry.id()) != null) {
			lore.add("&eClick: open its Supply Line in the research tree");
		}
		if (unit > 0) {
			lore.add("&eRight click: sell 1 &8| &eShift: a stack");
			lore.add("&eQ: sell every one you carry");
		}
		return Icon.of(CustomItems.resolve(entry.id(), 1)).lore(lore);
	}

	@Override
	protected void clicked(Entry entry, ClickType click) {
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
		super.draw();
		set(2, Icon.of(Items.REDSTONE_LAMP).name("&dChip tweaks").lore("&7Small changes to your chip", "&7that last until you fall."), () -> new ChipMenu(player).open());
		set(4, Icon.of(Items.GOLD_INGOT).name("&6Purse &f" + Txt.num(Coins.purse(player.getUUID()))));
		set(6, Icon.of(Items.HOPPER).name("&aHand in goods").lore("&7Put goods in a crate", "&7and sell them in one go.", "&8Also /sell"), () -> SellMenu.open(player));
		set(45, Icon.of(Items.ARROW).name("&7Back to Market"), () -> MarketMenu.open(player));
	}

	private void buy(Entry entry, boolean stack) {
		if (!entry.sold()) {
			if (ItemDiscovery.isStackUnlocked(player, entry.id())) {
				int count = stack ? CustomItems.resolve(entry.id(), 1).getMaxStackSize() : 1;
				Shop.Bought bought = ItemDiscovery.buyStackUnlocked(player, entry.id(), count);
				if (bought.error() != null) {
					Selling.fail(player, bought.error());
					return;
				}
				Txt.send(player, "&aBought &f" + Txt.num(bought.items()) + " " + Selling.name(entry.id()) + " &afor &6" + Txt.num(bought.paid()) + "&a.");
				Sfx.playTo(player, SoundEvents.ITEM_PICKUP, 0.6f, 1.2f);
				return;
			}
			ResearchPerk line = ResearchPerks.supplyFor(entry.id());
			if (line != null) {
				ResearchPerks.open(player, line);
				return;
			}
			Selling.fail(player, "The stores do not sell that.");
			return;
		}
		if (!ItemDiscovery.canBuy(player, entry.id())) {
			Selling.fail(player, "Make or find 1 " + Selling.name(entry.id()) + " first to unlock buying it!");
			return;
		}
		int packs = stack ? Math.max(1, CustomItems.resolve(entry.id(), 1).getMaxStackSize() / entry.per()) : 1;
		Shop.Bought bought = Shop.buy(player, entry, packs);
		if (bought.error() != null) {
			Selling.fail(player, bought.error());
			return;
		}
		Txt.send(player, "&aBought &f" + Txt.num(bought.items()) + " " + Selling.name(entry.id()) + " &afor &6" + Txt.num(bought.paid()) + "&a."
			+ (bought.items() < packs * entry.per() ? " &8Only that much fit in your pack." : ""));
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
