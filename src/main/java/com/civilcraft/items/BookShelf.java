package com.civilcraft.items;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.items.enchant.EnchantBooks;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;

/** Every enchant book that has a recipe, one entry per enchant and level. */
final class BookShelf extends PagedMenu<String> {
	BookShelf(ServerPlayer player) {
		super(player, "&8Recipes: Enchanted Books");
	}

	/** How many books have a recipe. */
	static int count() {
		return keys().size();
	}

	private static List<String> keys() {
		Set<String> keys = new LinkedHashSet<>();
		for (Recipe recipe : Recipes.all()) {
			if (EnchantBooks.isKey(recipe.result()) && !recipe.isUpgrade()) {
				keys.add(recipe.result());
			}
		}
		return new ArrayList<>(keys);
	}

	@Override
	protected List<String> entries() {
		return keys();
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String searchText(String key) {
		return EnchantBooks.title(key);
	}

	@Override
	protected Icon icon(String key) {
		EnchantBooks.Contents book = EnchantBooks.parse(key);
		String color = book == null ? "&f" : String.format("&#%06x", EnchantBooks.rarity(book.level()).color());
		return Icon.of(CustomItems.resolve(key, 1)).name(color + EnchantBooks.title(key)).lore("&7Click for the recipe");
	}

	@Override
	protected void clicked(String key, ClickType click) {
		new ItemPage(player, key).open();
	}
}
