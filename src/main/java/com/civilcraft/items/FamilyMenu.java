package com.civilcraft.items;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Items laid out by the line they belong to ({@link Families}). Each line is a block of columns with its name above it and
 * an empty column before the next: the armour of a set down one column, helmet to boots, and its weapon and tools down the
 * columns beside it. Items that belong to no line fill the last pages edge to edge.
 *
 * <p>It shows what a research node opens, everything made with one material and the whole of one set.
 */
public final class FamilyMenu extends Menu {
	static final int ROWS = 4;
	static final int COLUMNS = 9;

	record Cell(int column, int row, CustomItem item) {
	}

	record Label(int column, Families.Family family) {
	}

	record Page(List<Cell> cells, List<Label> labels) {
	}

	private final String heading;
	private final @Nullable Icon head;
	private final @Nullable Runnable headClick;
	private final Function<CustomItem, List<String>> notes;
	private final List<Page> pages;
	private int page;

	private FamilyMenu(ServerPlayer player, String heading, @Nullable Icon head, @Nullable Runnable headClick, Collection<CustomItem> items,
		Function<CustomItem, List<String>> notes) {
		super(player, "&8" + heading, 6);
		this.heading = heading;
		this.head = head;
		this.headClick = headClick;
		this.notes = notes;
		this.pages = layout(Families.of(items));
	}

	/** Opens the items under a heading. {@code notes} gives each item's extra tooltip lines, or an empty list. */
	public static void open(ServerPlayer player, String heading, Collection<CustomItem> items, Function<CustomItem, List<String>> notes) {
		new FamilyMenu(player, heading, null, null, items, notes).open();
	}

	/** A material's own page: the material itself in the bar at the bottom, and everything that is made with it above. */
	public static void openMaterial(ServerPlayer player, CustomItem material) {
		Set<CustomItem> made = madeWith(material.id());
		Icon head = Icon.of(CustomItems.stack(material.id(), 1)).lore("", "&7Goes into &f" + made.size() + " &7things, shown above.",
			"&eClick to see where it comes from");
		new FamilyMenu(player, "Made with " + material.name(), head, () -> new ItemPage(player, material).open(), made, item -> List.of()).open();
	}

	/** The whole of one line, with what it is mostly made of in the bar at the bottom. */
	static void openFamily(ServerPlayer player, Families.Family family) {
		CustomItem material = mainMaterial(family);
		Icon head = material == null ? null : Icon.of(CustomItems.stack(material.id(), 1)).lore("", "&7Most of the " + family.name() + " line is made of this.",
			"&eClick to see everything made with it");
		new FamilyMenu(player, family.name(), head, material == null ? null : () -> openMaterial(player, material), family.items(), item -> List.of()).open();
	}

	/** Every custom item that has this one in a recipe, in the order the recipes were registered. */
	static Set<CustomItem> madeWith(String materialId) {
		Set<CustomItem> made = new LinkedHashSet<>();
		for (Recipe recipe : Recipes.usedIn(materialId)) {
			CustomItem result = CustomItems.find(recipe.result());
			if (result != null) {
				made.add(result);
			}
		}
		return made;
	}

