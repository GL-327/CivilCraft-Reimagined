package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.items.enchant.EnchantBooks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import org.jspecify.annotations.Nullable;

/**
 * Unified recipe lookup across both CivilCraft custom recipes ({@link Recipes}) and base-game vanilla recipes
 * ({@link RecipeManager}), resolving exact 3x3 / station slot placement and highlighting where an inspected item goes.
 */
public final class RecipeLookup {
	/** Outer 8 slots around the centre slot (4) for Runic Altar upgrade displays. */
	private static final int[] ALTAR_RING = {0, 1, 2, 3, 5, 6, 7, 8};

	public enum Category {
		MODDED(0, "Modded"),
		CRAFTING(1, "Crafting"),
		SMELTING(2, "Cooking"),
		SMITHING(3, "Smithing"),
		STONECUTTER(4, "Stonecutter");

		public final int sortOrder;
		public final String label;

		Category(int sortOrder, String label) {
			this.sortOrder = sortOrder;
			this.label = label;
		}
	}

	/** One populated cell in the 3x3 recipe display grid. */
	public record Slot(ItemStack shown, String id, int count, boolean matchesTarget, int alternatives, String role) {
	}

	/** A single displayable recipe (custom or vanilla) with a 9-element row-major grid (null for empty cells). */
	public record Entry(
		boolean custom,
		Category category,
		String stationName,
		ItemStack stationIcon,
		String layoutLabel,
		List<@Nullable Slot> grid,
		ItemStack result,
		String resultId,
		List<Recipe.Gate> gates,
		boolean upgrade,
		String hint
	) {
		/** Total items of the inspected target needed across all highlighted slots in this recipe. */
		public int targetTotalCount() {
			int total = 0;
			for (Slot slot : grid) {
				if (slot != null && slot.matchesTarget()) {
					total += slot.count();
				}
			}
			return total;
		}

		/** Number of distinct grid slots where the inspected target goes. */
		public int targetSlotCount() {
			int total = 0;
			for (Slot slot : grid) {
				if (slot != null && slot.matchesTarget()) {
					total++;
				}
			}
			return total;
		}
	}

	/** Combined lookup result for a single inspected item. */
	public record Result(String id, String displayName, ItemStack icon, boolean custom, List<Entry> craft, List<Entry> usedIn) {
	}

	/** Pre-resolved vanilla recipe entry cached per {@link RecipeManager} so clicking items in-game is instant. */
	private record VanillaSlot(List<ItemStack> options, Set<String> ids, String role, boolean matchable) {
		@Nullable ItemStack stackFor(String targetId) {
			for (ItemStack option : options) {
				if (targetId.equals(CustomItems.idOf(option))) {
					return option.copy();
				}
			}
			return options.isEmpty() ? null : options.getFirst().copy();
		}
	}

	private record VanillaRecipe(
		Category category,
		String stationName,
		ItemStack stationIcon,
		String layoutLabel,
		List<@Nullable VanillaSlot> grid,
		ItemStack result,
		String resultId,
		String hint
	) {
		Entry materialize(@Nullable String highlightId) {
			List<@Nullable Slot> slots = new ArrayList<>(9);
			for (int i = 0; i < 9; i++) {
				VanillaSlot vs = grid.get(i);
				if (vs == null || vs.options().isEmpty()) {
					slots.add(null);
					continue;
				}
				boolean match = highlightId != null && vs.matchable() && vs.ids().contains(highlightId);
				ItemStack shown = match ? vs.stackFor(highlightId) : vs.options().getFirst().copy();
				if (shown == null || shown.isEmpty()) {
					slots.add(null);
					continue;
				}
				String slotId = CustomItems.idOf(shown);
				if (slotId == null) {
					slots.add(null);
					continue;
				}
				slots.add(new Slot(shown, slotId, Math.max(1, shown.getCount()), match, vs.ids().size(), vs.role()));
			}
			return new Entry(false, category, stationName, stationIcon.copy(), layoutLabel, Collections.unmodifiableList(slots),
				result.copy(), resultId, List.of(), false, hint);
		}
	}

	private static final class VanillaIndex {
		final Map<String, List<VanillaRecipe>> byResult = new HashMap<>();
		final Map<String, List<VanillaRecipe>> byIngredient = new HashMap<>();

