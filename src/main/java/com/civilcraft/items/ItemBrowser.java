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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * {@code /customitems} and {@code /recipe}: the catalogue. Opens on a front page of shelves,
 * with a dedicated Armour Specialties breakdown and a Craftable Now view for quick discovery.
 */
public final class ItemBrowser extends PagedMenu<CustomItem> {
	private static final int TIERS = 6;

	/** The shelves in the order the front page shows them. Every kind of item sits on exactly one. */
	enum Shelf {
		WEAPONS("Weapons", Items.IRON_SWORD, "Swords, daggers, spears, battle axes, maces, bows and staves",
			ItemKind.SWORD, ItemKind.DAGGER, ItemKind.SPEAR, ItemKind.AXE, ItemKind.MACE, ItemKind.BOW, ItemKind.STAFF),
		ARMOR("Armour", Items.IRON_CHESTPLATE, "Split by specialty: Brawling, Mage, Tank, Ranger and Gathering",
			ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS),
		TOOLS("Tools", Items.IRON_PICKAXE, "Pickaxes, axes, hoes, shovels and fishing rods",
			ItemKind.PICKAXE, ItemKind.TOOL_AXE, ItemKind.HOE, ItemKind.SHOVEL, ItemKind.FISHING_ROD),
		RELICS("Relics & Accessories", Items.TOTEM_OF_UNDYING, "Charms and talismans for your Accessory Bag (/bag)", ItemKind.RELIC),
		PETS("Pets", Items.BONE, "Companions that level with your skills", ItemKind.PET),
		MATERIALS("Materials", Items.IRON_INGOT, "Mob drops, enchanted resources and crafting parts", ItemKind.MATERIAL),
		SUPPLIES("Supplies & Stations", Items.BREWING_STAND, "Consumables, minions, spawners and stations", ItemKind.CONSUMABLE, ItemKind.STATION);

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
	private final boolean craftableNowOnly;
	private final @Nullable Shelf shelf;
	private final @Nullable String preset;
	private @Nullable ArmorSpecialty specialty;
	private @Nullable ItemKind kind;
	private @Nullable Rarity rarity;
	private int tier = -1;
	private @Nullable Source source;

	private ItemBrowser(ServerPlayer player, boolean recipesOnly, boolean craftableNowOnly, @Nullable Shelf shelf,
		@Nullable ArmorSpecialty specialty, @Nullable String preset) {
		super(player, titleOf(recipesOnly, craftableNowOnly, shelf, specialty, preset));
		this.recipesOnly = recipesOnly;
		this.craftableNowOnly = craftableNowOnly;
		this.shelf = shelf;
		this.specialty = specialty;
		this.preset = preset;
	}

	private static String titleOf(boolean recipesOnly, boolean craftableNowOnly, @Nullable Shelf shelf,
		@Nullable ArmorSpecialty specialty, @Nullable String preset) {
		if (craftableNowOnly) {
			return "&8Recipes: Craftable Now";
		}
		String prefix = recipesOnly ? "&8Recipes: " : "&8Items: ";
		if (specialty != null) {
			return prefix + "Armour - " + specialty.label;
		}
		return prefix + (shelf != null ? shelf.label : preset != null ? preset : "everything");
	}

	/** Shows one item's recipe page (other menus link here); an unknown id does nothing. */
	public static void openItem(ServerPlayer player, String id) {
		CustomItem item = CustomItems.find(id);
		if (item != null) {
			new ItemPage(player, item).open();
		}
	}

	/** Opens the Craftable Now list directly (recipes the player currently has ingredients for). */
	static void openCraftable(ServerPlayer player) {
		new ItemBrowser(player, true, true, null, null, null).open();
	}

