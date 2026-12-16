package com.civilcraft.items;

import com.civilcraft.core.Perms;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.Panel;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.shop.Shop;
import com.civilcraft.items.enchant.Enchant;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.enchant.Enchants;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One item: its tooltip, how it is made on a 3x3 grid with the station and requirements, and where it is used. */
final class ItemPage extends Menu {
	/** The same frame as {@link CraftMenu}: buttons along the top bar, the grid, the arrow and the result in the middle rows. */
	private static final int INFO = 1;
	private static final int ITEM = 3;
	private static final int STATION = 5;
	private static final int UPGRADE_TOGGLE = 7;
	/** The recipe's 3x3 grid starts here: columns 1 to 3 of the three middle rows. */
	private static final int GRID = 10;
	private static final int ARROW = 23;
	private static final int RESULT = 25;
	/** The button well under the result, where /craft keeps its way to the game's own screen. */
	private static final int SEND = 34;

	private final CustomItem item;
	/** What the recipes make: the item's id, or {@code enchant_book:id:level} for a page of one book. */
	private final String key;
	private final List<Recipe> recipes = new ArrayList<>();
	private int index;
	private boolean showUpgraded;

	ItemPage(ServerPlayer player, CustomItem item) {
		this(player, item, item.id(), item.name());
	}

	/** The page of one enchant book, by its id such as {@code enchant_book:ember_edge:3}. */
	ItemPage(ServerPlayer player, String bookKey) {
		this(player, CustomItems.get(EnchantBooks.ID), bookKey, EnchantBooks.title(bookKey));
	}

	private ItemPage(ServerPlayer player, CustomItem item, String key, String title) {
		super(player, "&8" + title, 5);
		this.item = item;
		this.key = key;
		recipes.addAll(Recipes.byResult(key));
		recipes.addAll(Recipes.byBase(key));
	}

	@Override
	protected char panel() {
		return Panel.CRAFT;
	}

	@Override
	protected void draw() {
		ItemStack shown = CustomItems.resolve(key, 1);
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
		fill(9, 35, Icon.blank());
		set(INFO, Icon.gui("info").name("&eAbout this item").lore(aboutLines()));
		set(bottom(4), Icon.of(Items.BOOKSHELF).name("&eUsed in").lore("&7Recipes that need this item"), () -> new UsedIn(player, key, item.name()).open());
	}

	private List<String> aboutLines() {
		EnchantBooks.Contents book = EnchantBooks.parse(key);
		if (book != null) {
			Enchant enchant = Enchants.get(book.id());
			List<String> lines = new ArrayList<>();
			lines.add("&7Enchant: &f" + Enchants.label(book.id(), book.level()));
			lines.add("&7Rarity: " + String.format("&#%06x", EnchantBooks.rarity(book.level()).color()) + EnchantBooks.rarity(book.level()).displayName());
			if (enchant != null && !enchant.text().isEmpty()) {
				lines.add("&7" + enchant.describe(book.level()));
			}
			lines.add("&7Bind it to gear at an Enchanting Lectern");
			return lines;
		}
		return List.of(
			"&7Kind: &f" + ItemBrowser.kindName(item.kind()),
			"&7Rarity: " + String.format("&#%06x", item.rarity().color()) + item.rarity().displayName(),
			"&7Tier: &f" + item.tier(),
			"&7Source: &f" + item.source().displayName(),
			Shop.sellPrice(item.id()) > 0 ? "&7Sells to the stores for &6" + Txt.num(Shop.sellPrice(item.id())) + " coins" : "&7Cannot be sold to the stores");
	}

