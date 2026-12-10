package com.civilcraft.economy.shop;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.items.CustomItems;
import com.civilcraft.vfx.Sfx;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

/** Your last few sales, each one taken back at what the stores paid for it. */
final class RecentSalesMenu extends Menu {
	private int lastClick = -100;

	private RecentSalesMenu(ServerPlayer player) {
		super(player, "&8Recent sales", 3);
	}

	static void open(ServerPlayer player) {
		new RecentSalesMenu(player).open();
	}

	@Override
	protected void draw() {
		set(4, Icon.of(Items.CLOCK).name("&eRecent sales").lore("&7Your last " + RecentSales.KEEP + " sales.", "&7Take one back for what you were paid.",
			"&8The tax on it is not returned.", "&8The list clears when the server restarts.", "", "&7Purse: &6" + Txt.num(Coins.purse(player.getUUID()))));
		List<RecentSales.Entry> entries = RecentSales.of(player.getUUID());
		if (entries.isEmpty()) {
			set(13, Icon.of(Items.COBWEB).name("&7No recent sales"));
			return;
		}
		int[] slots = Layout.row(1, entries.size());
		for (int i = 0; i < entries.size(); i++) {
			RecentSales.Entry entry = entries.get(i);
			set(slots[i], icon(entry), () -> takeBack(entry));
		}
	}

	private Icon icon(RecentSales.Entry entry) {
		Icon icon = CustomItems.exists(entry.id()) ? Icon.of(CustomItems.resolve(entry.id(), 1)) : Icon.of(Items.BARRIER);
		return icon.name("&f" + Selling.name(entry.id()) + " &7x" + Txt.num(entry.count()))
			.count(Math.min(entry.count(), 64))
			.lore("&7You were paid &6" + Txt.num(entry.price()), "&7Take it back for &6" + Txt.num(entry.price()), "", "&eClick to take back");
	}

	private void takeBack(RecentSales.Entry entry) {
		// A double click must not take back the next sale as well once this one leaves the list.
		if (player.tickCount - lastClick < 4) {
			return;
		}
		lastClick = player.tickCount;
		String error = RecentSales.takeBack(player, entry.serial());
		if (error != null) {
			Selling.fail(player, error);
		} else {
			Txt.send(player, "&aTook back &f" + Txt.num(entry.count()) + " " + Selling.name(entry.id()) + " &afor &6" + Txt.num(entry.price()) + "&a.");
			Sfx.play(player.level(), player.position(), SoundEvents.ITEM_PICKUP, 0.6f, 1f);
		}
		refresh();
	}
}
