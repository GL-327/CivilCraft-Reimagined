package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import eu.pb4.sgui.api.ClickType;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Tax rates and bank interest. Whoever rules changes them with clicks; everyone else just reads them. */
final class TaxMenu extends Menu {
	private static final int INTEREST_STEP = 10;

	TaxMenu(ServerPlayer player) {
		super(player, "&8Taxes and interest", Layout.rows(Taxes.Kind.values().length) + 3);
		autoRefresh(40);
	}

	private boolean mayEdit() {
		return player.getUUID().equals(Government.ruler());
	}

	@Override
	protected void draw() {
		Taxes.Kind[] kinds = Taxes.Kind.values();
		int[] slots = Layout.grid(1, kinds.length);
		for (int i = 0; i < slots.length; i++) {
			Taxes.Kind kind = kinds[i];
			Icon icon = Icon.of(item(kind)).name("&6" + kind.label).lore("&7Now &f" + kind.format(Taxes.rate(kind)),
				"&7Bounds &f" + kind.format(kind.min) + " &7to &f" + kind.format(kind.ceiling(Government.isDictatorship())),
				"&7Moves &f" + kind.format(kind.weekly) + " &7a week");
			if (mayEdit()) {
				icon.lore("&eLeft click: raise, right click: lower", "&eShift: a quarter step");
			}
			set(slots[i], icon, click -> change(kind, click));
		}
		Icon interest = Icon.of(Items.GOLD_INGOT).name("&6Bank interest").lore(
			"&7Now &f" + String.format("%.2f", Government.bankInterestRate() * 100) + "% &7a week", "&7Bounds &f0% &7to &f1.5%", "&8Paid daily from the Treasury");
		if (mayEdit()) {
			interest.lore("&eLeft click: raise, right click: lower", "&eShift: smaller step");
		}
		set((1 + Layout.rows(kinds.length)) * 9 + 4, interest, this::changeInterest);
	}

	private void change(Taxes.Kind kind, ClickType click) {
		int step = click.shift ? Math.max(1, kind.weekly / 4) : kind.weekly;
		int delta = click.isLeft ? step : click.isRight ? -step : 0;
		if (delta == 0) {
			return;
		}
		boolean dictator = Government.isDictatorship();
		int value = Math.clamp(Taxes.rate(kind) + delta, kind.min, kind.ceiling(dictator));
		UUID me = player.getUUID();
		Politics.tell(player, Taxes.set(me, kind, value, Government.now()), kind.label + " is now " + kind.format(value) + ".");
		refresh();
	}

	private void changeInterest(ClickType click) {
		int step = click.shift ? INTEREST_STEP / 2 : INTEREST_STEP;
		int delta = click.isLeft ? step : click.isRight ? -step : 0;
		if (delta == 0) {
			return;
		}
		int value = Math.clamp(Math.round(Government.bankInterestRate() * 10_000) + delta, 0, Government.MAX_INTEREST_BP);
		Politics.tell(player, Powers.setInterest(player.getUUID(), value), "Bank interest is now " + String.format("%.2f", value / 100.0) + "% a week.");
		refresh();
	}

	private static Item item(Taxes.Kind kind) {
		return switch (kind) {
			case SALES -> Items.EMERALD;
			case SHOP_SELL -> Items.CHEST;
			case WEALTH -> Items.DIAMOND;
			case LAND -> Items.GRASS_BLOCK;
			case REWARD -> Items.NETHER_STAR;
			case CARAVAN -> Items.MINECART;
		};
	}
}
