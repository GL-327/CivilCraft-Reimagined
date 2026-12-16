package com.civilcraft.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A recipe that produces {@code result} from items in a 3x3 grid. Ingredient ids are custom ids
 * ("enchanted_iron") or vanilla ones ("minecraft:iron_ingot"), and each grid slot has to hold at least the
 * ingredient's count, which is how 32 per slot compaction works.
 *
 * <pre>{@code
 * Recipe.shapeless("enchanted_iron", 1).with("minecraft:iron_ingot", 32, 5).register();
 * Recipe.shaped("iron_pike", 1, "X", "X", "S").with('X', "enchanted_iron", 2).with('S', "minecraft:stick").gate("collection", "iron:3").register();
 * }</pre>
 */
public final class Recipe {
	public record Ingredient(String id, int count) {
	}

	/** A named requirement; features provide the checks later through {@link Gates}. */
	public record Gate(String type, String arg) {
	}

	/** A recipe matched against a grid: how many items each of the 9 slots gives up per craft. */
	public record Match(Recipe recipe, int[] need) {
		/** How many times the grid holds the ingredients for. */
		public int maxCrafts(ItemStack[] grid) {
			int[] have = new int[need.length];
			for (int slot = 0; slot < have.length; slot++) {
				have[slot] = grid[slot].getCount();
			}
			return fullSets(have, need);
		}

		public void consume(ItemStack[] grid, int crafts) {
			for (int slot = 0; slot < need.length; slot++) {
				if (need[slot] > 0) {
					grid[slot].shrink(need[slot] * crafts);
				}
			}
		}
	}

	public static final int SIZE = 3;

	/** How many full sets of a recipe the slots hold: the least of what each slot has divided by what it owes per craft. */
	public static int fullSets(int[] have, int[] need) {
		int sets = Integer.MAX_VALUE;
		for (int slot = 0; slot < need.length; slot++) {
			if (need[slot] > 0) {
				sets = Math.min(sets, Math.max(0, have[slot]) / need[slot]);
			}
		}
		return sets == Integer.MAX_VALUE ? 0 : sets;
	}

	private final String result;
	private final int resultCount;
	private final String[] rows;
	private final Map<Character, Ingredient> keys = new HashMap<>();
	private final List<Ingredient> loose = new ArrayList<>();
	private final List<Gate> gates = new ArrayList<>();
	private Station station = Station.GRID;
	private boolean mirrorable;
	private @Nullable String base;
	private @Nullable Ingredient[] cells;
	private int width;
	private int height;

	private Recipe(String result, int resultCount, @Nullable String[] rows) {
		if (resultCount < 1) {
			throw new IllegalArgumentException(result + ": result count must be at least 1");
		}
		this.result = CustomItems.canonical(result);
		this.resultCount = resultCount;
		this.rows = rows;
	}

	/**
	 * Rows of up to three characters, one per grid row; a space is an empty slot. Define each letter with {@code with}. Like
	 * vanilla, the pattern matches anywhere it fits in the grid and flipped left to right.
	 */
	public static Recipe shaped(String result, int count, String... rows) {
		if (rows.length < 1 || rows.length > SIZE) {
			throw new IllegalArgumentException(result + ": a shaped recipe has 1 to 3 rows");
		}
		Recipe recipe = new Recipe(result, count, rows);
		recipe.mirrorable = true;
		return recipe;
	}

	public static Recipe shapeless(String result, int count) {
		return new Recipe(result, count, null);
	}

	/**
	 * An in-place upgrade at the altar: the centre item {@code baseId} keeps its data and gains the upgraded flag instead of
	 * being consumed, and the ingredients (up to 8 slots) are paid on top. Declare them with the shapeless {@code with} methods.
	 */
	public static Recipe upgrade(String baseId) {
		Recipe recipe = new Recipe(baseId, 1, null);
		recipe.base = recipe.result;
		recipe.station = Station.ALTAR;
		return recipe;
	}

	/** The same recipe laid out in a shape: same result, station and gates, and it also matches flipped left to right. */
	Recipe reshaped(String[] newRows, Map<Character, Ingredient> newKeys) {
		Recipe shaped = new Recipe(result, resultCount, newRows);
		shaped.keys.putAll(newKeys);
		shaped.gates.addAll(gates);
		shaped.station = station;
		shaped.mirrorable = true;
		shaped.build();
		return shaped;
	}

	/** Defines a letter of the pattern: {@code with('X', "enchanted_iron", 4)}. */
	public Recipe with(char key, String id, int count) {
		keys.put(key, new Ingredient(CustomItems.canonical(id), count));
		return this;
	}