	private void drawRecipe() {
		if (recipes.isEmpty()) {
			set(22, Icon.of(Items.PAPER).name("&7No crafting recipe").lore("&8Source: " + item.source().displayName()));
			return;
		}
		Recipe recipe = recipes.get(index);
		if (recipe.isUpgrade() && recipe.base() != null) {
			int[] ring = {0, 1, 2, 3, 5, 6, 7, 8};
			ItemStack baseStack = CustomItems.resolve(recipe.base(), 1);
			set(GRID + 9 + 1, Icon.of(baseStack).lore("&7Center Upgrade Slot", "&7Not consumed (keeps reforges & enchants)"));
			List<Recipe.Ingredient> ings = recipe.ingredients();
			for (int i = 0; i < ring.length; i++) {
				int cell = ring[i];
				int slot = GRID + (cell / 3) * 9 + (cell % 3);
				if (i < ings.size()) {
					Recipe.Ingredient ing = ings.get(i);
					set(slot, ingredientIcon(ing), () -> openIngredient(ing));
				} else {
					leaveEmpty(slot);
				}
			}
		} else {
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
		}
		set(ARROW, Icon.of(Items.ARROW).name("&7Makes"));
		ItemStack resultStack = CustomItems.resolve(recipe.result(), recipe.resultCount());
		if (recipe.isUpgrade()) {
			ItemData.setUpgraded(resultStack, true);
		}
		set(RESULT, Icon.of(resultStack));
		Icon station = Icon.of(recipe.station() == Station.GRID ? Items.CRAFTING_TABLE : Items.ENCHANTING_TABLE).name("&6" + recipe.station().displayName());
		if (recipe.isUpgrade()) {
			station.lore("&7Upgrades your " + item.name() + " in place", "&7Reforge, enchants and counters are kept", "&7The centre item is not consumed");
			set(STATION, station);
		} else if (recipe.station() == Station.GRID) {
			station.lore("&7Craft in a Crafting Table or &e/craft", "", "&eClick to open /craft now");
			set(STATION, station, () -> CraftMenu.open(player));
			set(SEND, Icon.of(Items.HOPPER).name("&aMove to /craft").lore("&7Takes the ingredients from your bag and lays",
				"&7them in the crafting grid in this shape.", "&7Nothing moves if anything is missing.", "", "&eClick to move"), () -> RecipeMover.send(player, recipe));
		} else {
			set(STATION, station);
		}
		if (Gates.hasRequirements(recipe)) {
			List<String> lines = new ArrayList<>(Gates.requirementLines(player, recipe));
			boolean open = Gates.open(player, recipe);
			if (!open) {
				lines.add("");
				lines.add("&eClick to open the Research Tree node!");
			}
			set(bottom(5), (open ? Icon.gui("ready") : Icon.of(Items.TRIPWIRE_HOOK)).name(open ? "&aRequirements Met" : "&eRequirements").lore(lines),
				() -> Gates.openResearchFor(player, recipe));
		}
		if (recipes.size() > 1) {
			String position = " &7(" + (index + 1) + "/" + recipes.size() + ")";
			set(bottom(2), Icon.gui("prev").name("&ePrevious recipe" + position), () -> turn(-1));
			set(bottom(6), Icon.gui("next").name("&eNext recipe" + position), () -> turn(1));
		}
	}

	private Icon ingredientIcon(Recipe.Ingredient ingredient) {
		ItemStack stack = CustomItems.resolve(ingredient.id(), Math.min(ingredient.count(), 99));
		boolean madeHere = CustomItems.find(ingredient.id()) != null || EnchantBooks.isKey(ingredient.id());
		return Icon.of(stack).lore("&7Needs &f" + ingredient.count() + " &7in this slot", madeHere ? "&eClick to see how it is made" : "&eClick to see what uses it");
	}

	private void openIngredient(Recipe.Ingredient ingredient) {
		CustomItem custom = CustomItems.find(ingredient.id());
		if (EnchantBooks.isKey(ingredient.id())) {
			new ItemPage(player, ingredient.id()).open();
		} else if (custom != null) {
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
			List<Recipe> out = new ArrayList<>(Recipes.usedIn(id));
			for (Recipe upgrade : Recipes.byBase(id)) {
				if (!out.contains(upgrade)) {
					out.add(upgrade);
				}
			}
			return out;
		}

		@Override
		protected Icon icon(Recipe recipe) {
			return Icon.of(CustomItems.resolve(recipe.result(), recipe.resultCount())).lore("&7" + recipe.station().displayName(), "&eClick for the recipe");
		}

		@Override
		protected void clicked(Recipe recipe, ClickType click) {
			CustomItem result = CustomItems.find(recipe.result());
			if (EnchantBooks.isKey(recipe.result())) {
				new ItemPage(player, recipe.result()).open();
			} else if (result != null) {
				new ItemPage(player, result).open();
			}
		}
	}
}
