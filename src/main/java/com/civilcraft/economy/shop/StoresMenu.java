package com.civilcraft.economy.shop;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.shop.ShopCatalog.Category;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** {@code /shop}: the site stores over the chip's order line. Every shelf, selling, recent sales and chip tweaks. */
final class StoresMenu extends Menu {
	private StoresMenu(ServerPlayer player) {
		super(player, "&8Site Stores", 5);
	}

	static void open(ServerPlayer player) {
		new StoresMenu(player).open();
	}

	@Override
	protected void draw() {
		set(4, Icon.of(Items.BARREL).name("&6Site Stores").lore("&7Site procurement takes orders over", "&7your chip, so the stores answer", "&7wherever you stand.", "",
			"&7Purse: &6" + Txt.num(Coins.purse(player.getUUID()))));
		Category[] categories = Category.values();
		int[] first = Layout.row(1, 5);
		int[] second = Layout.row(2, 5);
		for (int i = 0; i < categories.length; i++) {
			Category category = categories[i];
			set(i < 5 ? first[i] : second[i - 5], shelf(category), () -> new ShopMenu(player, category).open());
		}
		int[] actions = Layout.row(3, 4);
		set(actions[0], Icon.of(Items.SPYGLASS).name("&eEvery shelf").lore("&7All goods in one list,", "&7with search."), () -> new ShopMenu(player, null).open());
		set(actions[1], Icon.of(Items.HOPPER).name("&aHand in goods").lore("&7Put goods in a crate", "&7and sell them in one go.", "&8Also /sell"), () -> SellMenu.open(player));
		set(actions[2], Icon.of(Items.CLOCK).name("&eRecent sales").lore("&7Take back something you sold", "&7for what you were paid.", "&8Also /sell recent"), () -> RecentSalesMenu.open(player));
		set(actions[3], Icon.of(Items.REDSTONE_LAMP).name("&dChip tweaks").lore("&7Small changes to your chip", "&7that last until you fall."), () -> new ChipMenu(player).open());
	}

	private Icon shelf(Category category) {
		List<Entry> entries = ShopCatalog.in(category).stream().filter(Shop::available).toList();
		long sold = entries.stream().filter(Entry::sold).count();
		long bought = entries.stream().filter(Entry::bought).count();
		return Icon.of(icon(category)).name(category.title + " &8" + category.label)
			.lore("&7" + sold + " for sale", "&7" + bought + " bought", "", "&eClick to browse");
	}

	static Item icon(Category category) {
		return switch (category) {
			case MINING -> Items.IRON_PICKAXE;
			case FARMING -> Items.WHEAT;
			case FORAGING -> Items.OAK_LOG;
			case FISHING -> Items.COD;
			case MOB_DROPS -> Items.BONE;
			case BREWING -> Items.BREWING_STAND;
			case BUILDING -> Items.BRICKS;
			case FOOD -> Items.BREAD;
			case TOOLS -> Items.SHEARS;
			case STATIONS -> Items.LODESTONE;
		};
	}
}