		void add(VanillaRecipe recipe) {
			byResult.computeIfAbsent(recipe.resultId(), k -> new ArrayList<>()).add(recipe);
			Set<String> seen = new HashSet<>();
			for (VanillaSlot slot : recipe.grid()) {
				if (slot == null || !slot.matchable()) {
					continue;
				}
				for (String id : slot.ids()) {
					if (seen.add(id)) {
						byIngredient.computeIfAbsent(id, k -> new ArrayList<>()).add(recipe);
					}
				}
			}
		}
	}

	private static volatile @Nullable RecipeManager cachedManager;
	private static volatile VanillaIndex cachedIndex = new VanillaIndex();

	private RecipeLookup() {
	}

	/** Looks up both crafting recipes and "used in" recipes for a live stack (vanilla or CivilCraft custom). */
	public static @Nullable Result inspect(ServerLevel level, ItemStack stack) {
		String id = CustomItems.recipeId(stack);
		if (id == null) {
			return null;
		}
		return inspectById(level, id);
	}

	/** Looks up both crafting recipes and "used in" recipes by canonical custom id or vanilla identifier. */
	public static @Nullable Result inspectById(ServerLevel level, String rawId) {
		String id = resolveId(rawId);
		if (id == null) {
			return null;
		}
		RecipeManager manager = level.getServer().getRecipeManager();
		ContextMap ctx = SlotDisplayContext.fromLevel(level);
		VanillaIndex vanilla = indexFor(manager, ctx);
		return buildResult(id, vanilla);
	}

	/** Pure/testable lookup over custom recipes plus an explicit vanilla recipe collection and slot context. */
	static Result inspect(String id, Collection<RecipeHolder<?>> vanillaHolders, ContextMap ctx) {
		VanillaIndex index = buildVanillaIndex(vanillaHolders, ctx);
		return buildResult(CustomItems.canonical(id), index);
	}

	/** Pure/testable lookup over custom recipes plus explicit vanilla {@link RecipeDisplay} entries. */
	static Result inspectDisplays(String id, Collection<RecipeDisplay> displays, ContextMap ctx) {
		VanillaIndex index = new VanillaIndex();
		for (RecipeDisplay display : displays) {
			VanillaRecipe converted = convertDisplay(display, ctx);
			if (converted != null) {
				index.add(converted);
			}
		}
		return buildResult(CustomItems.canonical(id), index);
	}

