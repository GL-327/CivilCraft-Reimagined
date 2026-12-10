package com.civilcraft.items;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.shop.Shop;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One item: its tooltip, how it is made on a 3x3 grid with the station and requirements, and where it is used. */
final class ItemPage extends Menu {
	private static final int INFO = 2;
	private static final int ITEM = 4;
	private static final int UPGRADE_TOGGLE = 6;
	/** The recipe's 3x3 grid starts here: columns 1 to 3 of the three middle rows. */
	private static final int GRID = 10;
	private static final int STATION = 14;
	private static final int ARROW = 23;
	private static final int RESULT = 25;
	private static final int GATES = 32;

	private final CustomItem item;
	private final List<Recipe> recipes = new ArrayList<>();
	private int index;
	private boolean showUpgraded;

	ItemPage(ServerPlayer player, CustomItem item) {
		super(player, "&8" + item.name(), 5);
		this.item = item;
		recipes.addAll(Recipes.byResult(item.id()));
		recipes.addAll(Recipes.byBase(item.id()));
	}

	@Override
	protected void draw() {
		ItemStack shown = CustomItems.stack(item.id(), 1);
		if (showUpgraded) {
			ItemData.setUpgraded(shown, true);
		}
		set(ITEM, Icon.of(shown), click -> {
			if (Perms.isAdmin(player) && !click.isRight) {
				player.getInventory().placeItemBackInInventory(shown.copy(), Prediction.SERVER_ONLY);
			}
		});
		if (item.hasUpgrade()) {
			set(UPGRADE_TOGGLE, Icon.of(Items.NETHER_STAR).name("&eShowing: &f" + (showUpgraded ? item.upgradePrefix() : "Normal"))
				.lore("&7Click to see the other form"), () -> {
				showUpgraded = !showUpgraded;
				refresh();
			});
		}
		drawRecipe();
		// Dark panes behind the recipe, as on the crafting grid, so the 3x3 shows with its empty cells.
		fill(9, 35, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));
		set(INFO, Icon.of(Items.NAME_TAG).name("&eAbout this item").lore(
			"&7Kind: &f" + ItemBrowser.kindName(item.kind()),
			"&7Rarity: " + String.format("&#%06x", item.rarity().color()) + item.rarity().displayName(),
			"&7Tier: &f" + item.tier(),
			"&7Source: &f" + item.source().displayName(),
			Shop.sellPrice(item.id()) > 0 ? "&7Sells to the stores for &6" + Txt.num(Shop.sellPrice(item.id())) + " coins" : "&7Cannot be sold to the stores"));
		set(bottom(4), Icon.of(Items.BOOKSHELF).name("&eUsed in").lore("&7Recipes that need this item"), () -> new UsedIn(player, item.id(), item.name()).open());
	}

	private void drawRecipe() {
		if (recipes.isEmpty()) {
			set(22, Icon.of(Items.PAPER).name("&7No crafting recipe").lore("&8Source: " + item.source().displayName()));
			return;
		}
		Recipe recipe = recipes.get(index);
		for (int y = 0; y < Recipe.SIZE; y++) {
			for (int x = 0; x < Recipe.SIZE; x++) {
				Recipe.Ingredient ingredient = recipe.displayCell(x, y);
				int slot = GRID + y * 9 + x;
				if (ingredient != null) {
					set(slot, ingredientIcon(ingredient), () -> openIngredient(ingredient));
				} else {
					leaveEmpty(slot);
				}
			}
		}
		set(ARROW, Icon.of(Items.ARROW).name("&7Makes"));
		set(RESULT, Icon.of(CustomItems.resolve(recipe.result(), recipe.resultCount())));
		Icon station = Icon.of(recipe.station() == Station.GRID ? Items.CRAFTING_TABLE : Items.ENCHANTING_TABLE).name("&6" + recipe.station().displayName());
		if (recipe.isUpgrade()) {
			station.lore("&7Upgrades your " + item.name() + " in place", "&7Reforge, enchants and counters are kept", "&7The centre item is not consumed");
		} else if (recipe.station() == Station.GRID) {
			station.lore("&7Use &e/craft");
		}
		set(STATION, station);
		if (!recipe.gates().isEmpty()) {
			List<String> lines = new ArrayList<>();
			for (Recipe.Gate gate : recipe.gates()) {
				lines.add((Gates.open(player, gate) ? "&a" : "&c") + Gates.describe(gate));
			}
			set(GATES, Icon.of(Items.TRIPWIRE_HOOK).name("&eRequirements").lore(lines));
		}
		if (recipes.size() > 1) {
			String position = " &7(" + (index + 1) + "/" + recipes.size() + ")";
			set(bottom(2), Icon.of(Items.ARROW).name("&ePrevious recipe" + position), () -> turn(-1));
			set(bottom(6), Icon.of(Items.ARROW).name("&eNext recipe" + position), () -> turn(1));
		}
	}

	private Icon ingredientIcon(Recipe.Ingredient ingredient) {
		ItemStack stack = CustomItems.resolve(ingredient.id(), Math.min(ingredient.count(), 99));
		CustomItem custom = CustomItems.find(ingredient.id());
		return Icon.of(stack).lore("&7Needs &f" + ingredient.count() + " &7in this slot", custom == null ? "&eClick to see what uses it" : "&eClick to see how it is made");
	}

	private void openIngredient(Recipe.Ingredient ingredient) {
		CustomItem custom = CustomItems.find(ingredient.id());
		if (custom != null) {
			new ItemPage(player, custom).open();
		} else {
			new UsedIn(player, ingredient.id(), CustomItems.resolve(ingredient.id(), 1).getHoverName().getString()).open();
		}
	}

	private void turn(int delta) {
		index = Math.floorMod(index + delta, recipes.size());
		refresh();
	}

	/** Recipes that take one item as an ingredient; clicking one opens the page of what it makes. */
	private static final class UsedIn extends PagedMenu<Recipe> {
		private final String id;

		UsedIn(ServerPlayer player, String id, String name) {
			super(player, "&8Used in: " + name);
			this.id = id;
		}

		@Override
		protected List<Recipe> entries() {
			return Recipes.usedIn(id);
		}

		@Override
		protected Icon icon(Recipe recipe) {
			return Icon.of(CustomItems.resolve(recipe.result(), recipe.resultCount())).lore("&7" + recipe.station().displayName(), "&eClick for the recipe");
		}

		@Override
		protected void clicked(Recipe recipe, ClickType click) {
			CustomItem result = CustomItems.find(recipe.result());
			if (result != null) {
				new ItemPage(player, result).open();
			}
		}
	}
}
