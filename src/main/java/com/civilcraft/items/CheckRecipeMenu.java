package com.civilcraft.items;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.shop.Shop;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Interactive recipe &amp; uses inspector ({@code /checkrecipe}, {@code /checkrecipes}, {@code /cr}):
 * locks the player inventory so clicking ANY vanilla or CivilCraft item you hold immediately shows:
 * <ul>
 *   <li>How to craft that item (if it has one or more recipes).</li>
 *   <li>Every recipe it can be used in, with the exact grid / station slots highlighted where your item goes.</li>
 * </ul>
 */
final class CheckRecipeMenu extends Menu {
	private static final int SIZE = 54;
	private static final int INSPECTED = 0;
	private static final int TAB_CRAFT = 2;
	private static final int SUMMARY = 4;
	private static final int TAB_USED = 6;
	private static final int INFO = 8;

	/** 3x3 recipe display starts at row 1, column 1 (slots 10..12, 19..21, 28..30). */
	private static final int GRID = 10;
	private static final int STATION = 14;
	private static final int ARROW = 23;
	private static final int RESULT = 25;
	private static final int DETAILS = 32;

	/** Quick-jump thumbnail strip on row 4 (slots 36..44). */
	private static final int STRIP_LEFT = 36;
	private static final int STRIP_START = 37;
	private static final int STRIP_COUNT = 7;
	private static final int STRIP_RIGHT = 44;

	private RecipeLookup.@Nullable Result inspected;
	/** false = How to Craft, true = Used In. */
	private boolean usedTab;
	private int index;
	private int stripOffset;

	private CheckRecipeMenu(ServerPlayer player, RecipeLookup.@Nullable Result initial, boolean startUsedTab, int startIndex) {
		super(player, titleFor(initial), 6);
		this.inspected = initial;
		this.usedTab = startUsedTab;
		this.index = startIndex;
		setLockPlayerInventory(true);
	}

	/** Opens the checker on the held item (if any), or on the inventory picker prompt when empty-handed. */
	static void open(ServerPlayer player) {
		ItemStack held = player.getMainHandItem();
		RecipeLookup.Result found = held.isEmpty() ? null : RecipeLookup.inspect(player.level(), held);
		openResult(player, found);
	}

	/** Opens the checker directly on a searched item id or name. */
	static boolean openQuery(ServerPlayer player, String query) {
		RecipeLookup.Result found = RecipeLookup.inspectById(player.level(), query);
		if (found == null) {
			Txt.send(player, "&cNo vanilla or CivilCraft item matched &f" + query + "&c.");
			return false;
		}
		openResult(player, found);
		return true;
	}

	static void openResult(ServerPlayer player, RecipeLookup.@Nullable Result result) {
		boolean preferUsed = result != null && result.craft().isEmpty() && !result.usedIn().isEmpty();
		new CheckRecipeMenu(player, result, preferUsed, 0).open();
	}

	private static String titleFor(RecipeLookup.@Nullable Result result) {
		return result == null ? "&8Check Recipe - Click an Item" : "&8Recipe: " + result.displayName();
	}

	@Override
	protected void draw() {
		if (inspected == null) {
			drawPickerPrompt();
			return;
		}
		List<RecipeLookup.Entry> list = activeList();
		if (!list.isEmpty()) {
			index = Math.clamp(index, 0, list.size() - 1);
		} else {
			index = 0;
		}

		// Top bar
		set(INSPECTED, Icon.of(inspected.icon()).lore(
			inspected.custom() ? "&dCivilCraft Custom Item" : "&7Vanilla Base-Game Item",
			"&7Craft recipes: &f" + inspected.craft().size(),
			"&7Used in: &f" + inspected.usedIn().size(),
			"",
			"&eClick ANY item in your inventory below",
			"&eto inspect it right away!"));

		Icon craftTab = Icon.of(Items.CRAFTING_TABLE)
			.name((!usedTab ? "&a&l" : "&e") + "How to Craft (" + inspected.craft().size() + ")")
			.lore(inspected.craft().isEmpty() ? "&7This item has no crafting recipe." : "&7Shows how to make this item.",
				!usedTab ? "&aViewing now" : "&eClick to switch");
		set(TAB_CRAFT, !usedTab ? craftTab.glint() : craftTab, () -> {
			usedTab = false;
			index = 0;
			stripOffset = 0;
			refresh();
		});

		set(SUMMARY, Icon.of(Items.KNOWLEDGE_BOOK).name("&bClick Any Inventory Item").lore(
			"&7Click any item in your hotbar or bag",
			"&7to check its recipe & where it goes!",
			"&7Click items in the grid to drill down."));

		Icon usedIcon = Icon.of(Items.BOOKSHELF)
			.name((usedTab ? "&a&l" : "&e") + "Used In (" + inspected.usedIn().size() + ")")
			.lore(inspected.usedIn().isEmpty() ? "&7Not used as an ingredient in any recipe."
				: "&7Shows all recipes using this item",
				"&7and highlights &a★ where it goes&7!",
				usedTab ? "&aViewing now" : "&eClick to switch");
		set(TAB_USED, usedTab ? usedIcon.glint() : usedIcon, () -> {
			usedTab = true;
			index = 0;
			stripOffset = 0;
			refresh();
		});

		drawInfoButton();

		// Middle 3 rows: recipe stage
		if (list.isEmpty()) {
			List<String> emptyLore = new ArrayList<>();
			emptyLore.add(usedTab ? "&8Nothing crafts with " + inspected.displayName() + "."
				: "&8Obtained from drops, gathering, mining or shops.");
			if (!usedTab && !inspected.usedIn().isEmpty()) {
				emptyLore.add("&eClick 'Used In' above to see what it crafts!");
			} else if (usedTab && !inspected.craft().isEmpty()) {
				emptyLore.add("&eClick 'How to Craft' above to see its own recipe!");
			}
			set(22, Icon.of(Items.PAPER).name(usedTab ? "&7Not used in any recipes" : "&7No crafting recipe").lore(emptyLore));
		} else {
			drawEntry(list.get(index));
		}
		fill(9, 35, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));

