package com.civilcraft.items.enchant;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.shop.Shop;
import com.civilcraft.items.station.StationItems;
import com.civilcraft.skills.Perk;
import com.civilcraft.skills.Perks;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Items;

/** The Librarian at the Capitol: sells every enchant book at the catalog price and never buys one back. */
final class Librarian {
	private record Offer(Enchant enchant, int level) {
	}

	private static final class Menu extends PagedMenu<Offer> {
		Menu(ServerPlayer player) {
			super(player, "&8Enchanted Books");
			autoRefresh(100);
		}

		@Override
		protected List<Offer> entries() {
			List<Offer> offers = new ArrayList<>();
			for (Enchant enchant : Enchants.all()) {
				for (int level = 1; level <= enchant.shopMax(); level++) {
					if (enchant.price(level) > 0) {
						offers.add(new Offer(enchant, level));
					}
				}
				// Not on the shelf, but the Librarian knows of it and says where it turns up.
				if (enchant.shopMax() == 0 && enchant.registry()) {
					offers.add(new Offer(enchant, enchant.max()));
				}
			}
			return offers;
		}

		@Override
		protected List<Tab<Offer>> tabs() {
			return List.of(
				new Tab<>(Icon.of(Items.BOOKSHELF).name("&fAll"), offer -> true),
				new Tab<>(Icon.of(Items.ENCHANTED_BOOK).name("&dCivilCraft enchants"), offer -> offer.enchant().origin() != Enchant.Origin.VANILLA),
				new Tab<>(Icon.of(Items.BOOK).name("&7Vanilla enchants"), offer -> offer.enchant().origin() == Enchant.Origin.VANILLA),
				new Tab<>(Icon.of(Items.LECTERN).name("&7Found elsewhere"), offer -> !sold(offer)));
		}

		@Override
		protected boolean searchable() {
			return true;
		}

		@Override
		protected Icon icon(Offer offer) {
			List<String> lore = new ArrayList<>();
			if (!offer.enchant().text().isEmpty()) {
				lore.add("&7" + offer.enchant().describe(offer.level()));
			}
			if (sold(offer)) {
				lore.add("&7Price: &6" + Txt.num(price(player, offer)));
			} else {
				lore.add("&7Up to level " + Txt.roman(offer.enchant().max()) + ". Not sold here.");
				lore.add("&7" + offer.enchant().origin().where + ".");
			}
			lore.add("&8Fits: " + fits(offer.enchant()));
			if (sold(offer)) {
				lore.add("&eClick to buy");
			}
			return Icon.of(EnchantBooks.of(offer.enchant().id(), offer.level()))
				.name(color(offer.level()) + Enchants.label(offer.enchant().id(), offer.level()))
				.lore(lore);
		}

		@Override
		protected void clicked(Offer offer, ClickType click) {
			if (!sold(offer)) {
				Txt.actionBar(player, "&7" + offer.enchant().origin().where);
				return;
			}
			long price = price(player, offer);
			String label = Enchants.label(offer.enchant().id(), offer.level());
			if (!Coins.take(player.getUUID(), price, Reason.SHOP_PURCHASE, "Book " + label)) {
				Txt.actionBar(player, "&cYou need " + Txt.num(price) + " coins in your purse");
				return;
			}
			StationItems.give(player, EnchantBooks.of(offer.enchant().id(), offer.level()));
			Txt.actionBar(player, "&7Bought &f" + label + " &7for &6" + Txt.num(price));
			refresh();
		}
	}

	private Librarian() {
	}

	static void init() {
		StationTypes.register(StationType.of("librarian", "&dLibrarian")
			.npc(VillagerProfession.LIBRARIAN)
			.prompt("Browse books")
			.dress((host, station) -> Dressing.label(host, 2.5, List.of(Txt.of("&dLibrarian"), Txt.of("&8Applied Research"))))
			.onUse((player, station) -> new Menu(player).open()));
	}

	/** The shelf price after Lore Keeper and the Night Market, rounded up like every other shop. */
	static long price(ServerPlayer player, Offer offer) {
		long base = Enchants.shopPrice(offer.enchant().id(), offer.level(), Perks.value(player, Perk.LORE_KEEPER));
		return Shop.buyCost(base, 1, Shop.buyPermille());
	}

	/** Only priced levels are for sale; the rest are listed to say where they are found. */
	static boolean sold(Offer offer) {
		return offer.enchant().price(offer.level()) > 0;
	}

	private static String color(int level) {
		return "&" + switch (EnchantBooks.rarity(level)) {
			case UNCOMMON -> "a";
			case RARE -> "9";
			case EPIC -> "5";
			default -> "6";
		};
	}

	private static String fits(Enchant enchant) {
		List<String> names = new ArrayList<>();
		enchant.applies().stream().sorted().forEach(kind -> names.add(kind.footer().toLowerCase()));
		return String.join(", ", names);
	}
}
