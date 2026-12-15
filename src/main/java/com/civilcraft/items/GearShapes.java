package com.civilcraft.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Lays the grid recipes of armour, weapons and tools out in the vanilla shapes: a helmet is a helmet of material, a sword a
 * blade on a stick. Armour keeps the whole vanilla shape in its material and puts any extra in the gaps. A batch only lists
 * what a piece costs; this places it. The material there is most of spreads over the
 * shape, a few slots holding one more than the rest so the total is exactly what was listed. Sticks go in the handle and string
 * in the bowstring. Every other ingredient takes a set slot of its own, as a trim, a guard or a buckle would, and an amount too
 * big for one slot takes two.
 * <p>
 * In a pattern: {@code M} is the main material. {@code a} to {@code f} take the other ingredients in the order the pattern
 * gives and are main material when unused. {@code p} and {@code q} are handle slots, a stick when unused; {@code s} and
 * {@code t} string slots, a string when unused; {@code w} and {@code x} take an ingredient or stay empty. {@code H} is always
 * the handle and {@code S} always string. A kind lists a vanilla shape first and a fuller one for pieces that cost too much
 * to fit in it.
 */
final class GearShapes {
	private record Pattern(String[] rows, String order) {
	}

	private static final String STICK = "minecraft:stick";
	private static final String STRING = "minecraft:string";
	private static final int STACK = 64;
	private static final List<Pattern> AXE = List.of(new Pattern(new String[] {"Ma", "Mp", " H"}, "apw"),
		new Pattern(new String[] {"MaM", "bpc", " H "}, "abcp"));
	private static final List<Pattern> HEAVY = List.of(new Pattern(new String[] {"aMb", "cMd", "eMf"}, "abcdef"));
	private static final Map<ItemKind, List<Pattern>> PATTERNS = Map.ofEntries(
		Map.entry(ItemKind.HELMET, List.of(new Pattern(new String[] {"MMM", "MwM"}, "w"), new Pattern(new String[] {"MaM", "b c"}, "abc"), new Pattern(new String[] {"MaM", "bMc", "d e"}, "abcde"))),
		Map.entry(ItemKind.CHESTPLATE, List.of(new Pattern(new String[] {"MwM", "MMM", "MMM"}, "w"), new Pattern(new String[] {"b c", "MaM", "MdM"}, "adbc"), new Pattern(new String[] {"bec", "MaM", "MdM"}, "adbce"))),
		Map.entry(ItemKind.LEGGINGS, List.of(new Pattern(new String[] {"MMM", "MwM", "MxM"}, "wx"), new Pattern(new String[] {"MaM", "b c", "M M"}, "abc"), new Pattern(new String[] {"MaM", "b c", "d e"}, "abcde"))),
		Map.entry(ItemKind.BOOTS, List.of(new Pattern(new String[] {"MwM", "MxM"}, "wx"), new Pattern(new String[] {"a b", "M M"}, "ab"), new Pattern(new String[] {"a b", "c d", "M M"}, "abcd"))),
		Map.entry(ItemKind.SWORD, List.of(new Pattern(new String[] {"M", "a", "p"}, "ap"), new Pattern(new String[] {" M ", "bMc", " p "}, "bcp"),
			new Pattern(new String[] {"aMb", "cMd", " p "}, "abcdp"))),
		Map.entry(ItemKind.DAGGER, List.of(new Pattern(new String[] {"w", "M", "p"}, "pw"), new Pattern(new String[] {"aMb", " p "}, "abp"),
			new Pattern(new String[] {"aMb", "cpd"}, "abcdp"))),
		Map.entry(ItemKind.SPEAR, List.of(new Pattern(new String[] {"  M", " p ", "H  "}, "p"), new Pattern(new String[] {" aM", "bp ", "H  "}, "abp"),
			new Pattern(new String[] {"abM", "cpd", "He "}, "abcdep"))),
		Map.entry(ItemKind.AXE, AXE),
		Map.entry(ItemKind.MACE, List.of(new Pattern(new String[] {"aMb", " p ", " H "}, "abp"), new Pattern(new String[] {"aMb", "cpd", " H "}, "abcdp"))),
		Map.entry(ItemKind.TOOL_AXE, AXE),
		Map.entry(ItemKind.PICKAXE, List.of(new Pattern(new String[] {"MaM", " p ", " H "}, "ap"), new Pattern(new String[] {"MaM", "bpc", " H "}, "abcp"))),
		Map.entry(ItemKind.SHOVEL, List.of(new Pattern(new String[] {"M", "p", "H"}, "p"), new Pattern(new String[] {"aMb", " p ", " H "}, "abp"),
			new Pattern(new String[] {"aMb", "cpd", " H "}, "abcdp"))),
		Map.entry(ItemKind.HOE, List.of(new Pattern(new String[] {"Ma", " p", " H"}, "ap"), new Pattern(new String[] {"MaM", "bpc", " H "}, "abcp"))),
		Map.entry(ItemKind.BOW, List.of(new Pattern(new String[] {" Ms", "a S", " Mt"}, "ast"), new Pattern(new String[] {"bMs", "aMS", "cMt"}, "abcst"))),
		Map.entry(ItemKind.STAFF, List.of(new Pattern(new String[] {"  M", " a ", "p  "}, "ap"), new Pattern(new String[] {"bcM", "daf", "pe "}, "abcdefp"))),
		Map.entry(ItemKind.FISHING_ROD, List.of(new Pattern(new String[] {"  M", " Ms", "a t"}, "ast"), new Pattern(new String[] {" bM", "cMs", "a t"}, "abcst"))));

