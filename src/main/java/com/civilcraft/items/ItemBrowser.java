package com.civilcraft.items;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** {@code /customitems} and {@code /recipe}: every custom item, searchable, with tabs by tier and a button for the source. */
public final class ItemBrowser extends PagedMenu<CustomItem> {
	private static final int TIERS = 6;
	private static final int SOURCE_SLOT = 8;

	private final boolean recipesOnly;
	private final @Nullable String preset;
	private @Nullable Source source;

	private ItemBrowser(ServerPlayer player, boolean recipesOnly, @Nullable String preset) {
		super(player, recipesOnly ? "&8Recipes" + (preset == null ? "" : ": " + preset) : "&8Custom Items", 6);
		this.recipesOnly = recipesOnly;
		this.preset = preset;
	}

	/** Shows one item's recipe page (other menus link here); an unknown id does nothing. */
	public static void openItem(ServerPlayer player, String id) {
		CustomItem item = CustomItems.find(id);
		if (item != null) {
			new ItemPage(player, item).open();
		}
	}

	/** With a search text that matches exactly one item, goes straight to its page. */
	static void open(ServerPlayer player, boolean recipesOnly, @Nullable String search) {
		ItemBrowser browser = new ItemBrowser(player, recipesOnly, search == null || search.isBlank() ? null : search.trim());
		List<CustomItem> found = browser.entries();
		if (browser.preset != null && found.size() == 1) {
			new ItemPage(player, found.get(0)).open();
			return;
		}
		browser.open();
	}

	@Override
	protected List<CustomItem> entries() {
		List<CustomItem> items = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			boolean craftable = !Recipes.byResult(item.id()).isEmpty() || !Recipes.byBase(item.id()).isEmpty();
			boolean named = preset == null || plain(item).contains(preset.toLowerCase(Locale.ROOT));
			if ((!recipesOnly || craftable) && named) {
				items.add(item);
			}
		}
		items.sort(Comparator.<CustomItem>comparingInt(CustomItem::tier).thenComparing(item -> item.name().toLowerCase(Locale.ROOT)));
		return items;
	}

	@Override
	protected Icon icon(CustomItem item) {
		List<String> lore = new ArrayList<>();
		lore.add("&8Tier " + item.tier() + " - " + item.source().displayName());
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
	protected List<Tab<CustomItem>> tabs() {
		List<Tab<CustomItem>> tabs = new ArrayList<>();
		tabs.add(new Tab<>(Icon.of(Items.COMPASS).name("&fAll tiers"), this::inSource));
		for (int tier = 0; tier < TIERS; tier++) {
			int wanted = tier;
			tabs.add(new Tab<>(Icon.of(Items.IRON_INGOT).name("&eTier " + tier).count(tier + 1), item -> item.tier() == wanted && inSource(item)));
		}
		return tabs;
	}

	@Override
	protected void draw() {
		super.draw();
		set(SOURCE_SLOT, Icon.of(Items.CHEST).name("&eSource: &f" + (source == null ? "Any" : source.displayName())).lore("&7Click to change"), this::cycleSource);
	}

	private void cycleSource() {
		Source[] all = Source.values();
		source = source == null ? all[0] : source.ordinal() + 1 < all.length ? all[source.ordinal() + 1] : null;
		refresh();
	}

	private boolean inSource(CustomItem item) {
		return source == null || item.source() == source;
	}

	private boolean isAdminList() {
		return !recipesOnly && Perms.isAdmin(player);
	}

	private static String plain(CustomItem item) {
		return item.name().toLowerCase(Locale.ROOT);
	}
}
