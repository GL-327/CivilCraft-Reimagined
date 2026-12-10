package com.civilcraft.economy.shop;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.shop.ShopCatalog.Category;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItems;
import com.civilcraft.politics.Taxes;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** One category of the shop. Left click buys, right click sells, shift moves a stack, Q sells everything of that item. */
final class ShopMenu extends PagedMenu<Entry> {
	private final Category category;

	ShopMenu(ServerPlayer player, Category category) {
		super(player, "&8" + category.label);
		this.category = category;
		autoRefresh(40);
	}

	@Override
	protected List<Entry> entries() {
		return ShopCatalog.in(category).stream().filter(Shop::available).toList();
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected Icon icon(Entry entry) {
		long unit = Shop.sellPrice(entry.id());
		long buy = entry.buy() > 0 ? Shop.buyCost(entry.buy(), 1, Shop.buyPermille()) : 0;
		List<String> lore = new ArrayList<>();
		lore.add(buy > 0 ? "&7Buy " + (entry.per() > 1 ? "&fx" + entry.per() + " " : "") + "&6" + Txt.num(buy) : "&8Not for sale");
		if (unit > 0) {
			int tax = Taxes.rate(Taxes.Kind.SHOP_SELL);
			lore.add("&7Sell &6" + Txt.num(unit) + " &8(after " + Taxes.Kind.SHOP_SELL.format(tax) + " tax)");
			Shop.Raw raw = Shop.raw(entry.id());
			lore.add("&8Sold today " + Txt.num(raw == null ? 0 : Shop.soldToday(player.getUUID(), raw.id())) + "/" + Txt.num(Config.get().shopDailyCap) + ", then " + Config.get().shopOverCapPercent + "%");
		} else {
			lore.add("&8Not bought");
		}
		lore.add("&eLeft: buy &8| &eRight: sell &8| &eShift: stack &8| &eQ: sell all");
		return Icon.of(CustomItems.resolve(entry.id(), 1)).lore(lore);
	}

	@Override
	protected void clicked(Entry entry, ClickType click) {
		if (click == ClickType.DROP || click == ClickType.CTRL_DROP) {
			sell(entry, Integer.MAX_VALUE);
		} else if (click.isLeft && entry.buy() > 0) {
			int stack = click.shift ? CustomItems.resolve(entry.id(), 1).getMaxStackSize() / Math.max(1, entry.per()) : 1;
			long cost = Shop.buy(player, entry, Math.max(1, stack));
			Txt.send(player, cost < 0 ? "&cYou cannot afford that." : "&aBought for &6" + Txt.num(cost) + "&a.");
		} else if (click.isRight) {
			sell(entry, click.shift ? CustomItems.resolve(entry.id(), 1).getMaxStackSize() : 1);
		}
		refresh();
	}

	@Override
	protected void draw() {
		super.draw();
		set(4, Icon.of(Items.GOLD_INGOT).name("&6Purse &f" + Txt.num(Coins.purse(player.getUUID()))));
		set(2, Icon.of(Items.REDSTONE_LAMP).name("&dBuffs").lore("&7Chip tweaks that last", "&7until you fall."), () -> new ChipMenu(player).open());
		set(6, Icon.of(Items.HOPPER).name("&eSell held item").lore("&7Sells the stack in your hand", "&7at the shop's price."), () -> {
			String id = CustomItems.idOf(player.getMainHandItem());
			long received = id == null ? -1 : Shop.sell(player, id, player.getMainHandItem().getCount());
			Shop.report(player, received, 1);
			refresh();
		});
	}

	private void sell(Entry entry, int limit) {
		Shop.report(player, Shop.sell(player, entry.id(), limit), 1);
	}
}