	public Recipe with(char key, String id) {
		return with(key, id, 1);
	}

	/** Adds {@code slots} grid slots of an ingredient to a shapeless recipe, each holding {@code countPerSlot} items. */
	public Recipe with(String id, int countPerSlot, int slots) {
		for (int i = 0; i < slots; i++) {
			loose.add(new Ingredient(CustomItems.canonical(id), countPerSlot));
		}
		return this;
	}

	public Recipe with(String id, int countPerSlot) {
		return with(id, countPerSlot, 1);
	}

	public Recipe station(Station station) {
		this.station = station;
		return this;
	}

	/** Also accepts the pattern flipped left to right. Shaped recipes already do; kept for older declarations. */
	public Recipe mirrorable() {
		this.mirrorable = true;
		return this;
	}

	/** Requires a named condition such as {@code gate("collection", "iron:3")}; may be called more than once. */
	public Recipe gate(String type, String arg) {
		gates.add(new Gate(type, arg));
		return this;
	}

	public Recipe register() {
		build();
		Recipes.register(this);
		return this;
	}

	/** Checks the declaration and fixes the pattern into cells. */
	void build() {
		if (rows == null) {
			int max = base == null ? SIZE * SIZE : SIZE * SIZE - 1;
			if (loose.isEmpty() || loose.size() > max) {
				throw new IllegalStateException(result + ": a shapeless recipe needs 1 to " + max + " ingredient slots, has " + loose.size());
			}
			if (!keys.isEmpty()) {
				throw new IllegalStateException(result + ": letters belong to shaped recipes");
			}
		} else {
			buildCells();
		}
		for (Ingredient ingredient : ingredients()) {
			if (ingredient.count < 1 || ingredient.count > 64) {
				throw new IllegalStateException(result + ": ingredient " + ingredient.id + " needs a count of 1 to 64 per slot");
			}
		}
	}

