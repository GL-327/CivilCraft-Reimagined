package com.civilcraft.items;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * {@code /customitems} and {@code /recipe}: the catalogue. It opens on a front page of shelves. A shelf is a
 * searchable list with a filter each for kind, rarity, tier and source along its top bar.
 */
public final class ItemBrowser extends PagedMenu<CustomItem> {
	private static final int TIERS = 6;

	/** The shelves in the order the front page shows them. Every kind of item sits on exactly one. */
	enum Shelf {
		WEAPONS("Weapons", Items.IRON_SWORD, "Swords, daggers, spears, battle axes, bows and staves",
			ItemKind.SWORD, ItemKind.DAGGER, ItemKind.SPEAR, ItemKind.AXE, ItemKind.BOW, ItemKind.STAFF),
		ARMOR("Armour", Items.IRON_CHESTPLATE, "Helmets, chestplates, leggings and boots",
			ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS),
		TOOLS("Tools", Items.IRON_PICKAXE, "Pickaxes, axes, hoes, shovels and fishing rods",
			ItemKind.PICKAXE, ItemKind.TOOL_AXE, ItemKind.HOE, ItemKind.SHOVEL, ItemKind.FISHING_ROD),
		RELICS("Relics", Items.TOTEM_OF_UNDYING, "Charms that work from the relic bag", ItemKind.RELIC),
		PETS("Pets", Items.BONE, "Companions that level with your skills", ItemKind.PET),
		MATERIALS("Materials", Items.IRON_INGOT, "What the rest is made of", ItemKind.MATERIAL),
		SUPPLIES("Supplies", Items.BREWING_STAND, "Consumables and stations", ItemKind.CONSUMABLE, ItemKind.STATION);

		final String label;
		final Item icon;
		final String about;
		final List<ItemKind> kinds;

		Shelf(String label, Item icon, String about, ItemKind... kinds) {
			this.label = label;
			this.icon = icon;
			this.about = about;
			this.kinds = List.of(kinds);
		}

		static @Nullable Shelf of(ItemKind kind) {
			for (Shelf shelf : values()) {
				if (shelf.kinds.contains(kind)) {
					return shelf;
				}
			}
			return null;
		}
	}

	private final boolean recipesOnly;
	private final @Nullable Shelf shelf;
	private final @Nullable String preset;
	private @Nullable ItemKind kind;
	private @Nullable Rarity rarity;
	private int tier = -1;
	private @Nullable Source source;

	private ItemBrowser(ServerPlayer player, boolean recipesOnly, @Nullable Shelf shelf, @Nullable String preset) {
		super(player, (recipesOnly ? "&8Recipes: " : "&8Items: ") + (shelf != null ? shelf.label : preset != null ? preset : "everything"));
		this.recipesOnly = recipesOnly;
		this.shelf = shelf;
		this.preset = preset;
	}

	/** Shows one item's recipe page (other menus link here); an unknown id does nothing. */
	public static void openItem(ServerPlayer player, String id) {
		CustomItem item = CustomItems.find(id);
		if (item != null) {
			new ItemPage(player, item).open();
		}
	}

	/** The front page, or with a search text the matching items. A search that matches exactly one item goes straight to its page. */
	static void open(ServerPlayer player, boolean recipesOnly, @Nullable String search) {
		if (search == null || search.isBlank()) {
			new Shelves(player, recipesOnly).open();
			return;
		}
		ItemBrowser browser = new ItemBrowser(player, recipesOnly, null, search.trim());
		List<CustomItem> found = browser.entries();
		if (found.size() == 1) {
			new ItemPage(player, found.get(0)).open();
			return;
		}
		browser.open();
	}

	private static boolean craftable(CustomItem item) {
		return !Recipes.byResult(item.id()).isEmpty() || !Recipes.byBase(item.id()).isEmpty();
	}

	/** "Battle axe" from the kind's tooltip footer. */
	static String kindName(ItemKind kind) {
		String footer = kind.footer();
		return footer.charAt(0) + footer.substring(1).toLowerCase(Locale.ROOT);
	}

	private static String kindPlural(ItemKind kind) {
		return switch (kind) {
			case STAFF -> "Staves";
			case LEGGINGS, BOOTS -> kindName(kind);
			default -> kindName(kind) + "s";
		};
	}