	/** The front page, or with a search text the matching items. A search that matches exactly one item goes straight to its page. */
	public static void open(ServerPlayer player, boolean recipesOnly, @Nullable String search) {
		if (search == null || search.isBlank()) {
			new Shelves(player, recipesOnly).open();
			return;
		}
		ItemBrowser browser = new ItemBrowser(player, recipesOnly, false, null, null, search.trim());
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

	/** Counts every item id in the player's inventory for quick craftability checks. */
	private static Map<String, Integer> inventoryCounts(ServerPlayer player) {
		Map<String, Integer> have = new LinkedHashMap<>();
		for (int i = 0; i < 36; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			String id = CustomItems.recipeId(stack);
			if (id != null) {
				have.merge(id, stack.getCount(), Integer::sum);
			}
		}
		return have;
	}

	/** Whether the player currently holds all ingredients (and meets gates) for at least one recipe making this item. */
	private static boolean canCraftNow(ServerPlayer player, CustomItem item, Map<String, Integer> have) {
		for (Recipe recipe : Recipes.byResult(item.id())) {
			if (!Gates.open(player, recipe)) {
				continue;
			}
			if (hasAllIngredients(recipe, have)) {
				return true;
			}
		}
		for (Recipe recipe : Recipes.byBase(item.id())) {
			if (!Gates.open(player, recipe)) {
				continue;
			}
			if (have.getOrDefault(item.id(), 0) >= 1 && hasAllIngredients(recipe, have)) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasAllIngredients(Recipe recipe, Map<String, Integer> have) {
		Map<String, Integer> need = new LinkedHashMap<>();
		for (Recipe.Ingredient ing : recipe.ingredients()) {
			need.merge(ing.id(), ing.count(), Integer::sum);
		}
		for (Map.Entry<String, Integer> entry : need.entrySet()) {
			if (have.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
				return false;
			}
		}
		return !need.isEmpty();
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
		Map<String, Integer> have = craftableNowOnly ? inventoryCounts(player) : Map.of();
		List<CustomItem> items = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			if (recipesOnly && !craftable(item)) {
				continue;
			}
			if (craftableNowOnly && !canCraftNow(player, item, have)) {
				continue;
			}
			if (shelf != null && !shelf.kinds.contains(item.kind())) {
				continue;
			}
			if (specialty != null && (!item.kind().isArmor() || ArmorSpecialty.of(item) != specialty)) {
				continue;
			}
			if (preset != null && !plain(item).contains(preset.toLowerCase(Locale.ROOT))) {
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
		String meta = "&8Tier " + item.tier() + " | " + item.source().displayName();
		if (item.kind().isArmor()) {
			meta += " | &b" + ArmorSpecialty.of(item).label;
		}
		lore.add(meta);
		if (craftableNowOnly) {
			lore.add("&aYou have the ingredients ready!");
		}
		if (isAdminList()) {
			lore.add("&eClick: get a copy &7(shift: a full stack)");
			lore.add("&eRight click: recipe and details");
		} else if (item.kind() == ItemKind.MATERIAL) {
			lore.add("&eClick to see everything made with it");
			lore.add("&eRight click for where it comes from");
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
		if (item.kind() == ItemKind.MATERIAL && !click.isRight && !FamilyMenu.madeWith(item.id()).isEmpty()) {
			// A material has a page of its own: what it is and everything made with it.
			FamilyMenu.openMaterial(player, item);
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
		return craftableNowOnly ? "&7No recipes craftable from your current inventory" : "&7Nothing matches these filters";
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
		if (shelf == Shelf.ARMOR) {
			List<String> specs = new ArrayList<>(List.of("All"));
			for (ArmorSpecialty each : ArmorSpecialty.values()) {
				specs.add(each.label);
			}
			cycle(2, Icon.of(specialty == null ? Items.ARMOR_STAND : specialty.icon), "Specialty", specs,
				specialty == null ? 0 : specialty.ordinal() + 1, index -> {
					specialty = index == 0 ? null : ArmorSpecialty.values()[index - 1];
					retitle(titleOf(recipesOnly, craftableNowOnly, shelf, specialty, preset));
					filtered();
				});
		} else {
			List<String> rarities = new ArrayList<>(List.of("All"));
			for (Rarity each : Rarity.values()) {
				rarities.add(each.displayName());
			}
			cycle(2, Icon.of(Items.NETHER_STAR), "Rarity", rarities, rarity == null ? 0 : rarity.ordinal() + 1, index -> {
				rarity = index == 0 ? null : Rarity.values()[index - 1];
				filtered();
			});
		}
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

	/** Sub-menu splitting all custom armour into dedicated specialty sections (Brawling, Mage, Tank, Mining, etc.). */
	private static final class ArmorShelves extends Menu {
		private final boolean recipesOnly;

		ArmorShelves(ServerPlayer player, boolean recipesOnly) {
			super(player, recipesOnly ? "&8Recipes: Armour by Specialty" : "&8Items: Armour by Specialty",
				Layout.height(ArmorSpecialty.values().length + 1));
			this.recipesOnly = recipesOnly;
		}

		@Override
		protected void draw() {
			ArmorSpecialty[] specs = ArmorSpecialty.values();
			int[] counts = new int[specs.length];
			int total = 0;
			for (CustomItem item : CustomItems.all()) {
				if (!item.kind().isArmor() || (recipesOnly && !craftable(item))) {
					continue;
				}
				counts[ArmorSpecialty.of(item).ordinal()]++;
				total++;
			}
			String unit = recipesOnly ? " craftable pieces" : " pieces";
			int[] slots = Layout.grid(1, specs.length + 1);
			for (int i = 0; i < specs.length; i++) {
				ArmorSpecialty spec = specs[i];
				set(slots[i], Icon.of(spec.icon).name("&6" + spec.label)
					.lore("&7" + spec.about, "&f" + counts[i] + "&7" + unit, "", "&eClick to browse"),
					() -> new ItemBrowser(player, recipesOnly, false, Shelf.ARMOR, spec, null).open());
			}
			set(slots[specs.length], Icon.of(Items.IRON_CHESTPLATE).name("&6All Armour")
				.lore("&7Every armour piece across all specialties", "&f" + total + "&7" + unit, "", "&eClick to browse"),
				() -> new ItemBrowser(player, recipesOnly, false, Shelf.ARMOR, null, null).open());
			set(4, Icon.of(Items.ARMOR_STAND).name("&6Armour Specialties")
				.lore("&7Choose a build specialty to browse", "&7matching armour sets and pieces."));
		}
	}

	/** The front page: shelves with counts, Craftable Now (for /recipe), and full catalogue search. */
	private static final class Shelves extends Menu {
		private final boolean recipesOnly;

		Shelves(ServerPlayer player, boolean recipesOnly) {
			super(player, recipesOnly ? "&8Recipes" : "&8Item Catalog", Layout.height(Shelf.values().length + (recipesOnly ? 4 : 2)));
			this.recipesOnly = recipesOnly;
		}

		@Override
		protected void draw() {
			Shelf[] shelves = Shelf.values();
			int[] counts = new int[shelves.length];
			int total = 0;
			int readyNow = 0;
			Map<String, Integer> have = recipesOnly ? inventoryCounts(player) : Map.of();
			for (CustomItem item : CustomItems.all()) {
				Shelf shelf = Shelf.of(item.kind());
				if (shelf != null && (!recipesOnly || craftable(item))) {
					counts[shelf.ordinal()]++;
					total++;
					if (recipesOnly && canCraftNow(player, item, have)) {
						readyNow++;
					}
				}
			}
			String unit = recipesOnly ? " you can craft" : " items";
			int extra = recipesOnly ? 4 : 2;
			int[] slots = Layout.grid(1, shelves.length + extra);
			int cursor = 0;
			if (recipesOnly) {
				Icon readyIcon = Icon.of(Items.EMERALD).name("&aCraftable Now")
					.lore("&7Recipes you have all materials for right now", "&f" + readyNow + "&7 ready in your bag", "", "&eClick to view");
				if (readyNow > 0) {
					readyIcon.glint();
				}
				set(slots[cursor++], readyIcon, () -> openCraftable(player));
			}
			if (recipesOnly) {
				set(slots[cursor++], Icon.of(Items.ENCHANTED_BOOK).name("&6Enchanted Books").lore("&7One recipe for every enchant and level,", "&7each level built on the book before it",
					"&f" + BookShelf.count() + "&7 books", "", "&eClick to browse"), () -> new BookShelf(player).open());
			}
			set(slots[cursor++], Icon.of(Items.ARMOR_STAND).name("&6Sets").lore("&7Armour laid out set by set, each with", "&7the weapon and tools that go with it",
				"", "&eClick to browse"), () -> SetIndex.open(player, recipesOnly));
			for (int i = 0; i < shelves.length; i++) {
				Shelf shelf = shelves[i];
				set(slots[cursor++], Icon.of(shelf.icon).name("&6" + shelf.label).lore("&7" + shelf.about, "&f" + counts[i] + "&7" + unit, "", "&eClick to browse"),
					() -> {
						if (shelf == Shelf.ARMOR) {
							new ArmorShelves(player, recipesOnly).open();
						} else {
							new ItemBrowser(player, recipesOnly, false, shelf, null, null).open();
						}
					});
			}
			set(slots[cursor], Icon.of(Items.COMPASS).name("&6Everything").lore("&7The whole catalogue in one list", "&f" + total + "&7" + unit, "",
				"&eClick to browse", "&eRight click to search by name"), click -> {
				if (click.isRight) {
					TextInput.ask(player, "&8Search", "", text -> ItemBrowser.open(player, recipesOnly, text));
				} else {
					new ItemBrowser(player, recipesOnly, false, null, null, null).open();
				}
			});
			List<String> help = new ArrayList<>(List.of("&7Click an item for its recipe, where", "&7it comes from and what it is used in.", "&8Tip: /cr checks any item in your bag!"));
			if (!recipesOnly && Perms.isAdmin(player)) {
				help.add("&eAdmins: click an item in a list for a copy");
			}
			set(4, Icon.of(recipesOnly ? Items.KNOWLEDGE_BOOK : Items.ENDER_CHEST).name(recipesOnly ? "&6Recipes" : "&6Item Catalog").lore(help));
			if (recipesOnly) {
				set(bottom(4), Icon.of(Items.CRAFTING_TABLE).name("&aOpen Crafting Grid (/craft)").lore("&7Craft custom and vanilla items anywhere"), () -> CraftMenu.open(player));
			}
		}
	}
}