	private void buildCells() {
		if (!loose.isEmpty()) {
			throw new IllegalStateException(result + ": plain ingredients belong to shapeless recipes");
		}
		height = rows.length;
		for (String row : rows) {
			if (row.length() > SIZE) {
				throw new IllegalStateException(result + ": a pattern row has at most 3 slots: '" + row + "'");
			}
			width = Math.max(width, row.length());
		}
		cells = new Ingredient[width * height];
		Set<Character> used = new HashSet<>();
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < rows[y].length(); x++) {
				char key = rows[y].charAt(x);
				if (key == ' ') {
					continue;
				}
				Ingredient ingredient = keys.get(key);
				if (ingredient == null) {
					throw new IllegalStateException(result + ": pattern letter '" + key + "' is not defined");
				}
				cells[y * width + x] = ingredient;
				used.add(key);
			}
		}
		if (!used.containsAll(keys.keySet())) {
			throw new IllegalStateException(result + ": a defined letter is not used in the pattern");
		}
		if (used.isEmpty()) {
			throw new IllegalStateException(result + ": the pattern is empty");
		}
		// An empty first or last row or column would make the shape ambiguous when matching, since a grid is matched by the box
		// its items fill. A gap inside, like the one between a pair of boots, is fine.
		for (int x : new int[] {0, width - 1}) {
			boolean any = false;
			for (int y = 0; y < height; y++) {
				any |= cells[y * width + x] != null;
			}
			if (!any) {
				throw new IllegalStateException(result + ": the pattern has an empty column at its edge; trim it");
			}
		}
		for (int y : new int[] {0, height - 1}) {
			boolean any = false;
			for (int x = 0; x < width; x++) {
				any |= cells[y * width + x] != null;
			}
			if (!any) {
				throw new IllegalStateException(result + ": the pattern has an empty row at its edge; trim it");
			}
		}
	}

	public String result() {
		return result;
	}

	public int resultCount() {
		return resultCount;
	}

	public Station station() {
		return station;
	}

	public List<Gate> gates() {
		return List.copyOf(gates);
	}

	/** The centre item an altar upgrade transforms, or null for ordinary recipes. */
	public @Nullable String base() {
		return base;
	}

	public boolean isUpgrade() {
		return base != null;
	}

	public boolean isShaped() {
		return rows != null;
	}

	public boolean isMirrorable() {
		return mirrorable;
	}

	/** Every ingredient slot once: the pattern's slots left to right, top to bottom, or the shapeless list. */
	public List<Ingredient> ingredients() {
		if (rows == null) {
			return List.copyOf(loose);
		}
		List<Ingredient> list = new ArrayList<>();
		if (cells != null) {
			for (Ingredient cell : cells) {
				if (cell != null) {
					list.add(cell);
				}
			}
		}
		return list;
	}

	/** The ingredient to show in a 3x3 display slot, or null. Shapeless recipes fill the grid from the top left. */
	public @Nullable Ingredient displayCell(int x, int y) {
		if (rows == null) {
			int index = y * SIZE + x;
			return index < loose.size() ? loose.get(index) : null;
		}
		return x < width && y < height ? cells[y * width + x] : null;
	}

	/** Matches the 3x3 grid (row-major, empty slots are empty stacks) against this recipe, or returns null. */
	@Nullable Match match(ItemStack[] grid) {
		// Altar upgrades act on a centre item that the grid does not have.
		if (base != null) {
			return null;
		}
		return rows == null ? matchLoose(grid) : matchShaped(grid);
	}

	private @Nullable Match matchShaped(ItemStack[] grid) {
		int minX = SIZE;
		int minY = SIZE;
		int maxX = -1;
		int maxY = -1;
		for (int slot = 0; slot < grid.length; slot++) {
			if (!grid[slot].isEmpty()) {
				minX = Math.min(minX, slot % SIZE);
				maxX = Math.max(maxX, slot % SIZE);
				minY = Math.min(minY, slot / SIZE);
				maxY = Math.max(maxY, slot / SIZE);
			}
		}
		if (maxX - minX + 1 != width || maxY - minY + 1 != height) {
			return null;
		}
		Match match = matchShapedAt(grid, minX, minY, false);
		return match == null && mirrorable ? matchShapedAt(grid, minX, minY, true) : match;
	}

	private @Nullable Match matchShapedAt(ItemStack[] grid, int originX, int originY, boolean mirrored) {
		int[] need = new int[grid.length];
		Map<String, List<Integer>> slotsById = new HashMap<>();
		Map<String, List<Integer>> countsById = new HashMap<>();
		boolean unevenFailure = false;
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				Ingredient wanted = cells[y * width + (mirrored ? width - 1 - x : x)];
				int slot = (originY + y) * SIZE + originX + x;
				if (wanted == null) {
					if (!grid[slot].isEmpty()) {
						return null;
					}
				} else if (grid[slot].isEmpty() || !wanted.id.equals(CustomItems.recipeId(grid[slot]))) {
					return null;
				} else {
					slotsById.computeIfAbsent(wanted.id, k -> new ArrayList<>()).add(slot);
					countsById.computeIfAbsent(wanted.id, k -> new ArrayList<>()).add(wanted.count);
					if (grid[slot].getCount() < wanted.count) {
						unevenFailure = true;
					} else {
						need[slot] = wanted.count;
					}
				}
			}
		}
		if (!unevenFailure) {
			return new Match(this, need);
		}
		// Allow uneven per-slot splits of the same ingredient (e.g. 5/5/5/5/4) in any slot order of that same shape.
		int[] flexible = new int[grid.length];
		for (Map.Entry<String, List<Integer>> entry : slotsById.entrySet()) {
			List<Integer> slots = new ArrayList<>(entry.getValue());
			List<Integer> wants = new ArrayList<>(countsById.get(entry.getKey()));
			slots.sort((a, b) -> Integer.compare(grid[b].getCount(), grid[a].getCount()));
			wants.sort((a, b) -> Integer.compare(b, a));
			for (int i = 0; i < slots.size(); i++) {
				int slot = slots.get(i);
				int want = wants.get(i);
				if (grid[slot].getCount() < want) {
					return null;
				}
				flexible[slot] = want;
			}
		}
		return new Match(this, flexible);
	}

	private @Nullable Match matchLoose(ItemStack[] grid) {
		int filled = 0;
		for (ItemStack stack : grid) {
			if (!stack.isEmpty()) {
				filled++;
			}
		}
		if (filled != loose.size()) {
			return null;
		}
		int[] need = new int[grid.length];
		return assign(grid, 0, need) ? new Match(this, need) : null;
	}

	/** Gives every ingredient its own slot; backtracks because two ingredients can want the same item with different counts. */
	private boolean assign(ItemStack[] grid, int next, int[] need) {
		if (next == loose.size()) {
			return true;
		}
		Ingredient wanted = loose.get(next);
		for (int slot = 0; slot < grid.length; slot++) {
			if (need[slot] == 0 && accepts(wanted, grid[slot])) {
				need[slot] = wanted.count;
				if (assign(grid, next + 1, need)) {
					return true;
				}
				need[slot] = 0;
			}
		}
		return false;
	}

	private static boolean accepts(Ingredient wanted, ItemStack stack) {
		return !stack.isEmpty() && stack.getCount() >= wanted.count && wanted.id.equals(CustomItems.recipeId(stack));
	}
}