		// Row 4: quick-jump recipe thumbnail carousel
		drawCarousel(list);

		// Bottom row controls
		if (list.size() > 1) {
			set(bottom(2), Icon.of(Items.ARROW).name("&e◀ Previous Recipe &7(" + (index + 1) + "/" + list.size() + ")"), () -> step(-1));
			set(bottom(6), Icon.of(Items.ARROW).name("&eNext Recipe ▶ &7(" + (index + 1) + "/" + list.size() + ")"), () -> step(1));
		}
		if (!list.isEmpty()) {
			String label = usedTab ? "Browse All Uses (" + list.size() + ")" : "Browse All Recipes (" + list.size() + ")";
			set(bottom(4), Icon.of(Items.SPYGLASS).name("&b" + label)
				.lore("&7Open searchable list with category tabs", "&7(Modded, Crafting, Cooking, Smithing, Stonecutter)"), () ->
				new AllRecipesList(player, inspected, usedTab, chosen -> {
					this.index = chosen;
					syncStrip();
				}).open());
		}
	}

	private void drawPickerPrompt() {
		set(4, Icon.of(Items.KNOWLEDGE_BOOK).name("&b&lRecipe & Uses Checker").lore(
			"&7Works for ALL vanilla & CivilCraft items!"));
		set(22, Icon.of(Items.CRAFTING_TABLE).glint().name("&e&lClick Any Item in Your Inventory!").lore(
			"&7Click any item in your bag or hotbar below.",
			"",
			"&a• &fHow to Craft: &7shows its own recipe if it has one",
			"&a• &fUsed In: &7shows every recipe using it",
			"&a• &fPlacement: &7highlights &a★ exact slots &7where it goes",
			"",
			"&8Your inventory is safely locked while browsing."));
		fill(9, 35, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));
		set(bottom(4), Icon.of(Items.COMPASS).name("&7Tip: Quick Command").lore(
			"&7Hold an item & run &f/cr &7to check it instantly,",
			"&7or run &f/cr <item name> &7to look up anything!"));
	}

	private void drawInfoButton() {
		CustomItem custom = CustomItems.find(inspected.id());
		List<String> lines = new ArrayList<>();
		lines.add("&7ID: &f" + inspected.id());
		if (custom != null) {
			lines.add("&7Kind: &f" + ItemBrowser.kindName(custom.kind()));
			lines.add("&7Rarity: " + String.format("&#%06x", custom.rarity().color()) + custom.rarity().displayName());
			lines.add("&7Tier: &f" + custom.tier());
			lines.add("&7Source: &f" + custom.source().displayName());
		} else {
			lines.add("&7Type: &fVanilla Base-Game Item");
		}
		long sell = Shop.sellPrice(inspected.id());
		if (sell > 0) {
			lines.add("&7Shop sell value: &6" + Txt.num(sell) + " coins");
		}
		set(INFO, Icon.of(Items.NAME_TAG).name("&eAbout " + inspected.displayName()).lore(lines));
	}

	private void drawEntry(RecipeLookup.Entry entry) {
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				int cell = y * 3 + x;
				int slot = GRID + y * 9 + x;
				RecipeLookup.Slot item = entry.grid().get(cell);
				if (item == null) {
					leaveEmpty(slot);
					continue;
				}
				List<String> lore = new ArrayList<>();
				if (item.matchesTarget()) {
					lore.add("&a&l★ YOUR ITEM GOES HERE!");
				}
				lore.add("&7Where: &f" + item.role());
				lore.add("&7Needs: &f" + item.count() + "x &7in this slot");
				if (item.alternatives() > 1) {
					lore.add("&7Accepts &b" + item.alternatives() + " &7similar items (tag)");
				}
				lore.add("&eClick to inspect this item");
				Icon icon = Icon.of(item.shown()).count(Math.clamp(item.count(), 1, 99)).lore(lore);
				if (item.matchesTarget()) {
					icon.glint();
				}
				set(slot, icon, () -> inspectId(item.id()));
			}
		}

		// Station details
		List<String> stationLore = new ArrayList<>();
		stationLore.add("&7Type: &f" + entry.layoutLabel());
		stationLore.add("&7" + entry.hint());
		stationLore.add(entry.custom() ? "&dCivilCraft Custom Recipe" : "&7Base-Game Vanilla Recipe");
		set(STATION, Icon.of(entry.stationIcon()).name("&6" + entry.stationName()).lore(stationLore));

		// Arrow
		set(ARROW, Icon.of(Items.ARROW).name("&7Makes &f" + entry.result().getCount() + "x " + entry.result().getHoverName().getString()));

		// Result
		Icon resultIcon = Icon.of(entry.result()).lore(
			"&7Output: &f" + entry.result().getCount() + "x",
			"&7Station: &f" + entry.stationName(),
			entry.resultId().equals(inspected.id()) ? "&aCurrently inspected" : "&eClick to inspect this item");
		set(RESULT, resultIcon, () -> {
			if (!entry.resultId().equals(inspected.id())) {
				inspectId(entry.resultId());
			}
		});

		// Bottom-right detail slot: placement summary + gates
		List<String> detailLines = new ArrayList<>();
		if (usedTab) {
			int total = entry.targetTotalCount();
			int slots = entry.targetSlotCount();
			detailLines.add("&a★ Uses &f" + total + "x " + inspected.displayName());
			detailLines.add("&7Placed in &f" + slots + (slots == 1 ? " highlighted slot" : " highlighted slots"));
			detailLines.add("&7Hover the glowing items in the grid");
			detailLines.add("&7for exact row/column placement!");
		} else {
			detailLines.add("&7Layout: &f" + entry.layoutLabel());
			detailLines.add("&7" + entry.hint());
		}
		List<String> reqs = new ArrayList<>();
		List<Recipe> matchingRecipes = Recipes.byResult(entry.resultId());
		if (!matchingRecipes.isEmpty()) {
			reqs.addAll(Gates.requirementLines(player, matchingRecipes.getFirst()));
		} else {
			for (Recipe.Gate gate : entry.gates()) {
				reqs.add((Gates.open(player, gate) ? "&a✔ " : "&c✘ ") + Gates.describe(gate));
			}
		}
		if (!reqs.isEmpty()) {
			detailLines.add("");
			detailLines.add("&eRequirements:");
			detailLines.addAll(reqs);
		}
		set(DETAILS, Icon.of(reqs.isEmpty() ? Items.COMPASS : Items.TRIPWIRE_HOOK)
			.name(reqs.isEmpty() ? "&ePlacement Guide" : "&ePlacement & Requirements")
			.lore(detailLines));
	}

	private void drawCarousel(List<RecipeLookup.Entry> list) {
		if (list.isEmpty()) {
			return;
		}
		syncStrip();
		if (stripOffset > 0) {
			set(STRIP_LEFT, Icon.of(Items.ARROW).name("&e◀ Earlier Recipes"), () -> {
				stripOffset = Math.max(0, stripOffset - STRIP_COUNT);
				refresh();
			});
		}
		for (int i = 0; i < STRIP_COUNT; i++) {
			int idx = stripOffset + i;
			if (idx >= list.size()) {
				break;
			}
			RecipeLookup.Entry entry = list.get(idx);
			boolean selected = idx == index;
			List<String> lore = new ArrayList<>();
			lore.add("&7Station: &f" + entry.stationName());
			lore.add("&7" + entry.layoutLabel());
			if (usedTab) {
				lore.add("&aUses " + entry.targetTotalCount() + "x " + inspected.displayName());
			}
			lore.add(selected ? "&a▶ Viewing this recipe" : "&eClick to show placement above");
			Icon thumb = Icon.of(entry.result()).lore(lore);
			if (selected) {
				thumb.glint();
			}
			int chosen = idx;
			set(STRIP_START + i, thumb, () -> {
				index = chosen;
				refresh();
			});
		}
		if (stripOffset + STRIP_COUNT < list.size()) {
			set(STRIP_RIGHT, Icon.of(Items.ARROW).name("&eMore Recipes ▶"), () -> {
				stripOffset = Math.min(list.size() - 1, stripOffset + STRIP_COUNT);
				refresh();
			});
		}
	}

	private List<RecipeLookup.Entry> activeList() {
		if (inspected == null) {
			return List.of();
		}
		return usedTab ? inspected.usedIn() : inspected.craft();
	}

	private void step(int delta) {
		List<RecipeLookup.Entry> list = activeList();
		if (list.isEmpty()) {
			return;
		}
		index = Math.floorMod(index + delta, list.size());
		syncStrip();
		refresh();
	}

	private void syncStrip() {
		if (index < stripOffset) {
			stripOffset = index;
		} else if (index >= stripOffset + STRIP_COUNT) {
			stripOffset = index - STRIP_COUNT + 1;
		}
	}

	private void inspectId(String id) {
		RecipeLookup.Result next = RecipeLookup.inspectById(player.level(), id);
		if (next != null) {
			openResult(player, next);
		}
	}

	private void switchToStack(ItemStack stack) {
		RecipeLookup.Result next = RecipeLookup.inspect(player.level(), stack);
		if (next == null) {
			return;
		}
		this.inspected = next;
		this.usedTab = next.craft().isEmpty() && !next.usedIn().isEmpty();
		this.index = 0;
		this.stripOffset = 0;
		setTitle(Txt.of(titleFor(next)));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, 1.2f);
		refresh();
	}

	@Override
	public boolean onClick(int slotIndex, ClickType type, ContainerInput action, @Nullable GuiElement element) {
		int invSlot = inventorySlot(slotIndex, SIZE);
		if (invSlot >= 0) {
			ItemStack clicked = player.getInventory().getItem(invSlot);
			if (!clicked.isEmpty()) {
				switchToStack(clicked);
			}
			return true;
		}
		return super.onClick(slotIndex, type, action, element);
	}

	/** Inventory slot of a menu index past the chest: main 27 slots first, then hotbar 0..8. -1 if inside the GUI. */
	static int inventorySlot(int slotIndex, int menuSize) {
		int relative = slotIndex - menuSize;
		if (relative < 0 || relative >= 36) {
			return -1;
		}
		return relative < 27 ? relative + 9 : relative - 27;
	}

	/** Searchable, category-tabbed list of all recipes in the current tab for quick jumping. */
	private static final class AllRecipesList extends PagedMenu<Integer> {
		private final RecipeLookup.Result result;
		private final boolean usedTab;
		private final List<RecipeLookup.Entry> entries;
		private final java.util.function.IntConsumer onPick;

		AllRecipesList(ServerPlayer player, RecipeLookup.Result result, boolean usedTab, java.util.function.IntConsumer onPick) {
			super(player, usedTab ? "&8Used in: " + result.displayName() : "&8Craft: " + result.displayName());
			this.result = result;
			this.usedTab = usedTab;
			this.entries = usedTab ? result.usedIn() : result.craft();
			this.onPick = onPick;
		}

		@Override
		protected boolean searchable() {
			return true;
		}

		@Override
		protected List<Tab<Integer>> tabs() {
			return List.of(
				new Tab<>(Icon.of(Items.BOOK).name("&fAll (" + entries.size() + ")"), i -> true),
				new Tab<>(Icon.of(Items.ENCHANTING_TABLE).name("&dModded"), i -> entries.get(i).category() == RecipeLookup.Category.MODDED),
				new Tab<>(Icon.of(Items.CRAFTING_TABLE).name("&eCrafting"), i -> entries.get(i).category() == RecipeLookup.Category.CRAFTING),
				new Tab<>(Icon.of(Items.FURNACE).name("&6Cooking & Other"), i -> {
					RecipeLookup.Category c = entries.get(i).category();
					return c == RecipeLookup.Category.SMELTING || c == RecipeLookup.Category.SMITHING || c == RecipeLookup.Category.STONECUTTER;
				}));
		}

		@Override
		protected List<Integer> entries() {
			List<Integer> indices = new ArrayList<>(entries.size());
			for (int i = 0; i < entries.size(); i++) {
				indices.add(i);
			}
			return indices;
		}

		@Override
		protected Icon icon(Integer idx) {
			RecipeLookup.Entry entry = entries.get(idx);
			List<String> lore = new ArrayList<>();
			lore.add("&7Station: &f" + entry.stationName());
			lore.add("&7" + entry.layoutLabel());
			if (usedTab) {
				lore.add("&aUses " + entry.targetTotalCount() + "x " + result.displayName()
					+ " (" + entry.targetSlotCount() + (entry.targetSlotCount() == 1 ? " slot)" : " slots)"));
			}
			lore.add("&eClick to view exact placement");
			return Icon.of(entry.result()).lore(lore);
		}

		@Override
		protected String searchText(Integer idx) {
			RecipeLookup.Entry e = entries.get(idx);
			return e.result().getHoverName().getString() + " " + e.resultId() + " " + e.stationName();
		}

		@Override
		protected void clicked(Integer idx, ClickType click) {
			onPick.accept(idx);
			back();
		}
	}
}
