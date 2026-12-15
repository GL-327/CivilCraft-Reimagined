package com.civilcraft.research;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Families;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * How what a node opens is laid out. A set of armour has a row: its pieces, then the weapons and tools that go with it. Everything
 * that belongs to no set stands in columns by what it is for. Nothing here touches a menu, so the sums can be tested.
 */
final class Unlocks {
	/** Rows of items on a page: the six of the menu and three of the pack. */
	static final int ROWS = 9;
	/** Columns across a page. */
	static final int WIDE = 9;
	/** Items on a set's row, after its stand. */
	static final int ROW_ROOM = WIDE - 1;
	/** The fewest items a column may hold for columns to share a page with sets. Fewer and the columns start a page of their own. */
	static final int LEAST = 2;

	/** What a loose item is for. The order here is the order of the columns. */
	enum Group {
		WEAPONS("Weapons", Items.IRON_SWORD),
		TOOLS("Tools", Items.IRON_PICKAXE),
		ARMOUR("Armour", Items.IRON_CHESTPLATE),
		TALISMANS("Talismans", Items.TOTEM_OF_UNDYING),
		PETS("Pets", Items.BONE),
		SUPPLIES("Supplies", Items.BREAD),
		ARTIFACTS("Artifacts", Items.BEACON),
		ENCHANTED("Enchanted items", Items.AMETHYST_SHARD),
		PARTS("Parts", Items.IRON_INGOT);

		private final String label;
		private final Item icon;

		Group(String label, Item icon) {
			this.label = label;
			this.icon = icon;
		}

		String label() {
			return label;
		}

		Item icon() {
			return icon;
		}

		/** Stations, machines and devices are artifacts. A material is an enchanted item when it is one of the compacted ones, else a part. */
		static Group of(CustomItem item) {
			ItemKind kind = item.kind();
			if (kind.isWeapon()) {
				return WEAPONS;
			}
			if (kind.isTool()) {
				return TOOLS;
			}
			if (kind.isArmor()) {
				return ARMOUR;
			}
			return switch (kind) {
				case RELIC -> TALISMANS;
				case PET -> PETS;
				case CONSUMABLE -> SUPPLIES;
				case STATION -> ARTIFACTS;
				default -> item.id().startsWith("enchanted_") || item.id().startsWith("refined_") || item.id().startsWith("enchant_book") ? ENCHANTED : PARTS;
			};
		}
	}

	/** A set: its armour and everything that goes with it. */
	record Line(String key, String name, List<CustomItem> items) {
		/** Helmet, chestplate, leggings and boots, in that order. */
		List<CustomItem> armour() {
			return pick(true, false, false);
		}

		List<CustomItem> weapons() {
			return pick(false, true, false);
		}

		/** The tools, then anything else the line holds that is neither worn nor a weapon. */
		List<CustomItem> tools() {
			return pick(false, false, true);
		}

		/** The whole line in the order a row shows it: what is worn, then weapons, then tools. */
		List<CustomItem> inOrder() {
			List<CustomItem> out = new ArrayList<>(armour());
			out.addAll(weapons());
			out.addAll(tools());
			return out;
		}

		private List<CustomItem> pick(boolean worn, boolean weapons, boolean rest) {
			List<CustomItem> out = new ArrayList<>();
			for (CustomItem item : items) {
				ItemKind kind = item.kind();
				if (kind.isArmor() ? worn : kind.isWeapon() ? weapons : rest) {
					out.add(item);
				}
			}
			out.sort(Comparator.comparingInt(item -> item.kind().ordinal()));
			return out;
		}
	}

	/** One column of loose items under the heading of their group. A group with more than fit has several. */
	record Column(Group group, List<CustomItem> items) {
	}

	/**
	 * One page: sets a row each from the top, then, when there are columns, a row of headings and {@code columnRows} rows of
	 * items under it.
	 */
	record Page(List<Line> sets, List<Column> columns, int columnRows) {
		/** The row the headings stand on, or {@link #ROWS} for a page that is sets all the way down. */
		int headingRow() {
			return columns.isEmpty() ? ROWS : sets.size();
		}
	}

	/** Everything a node opens, sorted. */
	record Sorted(List<Line> sets, Map<Group, List<CustomItem>> loose) {
		List<Page> pages() {
			return Unlocks.pages(sets, loose);
		}
	}

	private Unlocks() {
	}