	/** The custom ingredient the most recipes of a line ask for, or null when its recipes ask for none. */
	static @Nullable CustomItem mainMaterial(Families.Family family) {
		Map<String, Integer> uses = new LinkedHashMap<>();
		for (CustomItem item : family.items()) {
			for (Recipe recipe : Recipes.byResult(item.id())) {
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					if (CustomItems.find(ingredient.id()) != null) {
						uses.merge(ingredient.id(), 1, Integer::sum);
					}
				}
			}
		}
		String best = null;
		for (Map.Entry<String, Integer> entry : uses.entrySet()) {
			if (best == null || entry.getValue() > uses.get(best)) {
				best = entry.getKey();
			}
		}
		return best == null ? null : CustomItems.find(best);
	}

	/**
	 * Where everything goes. A line is as many columns as it needs: its armour first, then the rest four to a column.
	 * Lines sit side by side with one empty column between and start a new page when the next would not fit. What
	 * belongs to no line comes last, a full page at a time.
	 */
	static List<Page> layout(List<Families.Family> families) {
		List<Page> pages = new ArrayList<>();
		List<Cell> cells = new ArrayList<>();
		List<Label> labels = new ArrayList<>();
		int x = 0;
		for (Families.Family family : families) {
			if (family.loose()) {
				continue;
			}
			List<List<CustomItem>> columns = columns(family);
			for (int from = 0; from < columns.size(); from += COLUMNS) {
				int width = Math.min(COLUMNS, columns.size() - from);
				if (x + width > COLUMNS) {
					pages.add(new Page(cells, labels));
					cells = new ArrayList<>();
					labels = new ArrayList<>();
					x = 0;
				}
				labels.add(new Label(x, family));
				for (int c = 0; c < width; c++) {
					List<CustomItem> column = columns.get(from + c);
					for (int row = 0; row < column.size(); row++) {
						cells.add(new Cell(x + c, row, column.get(row)));
					}
				}
				x += width + 1;
			}
		}
		if (!cells.isEmpty()) {
			pages.add(new Page(cells, labels));
		}
		for (Families.Family family : families) {
			if (!family.loose()) {
				continue;
			}
			List<CustomItem> items = family.items();
			for (int from = 0; from < items.size(); from += ROWS * COLUMNS) {
				List<Cell> grid = new ArrayList<>();
				for (int i = from; i < Math.min(items.size(), from + ROWS * COLUMNS); i++) {
					grid.add(new Cell((i - from) % COLUMNS, (i - from) / COLUMNS, items.get(i)));
				}
				pages.add(new Page(grid, List.of(new Label(0, family))));
			}
		}
		return pages;
	}

	/** A line as columns of four: the armour, helmet to boots, then weapons, tools and the rest. */
	private static List<List<CustomItem>> columns(Families.Family family) {
		List<List<CustomItem>> out = new ArrayList<>();
		for (List<CustomItem> part : List.of(family.armour(), family.gear())) {
			for (int from = 0; from < part.size(); from += ROWS) {
				out.add(part.subList(from, Math.min(part.size(), from + ROWS)));
			}
		}
		return out;
	}

	@Override
	protected void draw() {
		if (pages.isEmpty()) {
			set(22, Icon.of(Items.BARRIER).name("&7Nothing here"));
		} else {
			page = Math.clamp(page, 0, pages.size() - 1);
			Page shown = pages.get(page);
			for (Label label : shown.labels()) {
				Families.Family family = label.family();
				Icon name = Icon.of(Items.NAME_TAG).name("&e" + family.name())
					.lore("&f" + family.items().size() + " &7" + (family.loose() ? "things that belong to no set" : "pieces, in the columns below"));
				if (family.loose() || pages.size() == 1 && shown.labels().size() == 1) {
					set(label.column(), name);
				} else {
					set(label.column(), name.lore("&eClick to see this set by itself"), () -> openFamily(player, family));
				}
			}
			for (Cell cell : shown.cells()) {
				CustomItem item = cell.item();
				List<String> lore = new ArrayList<>(List.of(""));
				lore.addAll(notes.apply(item));
				lore.add("&eClick to see how it is made");
				set(9 * (1 + cell.row()) + cell.column(), Icon.of(CustomItems.stack(item.id(), 1)).lore(lore), () -> new ItemPage(player, item).open());
			}
		}
		if (head != null && headClick != null) {
			set(bottom(4), head, headClick);
		} else {
			set(bottom(4), Icon.of(Items.BOOK).name("&6" + heading).lore("&7Page &f" + (page + 1) + " &7of &f" + Math.max(1, pages.size())));
		}
		if (page > 0) {
			button(bottom(3), Icon.gui("back").name("&ePrevious page"), () -> {
				page--;
				refresh();
			});
		}
		if (page < pages.size() - 1) {
			button(bottom(5), Icon.gui("next").name("&eNext page").lore("&7Page &f" + (page + 2) + " &7of &f" + pages.size()), () -> {
				page++;
				refresh();
			});
		}
	}
}