	private GearShapes() {
	}

	/** The shaped version of a shapeless grid recipe for a piece of gear, or null when it stays as it is. */
	static @Nullable Recipe shape(Recipe recipe, ItemKind kind) {
		List<Pattern> patterns = PATTERNS.get(kind);
		if (patterns == null || recipe.isShaped() || recipe.isUpgrade() || recipe.station() != Station.GRID) {
			return null;
		}
		Map<String, Integer> totals = new LinkedHashMap<>();
		for (Recipe.Ingredient ingredient : recipe.ingredients()) {
			totals.merge(ingredient.id(), ingredient.count(), Integer::sum);
		}
		List<Pattern> tries = new ArrayList<>(patterns);
		tries.addAll(HEAVY);
		for (Pattern pattern : tries) {
			Recipe shaped = fit(recipe, pattern, totals);
			if (shaped != null) {
				return shaped;
			}
		}
		return null;
	}

	/** Places the ingredients in one pattern, or null when they do not fit it. */
	private static @Nullable Recipe fit(Recipe recipe, Pattern pattern, Map<String, Integer> totals) {
		int height = pattern.rows.length, width = 3;
		char[] letters = new char[width * height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				letters[y * width + x] = x < pattern.rows[y].length() ? pattern.rows[y].charAt(x) : ' ';
			}
		}
		// What each cell ends up holding: an ingredient id, or null for nothing.
		String[] holds = new String[letters.length];
		boolean[] taken = new boolean[letters.length];
		String main = null;
		for (Map.Entry<String, Integer> entry : totals.entrySet()) {
			if (main == null || entry.getValue() > totals.get(main)) {
				main = entry.getKey();
			}
		}
		List<String> others = new ArrayList<>(totals.keySet());
		others.remove(main);
		// Sticks fill the handle and string the bowstring before anything else gets a slot.
		for (String special : new String[] {STICK, STRING}) {
			if (!others.contains(special)) {
				continue;
			}
			String slots = special.equals(STICK) ? "pqH" : "stS";
			List<Integer> cells = cellsOf(letters, taken, slots);
			if (cells.isEmpty()) {
				continue;
			}
			int need = (totals.get(special) + STACK - 1) / STACK;
			if (cells.size() < need) {
				return null;
			}
			for (int cell : cells) {
				holds[cell] = special;
				taken[cell] = true;
			}
			others.remove(special);
		}
		// The rest take the pattern's own slots in order, then main slots from the far end if they run out.
		for (String other : others) {
			int need = (totals.get(other) + STACK - 1) / STACK;
			// A lone extra spreads over the gaps in the shape, one in each, like the string between a pair of boots.
			if (others.size() == 1) {
				need = Math.max(need, Math.min(totals.get(other), cellsOf(letters, taken, "wx").size()));
			}
			for (int i = 0; i < need; i++) {
				int cell = nextFree(letters, taken, pattern.order);
				if (cell < 0) {
					cell = lastMain(letters, taken);
				}
				if (cell < 0) {
					return null;
				}
				holds[cell] = other;
				taken[cell] = true;
			}
		}
		int mainCells = 0;
		for (int cell = 0; cell < letters.length; cell++) {
			if (taken[cell]) {
				continue;
			}
			char letter = letters[cell];
			if (letter == 'M' || letter >= 'a' && letter <= 'f') {
				holds[cell] = main;
				mainCells++;
			} else if (letter == 'p' || letter == 'q' || letter == 'H') {
				holds[cell] = STICK;
			} else if (letter == 's' || letter == 't' || letter == 'S') {
				holds[cell] = STRING;
			}
		}
		if (mainCells == 0 || (totals.get(main) + mainCells - 1) / mainCells > STACK) {
			return null;
		}
		return build(recipe, holds, totals, height);
	}

	private static List<Integer> cellsOf(char[] letters, boolean[] taken, String slots) {
		List<Integer> cells = new ArrayList<>();
		for (int cell = 0; cell < letters.length; cell++) {
			if (!taken[cell] && slots.indexOf(letters[cell]) >= 0) {
				cells.add(cell);
			}
		}
		return cells;
	}

	private static int nextFree(char[] letters, boolean[] taken, String order) {
		for (char letter : order.toCharArray()) {
			for (int cell = 0; cell < letters.length; cell++) {
				if (!taken[cell] && letters[cell] == letter) {
					return cell;
				}
			}
		}
		return -1;
	}

	/** The last main material slot in reading order, so a trim borrows from the bottom of the shape. Never the only one left. */
	private static int lastMain(char[] letters, boolean[] taken) {
		int free = 0, last = -1;
		for (int cell = 0; cell < letters.length; cell++) {
			if (!taken[cell] && letters[cell] == 'M') {
				free++;
				last = cell;
			}
		}
		return free > 1 ? last : -1;
	}

	/** Turns the cells into rows and letters, each ingredient split evenly over its cells with the remainder on the first few. */
	private static Recipe build(Recipe recipe, String[] holds, Map<String, Integer> totals, int height) {
		Map<String, List<Integer>> cellsById = new LinkedHashMap<>();
		for (int cell = 0; cell < holds.length; cell++) {
			if (holds[cell] != null) {
				cellsById.computeIfAbsent(holds[cell], id -> new ArrayList<>()).add(cell);
			}
		}
		char[] out = new char[holds.length];
		java.util.Arrays.fill(out, ' ');
		Map<Character, Recipe.Ingredient> keys = new HashMap<>();
		char next = 'A';
		for (Map.Entry<String, List<Integer>> entry : cellsById.entrySet()) {
			String id = entry.getKey();
			List<Integer> cells = entry.getValue();
			// Sticks and string the batch did not list are one each; listed ones are spread like anything else.
			int total = totals.getOrDefault(id, cells.size());
			int each = Math.max(1, total / cells.size());
			int heavier = total >= cells.size() ? total % cells.size() : 0;
			char light = next++;
			char heavy = next++;
			for (int cell : cells) {
				out[cell] = heavier-- > 0 ? heavy : light;
			}
			keys.put(light, new Recipe.Ingredient(id, each));
			keys.put(heavy, new Recipe.Ingredient(id, each + 1));
		}
		String[] rows = new String[height];
		for (int y = 0; y < height; y++) {
			rows[y] = new String(out, y * 3, 3);
		}
		String[] trimmed = trim(rows);
		String joined = String.join("", trimmed);
		keys.keySet().removeIf(key -> joined.indexOf(key) < 0);
		return recipe.reshaped(trimmed, keys);
	}

	/** Drops rows and columns that ended up empty at the edges, so the shape can sit anywhere in the grid. */
	private static String[] trim(String[] rows) {
		int top = rows.length, bottom = -1, left = 3, right = -1;
		for (int y = 0; y < rows.length; y++) {
			for (int x = 0; x < rows[y].length(); x++) {
				if (rows[y].charAt(x) != ' ') {
					top = Math.min(top, y);
					bottom = Math.max(bottom, y);
					left = Math.min(left, x);
					right = Math.max(right, x);
				}
			}
		}
		List<String> out = new ArrayList<>();
		for (int y = top; y <= bottom; y++) {
			out.add(rows[y].substring(left, right + 1));
		}
		return out.toArray(String[]::new);
	}
}