	/** Resolves a user-typed name or id (e.g. "diamond", "minecraft:diamond", "hpebm_mk1", "Oak Planks") to a canonical id. */
	public static @Nullable String resolveId(String input) {
		if (input == null || input.isBlank()) {
			return null;
		}
		String clean = input.strip();
		String canonical = CustomItems.canonical(clean);
		if (CustomItems.find(canonical) != null || EnchantBooks.isKey(canonical) && EnchantBooks.parse(canonical) != null) {
			return canonical;
		}
		String lower = clean.toLowerCase(Locale.ROOT).replace(' ', '_');
		String lowerCanonical = CustomItems.canonical(lower);
		if (CustomItems.find(lowerCanonical) != null) {
			return lowerCanonical;
		}
		// Exact vanilla id (with or without minecraft: prefix)
		Identifier direct = lower.contains(":") ? Identifier.tryParse(lower) : Identifier.tryParse("minecraft:" + lower);
		if (direct != null && BuiltInRegistries.ITEM.containsKey(direct)) {
			return direct.toString();
		}
		// Display-name search across custom items first, then vanilla items
		String query = clean.toLowerCase(Locale.ROOT);
		for (CustomItem item : CustomItems.all()) {
			if (item.name().equalsIgnoreCase(clean) || item.id().equalsIgnoreCase(lower)) {
				return item.id();
			}
		}
		for (CustomItem item : CustomItems.all()) {
			if (item.name().toLowerCase(Locale.ROOT).contains(query) || item.id().contains(lower)) {
				return item.id();
			}
		}
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR || CustomItems.of(new ItemStack(item)) != null) {
				continue;
			}
			String name = new ItemStack(item).getHoverName().getString();
			if (name.equalsIgnoreCase(clean)) {
				return BuiltInRegistries.ITEM.getKey(item).toString();
			}
		}
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR || CustomItems.of(new ItemStack(item)) != null) {
				continue;
			}
			String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
			String key = BuiltInRegistries.ITEM.getKey(item).getPath();
			if (name.contains(query) || key.contains(lower)) {
				return BuiltInRegistries.ITEM.getKey(item).toString();
			}
		}
		return null;
	}

	/** Clears the cached vanilla index (called on tests or server reload). */
	static void clearCache() {
		cachedManager = null;
		cachedIndex = new VanillaIndex();
	}

	private static Result buildResult(String id, VanillaIndex vanilla) {
		CustomItem custom = CustomItems.find(id);
		ItemStack icon = CustomItems.resolve(id, 1);
		String displayName = custom != null ? custom.name() : icon.getHoverName().getString();

		// 1. How to craft this item
		List<Entry> craft = new ArrayList<>();
		for (Recipe recipe : Recipes.byResult(id)) {
			craft.add(fromCustom(recipe, null));
		}
		for (Recipe recipe : Recipes.byBase(id)) {
			craft.add(fromCustom(recipe, null));
		}
		for (VanillaRecipe vr : vanilla.byResult.getOrDefault(id, List.of())) {
			craft.add(vr.materialize(null));
		}

		// 2. All recipes that use this item (highlighting exactly where it goes)
		List<Entry> usedIn = new ArrayList<>();
		Set<Recipe> seenCustom = new HashSet<>();
		for (Recipe recipe : Recipes.usedIn(id)) {
			if (seenCustom.add(recipe)) {
				usedIn.add(fromCustom(recipe, id));
			}
		}
		for (Recipe recipe : Recipes.byBase(id)) {
			if (seenCustom.add(recipe)) {
				usedIn.add(fromCustom(recipe, id));
			}
		}
		for (VanillaRecipe vr : vanilla.byIngredient.getOrDefault(id, List.of())) {
			usedIn.add(vr.materialize(id));
		}

		Comparator<Entry> order = Comparator
			.comparingInt((Entry e) -> e.category().sortOrder)
			.thenComparing(e -> e.result().getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
		craft.sort(order);
		usedIn.sort(order);

		return new Result(id, displayName, icon, custom != null, dedupe(craft), dedupe(usedIn));
	}

	private static List<Entry> dedupe(List<Entry> entries) {
		Map<String, Entry> unique = new LinkedHashMap<>();
		for (Entry entry : entries) {
			StringBuilder key = new StringBuilder();
			key.append(entry.custom()).append('|').append(entry.stationName()).append('|')
				.append(entry.layoutLabel()).append('|').append(entry.resultId()).append('|').append(entry.result().getCount());
			for (Slot s : entry.grid()) {
				key.append(';').append(s == null ? "-" : s.id() + ":" + s.count());
			}
			unique.putIfAbsent(key.toString(), entry);
		}
		return List.copyOf(unique.values());
	}

	/** Converts a CivilCraft {@link Recipe} into a 9-slot {@link Entry} with optional target-item highlighting. */
	static Entry fromCustom(Recipe recipe, @Nullable String highlightId) {
		List<@Nullable Slot> grid = new ArrayList<>(9);
		for (int i = 0; i < 9; i++) {
			grid.add(null);
		}
		boolean altar = recipe.station() == Station.ALTAR;
		if (recipe.isUpgrade() && recipe.base() != null) {
			String baseId = recipe.base();
			ItemStack baseStack = CustomItems.resolve(baseId, 1);
			grid.set(4, new Slot(baseStack, baseId, 1, baseId.equals(highlightId), 1, "Center Upgrade Slot"));
			List<Recipe.Ingredient> ring = recipe.ingredients();
			for (int i = 0; i < ring.size() && i < ALTAR_RING.length; i++) {
				Recipe.Ingredient ing = ring.get(i);
				ItemStack stack = CustomItems.resolve(ing.id(), Math.min(ing.count(), 99));
				grid.set(ALTAR_RING[i], new Slot(stack, ing.id(), ing.count(), ing.id().equals(highlightId), 1,
					"Altar Pedestal #" + (i + 1)));
			}
		} else {
			for (int y = 0; y < Recipe.SIZE; y++) {
				for (int x = 0; x < Recipe.SIZE; x++) {
					Recipe.Ingredient ing = recipe.displayCell(x, y);
					if (ing == null) {
						continue;
					}
					ItemStack stack = CustomItems.resolve(ing.id(), Math.min(ing.count(), 99));
					String role;
					if (altar) {
						role = "Altar Pedestal (any order)";
					} else if (recipe.isShaped()) {
						role = "Row " + (y + 1) + ", Col " + (x + 1);
					} else {
						role = "Any grid slot (Shapeless)";
					}
					grid.set(y * 3 + x, new Slot(stack, ing.id(), ing.count(), ing.id().equals(highlightId), 1, role));
				}
			}
		}

		ItemStack result = CustomItems.resolve(recipe.result(), recipe.resultCount());
		if (recipe.isUpgrade()) {
			ItemData.setUpgraded(result, true);
		}
		ItemStack stationIcon = new ItemStack(altar ? Items.ENCHANTING_TABLE : Items.CRAFTING_TABLE);
		String layoutLabel = recipe.isUpgrade() ? "Runic Altar Upgrade"
			: altar ? "Runic Altar Ritual"
			: recipe.isShaped() ? "Shaped Grid (mirrorable)" : "Shapeless Grid";
		String hint = recipe.isUpgrade()
			? "Place item in center of a Runic Altar; keeps reforges and enchants"
			: altar ? "Craft at a Runic Altar"
			: "Craft in /craft or any Crafting Table";
		return new Entry(true, Category.MODDED, recipe.station().displayName(), stationIcon, layoutLabel,
			Collections.unmodifiableList(grid), result, recipe.result(), recipe.gates(), recipe.isUpgrade(), hint);
	}

	private static VanillaIndex indexFor(RecipeManager manager, ContextMap ctx) {
		if (cachedManager == manager) {
			return cachedIndex;
		}
		synchronized (RecipeLookup.class) {
			if (cachedManager == manager) {
				return cachedIndex;
			}
			VanillaIndex built = buildVanillaIndex(manager.getRecipes(), ctx);
			cachedIndex = built;
			cachedManager = manager;
			return built;
		}
	}

	private static VanillaIndex buildVanillaIndex(Collection<RecipeHolder<?>> holders, ContextMap ctx) {
		VanillaIndex index = new VanillaIndex();
		for (RecipeHolder<?> holder : holders) {
			// CivilCraft grid recipes also emit recipe-book mirrors under civilcraft:*; skip them so custom recipes never double up.
			if (CivilCraft.MOD_ID.equals(holder.id().identifier().getNamespace())) {
				continue;
			}
			for (RecipeDisplay display : holder.value().display()) {
				VanillaRecipe converted = convertDisplay(display, ctx);
				if (converted != null) {
					index.add(converted);
				}
			}
		}
		return index;
	}

	private static @Nullable VanillaRecipe convertDisplay(RecipeDisplay display, ContextMap ctx) {
		ItemStack result = safeFirst(display.result(), ctx);
		if (result.isEmpty()) {
			return null;
		}
		String resultId = CustomItems.idOf(result);
		if (resultId == null) {
			return null;
		}
		ItemStack station = safeFirst(display.craftingStation(), ctx);
		if (station.isEmpty()) {
			station = new ItemStack(Items.CRAFTING_TABLE);
		}
		String stationName = station.getHoverName().getString();
		List<@Nullable VanillaSlot> grid = new ArrayList<>(9);
		for (int i = 0; i < 9; i++) {
			grid.add(null);
		}

		if (display instanceof ShapedCraftingRecipeDisplay shaped) {
			int w = Math.min(3, Math.max(1, shaped.width()));
			int h = Math.min(3, Math.max(1, shaped.height()));
			List<SlotDisplay> ings = shaped.ingredients();
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					int idx = y * shaped.width() + x;
					if (idx < ings.size()) {
						VanillaSlot vs = toVanillaSlot(ings.get(idx), ctx, "Row " + (y + 1) + ", Col " + (x + 1), true);
						if (vs != null) {
							grid.set(y * 3 + x, vs);
						}
					}
				}
			}
			return new VanillaRecipe(Category.CRAFTING, stationName, station, "Shaped Crafting (mirrorable)",
				grid, result, resultId, "Craft in a Crafting Table" + (w <= 2 && h <= 2 ? " or 2x2 inventory grid" : ""));
		}
		if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
			int pos = 0;
			for (SlotDisplay sd : shapeless.ingredients()) {
				if (pos >= 9) {
					break;
				}
				VanillaSlot vs = toVanillaSlot(sd, ctx, "Any grid slot (Shapeless)", true);
				if (vs != null) {
					grid.set(pos++, vs);
				}
			}
			if (pos == 0) {
				return null;
			}
			return new VanillaRecipe(Category.CRAFTING, stationName, station, "Shapeless Crafting",
				grid, result, resultId, "Place ingredients in any order" + (pos <= 4 ? " (fits 2x2 grid)" : ""));
		}
		if (display instanceof FurnaceRecipeDisplay furnace) {
			VanillaSlot input = toVanillaSlot(furnace.ingredient(), ctx, "Top Smelting Input", true);
			if (input == null) {
				return null;
			}
			grid.set(1, input);
			VanillaSlot fuel = toVanillaSlot(furnace.fuel(), ctx, "Fuel Slot (any fuel)", false);
			if (fuel != null) {
				grid.set(7, fuel);
			}
			double seconds = furnace.duration() / 20.0;
			String timeText = seconds == Math.rint(seconds) ? ((int) seconds) + "s" : String.format(Locale.ROOT, "%.1fs", seconds);
			String xpText = furnace.experience() > 0 ? String.format(Locale.ROOT, " | %.1f XP", furnace.experience()) : "";
			return new VanillaRecipe(Category.SMELTING, stationName, station, "Smelting (" + timeText + xpText + ")",
				grid, result, resultId, "Place in the top input slot of a " + stationName);
		}
		if (display instanceof StonecutterRecipeDisplay stonecutter) {
			VanillaSlot input = toVanillaSlot(stonecutter.input(), ctx, "Stonecutter Input Slot", true);
			if (input == null) {
				return null;
			}
			grid.set(4, input);
			return new VanillaRecipe(Category.STONECUTTER, stationName, station, "Stonecutting",
				grid, result, resultId, "Place in a Stonecutter and select this output");
		}
		if (display instanceof SmithingRecipeDisplay smithing) {
			VanillaSlot template = toVanillaSlot(smithing.template(), ctx, "Template Slot (Left)", true);
			VanillaSlot base = toVanillaSlot(smithing.base(), ctx, "Base Item Slot (Middle)", true);
			VanillaSlot addition = toVanillaSlot(smithing.addition(), ctx, "Addition Slot (Right)", true);
			if (template == null && base == null && addition == null) {
				return null;
			}
			grid.set(3, template);
			grid.set(4, base);
			grid.set(5, addition);
			return new VanillaRecipe(Category.SMITHING, stationName, station, "Smithing Table",
				grid, result, resultId, "Left: Template | Middle: Base | Right: Material");
		}
		return null;
	}

	private static @Nullable VanillaSlot toVanillaSlot(SlotDisplay display, ContextMap ctx, String role, boolean matchable) {
		List<ItemStack> raw = safeStacks(display, ctx);
		if (raw.isEmpty()) {
			return null;
		}
		List<ItemStack> options = new ArrayList<>();
		Set<String> ids = new HashSet<>();
		for (ItemStack stack : raw) {
			if (stack.isEmpty()) {
				continue;
			}
			String id = CustomItems.idOf(stack);
			if (id != null && ids.add(id)) {
				options.add(stack.copy());
			}
		}
		return options.isEmpty() ? null : new VanillaSlot(List.copyOf(options), Set.copyOf(ids), role, matchable);
	}

	private static List<ItemStack> safeStacks(SlotDisplay display, ContextMap ctx) {
		try {
			return display.resolveForStacks(ctx);
		} catch (RuntimeException e) {
			return List.of();
		}
	}

	private static ItemStack safeFirst(SlotDisplay display, ContextMap ctx) {
		try {
			return display.resolveForFirstStack(ctx);
		} catch (RuntimeException e) {
			return ItemStack.EMPTY;
		}
	}
}