	@Override
	protected List<CustomItem> entries() {
		List<CustomItem> items = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (recipesOnly && !craftable(item) || shelf != null && !shelf.kinds.contains(item.kind())
				|| preset != null && !plain(item).contains(preset.toLowerCase(Locale.ROOT))) {
				continue;
			}
			if (kind != null && item.kind() != kind || rarity != null && item.rarity() != rarity
				|| tier >= 0 && item.tier() != tier || source != null && item.source() != source) {
				continue;
			}
			items.add(item);
		}
		items.sort(Comparator.<CustomItem>comparingInt(CustomItem::tier).thenComparingInt(item -> item.rarity().ordinal())
			.thenComparing(item -> item.name().toLowerCase(Locale.ROOT)));
		return items;
	}

	@Override
	protected Icon icon(CustomItem item) {
		List<String> lore = new ArrayList<>();
		lore.add("");
		lore.add("&8Tier " + item.tier() + " | " + item.source().displayName());
		if (isAdminList()) {
			lore.add("&eClick: get a copy &7(shift: a full stack)");
			lore.add("&eRight click: recipe and details");
		} else {
			lore.add("&eClick to see how it is made and used");
		}
		return Icon.of(CustomItems.stack(item.id(), 1)).lore(lore);
	}

	@Override
	protected void clicked(CustomItem item, ClickType click) {
		if (isAdminList() && !click.isRight) {
			int count = click.shift ? item.stackSize() : 1;
			player.getInventory().placeItemBackInInventory(CustomItems.stack(item.id(), count), Prediction.SERVER_ONLY);
			Txt.actionBar(player, "&aGave " + count + " " + item.name());
			return;
		}
		new ItemPage(player, item).open();
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String searchText(CustomItem item) {
		return plain(item);
	}

	@Override
	protected String emptyText() {
		return "&7Nothing matches these filters";
	}

	@Override
	protected void draw() {
		super.draw();
		List<ItemKind> kinds = shelf == null ? List.of() : shelf.kinds;
		if (kinds.size() > 1) {
			List<String> names = new ArrayList<>(List.of("All"));
			kinds.forEach(each -> names.add(kindPlural(each)));
			cycle(0, Icon.of(shelf.icon), "Kind", names, kind == null ? 0 : kinds.indexOf(kind) + 1, index -> {
				kind = index == 0 ? null : kinds.get(index - 1);
				filtered();
			});
		}
		List<String> rarities = new ArrayList<>(List.of("All"));
		for (Rarity each : Rarity.values()) {
			rarities.add(each.displayName());
		}
		cycle(2, Icon.of(Items.NETHER_STAR), "Rarity", rarities, rarity == null ? 0 : rarity.ordinal() + 1, index -> {
			rarity = index == 0 ? null : Rarity.values()[index - 1];
			filtered();
		});
		List<String> tiers = new ArrayList<>(List.of("All"));
		for (int each = 0; each < TIERS; each++) {
			tiers.add("Tier " + each);
		}
		cycle(4, Icon.of(Items.EXPERIENCE_BOTTLE), "Tier", tiers, tier + 1, index -> {
			tier = index - 1;
			filtered();
		});
		List<String> sources = new ArrayList<>(List.of("Any"));
		for (Source each : Source.values()) {
			sources.add(each.displayName());
		}
		cycle(6, Icon.of(Items.CHEST), "Source", sources, source == null ? 0 : source.ordinal() + 1, index -> {
			source = index == 0 ? null : Source.values()[index - 1];
			filtered();
		});
	}

	private void filtered() {
		firstPage();
		refresh();
	}

	private boolean isAdminList() {
		return !recipesOnly && Perms.isAdmin(player);
	}

	private static String plain(CustomItem item) {
		return item.name().toLowerCase(Locale.ROOT);
	}

	/** The front page: one icon a shelf with how much is on it, and the whole catalogue as one list. */
	private static final class Shelves extends Menu {
		private final boolean recipesOnly;

		Shelves(ServerPlayer player, boolean recipesOnly) {
			super(player, recipesOnly ? "&8Recipes" : "&8Item Catalog", Layout.height(Shelf.values().length + 1));
			this.recipesOnly = recipesOnly;
		}

		@Override
		protected void draw() {
			Shelf[] shelves = Shelf.values();
			int[] counts = new int[shelves.length];
			int total = 0;
			for (CustomItem item : CustomItems.all()) {
				Shelf shelf = Shelf.of(item.kind());
				if (shelf != null && (!recipesOnly || craftable(item))) {
					counts[shelf.ordinal()]++;
					total++;
				}
			}
			String unit = recipesOnly ? " you can craft" : " items";
			int[] slots = Layout.grid(1, shelves.length + 1);
			for (int i = 0; i < shelves.length; i++) {
				Shelf shelf = shelves[i];
				set(slots[i], Icon.of(shelf.icon).name("&6" + shelf.label).lore("&7" + shelf.about, "&f" + counts[i] + "&7" + unit, "", "&eClick to browse"),
					() -> new ItemBrowser(player, recipesOnly, shelf, null).open());
			}
			set(slots[shelves.length], Icon.of(Items.COMPASS).name("&6Everything").lore("&7The whole catalogue in one list", "&f" + total + "&7" + unit, "",
				"&eClick to browse", "&eRight click to search by name"), click -> {
				if (click.isRight) {
					TextInput.ask(player, "&8Search", "", text -> ItemBrowser.open(player, recipesOnly, text));
				} else {
					new ItemBrowser(player, recipesOnly, null, null).open();
				}
			});
			List<String> help = new ArrayList<>(List.of("&7Click an item for its recipe, where", "&7it comes from and what it is used in."));
			if (!recipesOnly && Perms.isAdmin(player)) {
				help.add("&eAdmins: click an item in a list for a copy");
			}
			set(4, Icon.of(recipesOnly ? Items.KNOWLEDGE_BOOK : Items.ENDER_CHEST).name(recipesOnly ? "&6Recipes" : "&6Item Catalog").lore(help));
		}
	}
}
