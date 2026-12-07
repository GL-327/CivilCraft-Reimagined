package com.civilcraft.economy.bazaar;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.bazaar.Products.Product;
import com.civilcraft.economy.market.Order;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The player's open orders with cancel, and everything waiting to be claimed. */
final class OrdersMenu extends PagedMenu<OrdersMenu.Row> {
	record Row(Product product, Order order) {
	}

	OrdersMenu(ServerPlayer player) {
		super(player, "&8My orders", 4);
		autoRefresh(40);
	}

	@Override
	protected List<Row> entries() {
		List<Row> rows = new ArrayList<>();
		for (Product product : Products.all()) {
			for (Order order : MarketMakerService.maker().book(product.id()).ordersOf(player.getUUID())) {
				rows.add(new Row(product, order));
			}
		}
		return rows;
	}

	@Override
	protected Icon icon(Row row) {
		Order order = row.order();
		return Icon.of(BazaarMenu.stack(row.product().id(), 1)).name((order.buy ? "&aBuying " : "&6Selling ") + order.quantity + " of " + order.originalQuantity)
			.lore("&7Price &6" + Txt.num(order.price) + " &7each", order.buy ? "&7Held &6" + Txt.num(order.escrowedCoins()) + " &7coins" : "&7Held &f" + order.quantity + " &7items",
				"&cClick to cancel");
	}

	@Override
	protected void clicked(Row row, ClickType click) {
		if (Bazaar.cancel(player.getUUID(), row.product().id(), row.order().id)) {
			BazaarMenu.deliver(player);
		}
		refresh();
	}

	@Override
	protected void draw() {
		super.draw();
		Bazaar.Claim claim = Bazaar.claim(player.getUUID());
		int base = (getHeight() - 1) * 9;
		if (claim.isEmpty()) {
			set(base + 7, Icon.of(Items.HOPPER).name("&aClaim").lore("&7Nothing waiting"));
		} else {
			set(base + 7, Icon.of(Items.HOPPER).name("&aClaim").lore("&7Coins: &6" + Txt.num(claim.refund + claim.proceeds),
				"&7Items: &f" + claim.items.values().stream().mapToInt(Integer::intValue).sum()).glint(), () -> {
				BazaarMenu.deliver(player);
				refresh();
			});
		}
	}
}