	/**
	 * Sorts what a node opens. A family with armour in it is a set, and it also takes any loose weapon or tool made mainly of the
	 * material the set is mainly made of. Everything else, a family of tools with no armour included, goes to its group.
	 */
	static Sorted sort(List<CustomItem> unlocks) {
		List<Line> sets = new ArrayList<>();
		List<CustomItem> loose = new ArrayList<>();
		for (Families.Family family : Families.of(unlocks)) {
			if (family.loose() || family.armour().isEmpty()) {
				loose.addAll(family.items());
			} else {
				sets.add(new Line(family.key(), family.name(), new ArrayList<>(family.items())));
			}
		}
		for (Line set : sets) {
			String material = mainMaterial(set.armour());
			if (material == null) {
				continue;
			}
			for (var it = loose.iterator(); it.hasNext();) {
				CustomItem item = it.next();
				if ((item.kind().isWeapon() || item.kind().isTool()) && material.equals(mainMaterial(List.of(item)))) {
					set.items().add(item);
					it.remove();
				}
			}
		}
		Map<Group, List<CustomItem>> groups = new EnumMap<>(Group.class);
		for (CustomItem item : loose) {
			groups.computeIfAbsent(Group.of(item), group -> new ArrayList<>()).add(item);
		}
		return new Sorted(List.copyOf(sets), groups);
	}

	/** The custom ingredient these items take the most of, counting every recipe, or null when they take none. */
	static @Nullable String mainMaterial(List<CustomItem> items) {
		Map<String, Integer> totals = totals(items, true);
		String best = null;
		for (Map.Entry<String, Integer> entry : totals.entrySet()) {
			if (best == null || entry.getValue() > totals.get(best)) {
				best = entry.getKey();
			}
		}
		return best;
	}

	/** What a set is made of, the most used first: at most {@code most} ingredient ids, vanilla ones included. */
	static List<String> madeOf(Line line, int most) {
		Map<String, Integer> totals = totals(line.items(), false);
		List<String> ids = new ArrayList<>(totals.keySet());
		ids.sort(Comparator.comparingInt((String id) -> -totals.get(id)));
		// A piece of the set that goes into another piece of it is not what the set is made of.
		ids.removeIf(id -> line.items().stream().anyMatch(item -> item.id().equals(id)));
		return ids.subList(0, Math.min(most, ids.size()));
	}

	private static Map<String, Integer> totals(List<CustomItem> items, boolean customOnly) {
		Map<String, Integer> totals = new LinkedHashMap<>();
		for (CustomItem item : items) {
			for (Recipe recipe : Recipes.byResult(item.id())) {
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					if (!customOnly || CustomItems.find(ingredient.id()) != null) {
						totals.merge(ingredient.id(), ingredient.count(), Integer::sum);
					}
				}
			}
		}
		return totals;
	}

	/**
	 * The pages. Sets fill pages nine rows at a time. The columns go under the last sets when at least {@link #LEAST} rows of
	 * items fit there and every column fits across, and otherwise start on a page of their own, nine across.
	 */
	static List<Page> pages(List<Line> sets, Map<Group, List<CustomItem>> loose) {
		List<Page> pages = new ArrayList<>();
		int from = 0;
		while (sets.size() - from > ROWS) {
			pages.add(new Page(sets.subList(from, from + ROWS), List.of(), 0));
			from += ROWS;
		}
		List<Line> last = sets.subList(from, sets.size());
		if (loose.isEmpty()) {
			if (!last.isEmpty() || pages.isEmpty()) {
				pages.add(new Page(last, List.of(), 0));
			}
			return pages;
		}
		int room = ROWS - last.size() - 1;
		List<Column> columns = room >= LEAST ? columns(loose, room) : List.of();
		if (room < LEAST || columns.size() > WIDE) {
			if (!last.isEmpty()) {
				pages.add(new Page(last, List.of(), 0));
			}
			last = List.of();
			room = ROWS - 1;
			columns = columns(loose, room);
		}
		for (int at = 0; at < columns.size(); at += WIDE) {
			pages.add(new Page(at == 0 ? last : List.of(), columns.subList(at, Math.min(columns.size(), at + WIDE)), room));
		}
		return pages;
	}

	/** Every group cut into columns of at most {@code rows} items, in the order of the groups. */
	static List<Column> columns(Map<Group, List<CustomItem>> loose, int rows) {
		List<Column> columns = new ArrayList<>();
		for (Group group : Group.values()) {
			List<CustomItem> items = loose.getOrDefault(group, List.of());
			for (int at = 0; at < items.size(); at += rows) {
				columns.add(new Column(group, items.subList(at, Math.min(items.size(), at + rows))));
			}
		}
		return columns;
	}
}
