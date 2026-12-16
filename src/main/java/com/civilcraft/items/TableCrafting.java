package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.mixin.RecipeManagerAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import org.jspecify.annotations.Nullable;

/**
 * Grid recipes at the vanilla crafting table and in the inventory grid. Every one is also a plain vanilla recipe file
 * (data/civilcraft/recipe, written by RecipeBookFilesTest) so it shows in the recipe book, which every player has unlocked.
 * The table itself asks {@link Recipes} what the grid makes, so the amounts per slot and the gates count there as well,
 * and clicking a CivilCraft recipe in the recipe book places the real per-slot amounts instead of 1 per slot.
 */
public final class TableCrafting {
	/** What each slot of the grid gives up for the craft being taken, between the start and the end of the take. */
	private static final ThreadLocal<int @Nullable []> TAKING = new ThreadLocal<>();

	private TableCrafting() {
	}

	static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> syncRecipeBook(handler.player));
	}

	/** Nobody in survival carries one, so a recipe that asks for it is never lit as one the player can make. */
	private static final List<Ingredient> NEVER = List.of(Ingredient.of(Items.BARRIER));

	/**
	 * The recipe book entry of a CivilCraft recipe as the client should be told it. The client decides by itself which recipes
	 * to light as makeable, from the items the entry lists, and it only knows a custom item as the vanilla item it is drawn from:
	 * it would light a recipe that wants Raider Steel for anyone with plain iron. An entry with a custom ingredient is therefore
	 * told to need something no player has. It is never lit, a click on it still asks the server, and the server places the real
	 * ingredients when they are there. Recipes of vanilla ingredients only are left as they are.
	 */
	public static RecipeManager.ServerDisplayInfo honest(RecipeManager.ServerDisplayInfo info) {
		RecipeDisplayEntry entry = info.display();
		if (!info.parent().id().identifier().getNamespace().equals(CivilCraft.MOD_ID) || entry.craftingRequirements().isEmpty()) {
			return info;
		}
		boolean custom = entry.craftingRequirements().get().stream().anyMatch(ingredient -> ingredient.items()
			.anyMatch(item -> item.unwrapKey().map(key -> key.identifier().getNamespace().equals(CivilCraft.MOD_ID)).orElse(false)));
		if (!custom) {
			return info;
		}
		return new RecipeManager.ServerDisplayInfo(
			new RecipeDisplayEntry(entry.id(), entry.display(), entry.group(), entry.category(), Optional.of(NEVER)), info.parent());
	}

	/**
	 * Syncs the player's vanilla Recipe Book so ONLY CivilCraft recipes unlocked by their Research Tree appear.
	 * Called on join and immediately whenever a player unlocks or resets a Research Tree node.
	 */
	public static void syncRecipeBook(ServerPlayer player) {
		var server = player.level().getServer();
		if (server == null) {
			return;
		}
		List<RecipeHolder<?>> unlocked = new ArrayList<>();
		List<RecipeHolder<?>> locked = new ArrayList<>();
		for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
			if (!holder.id().identifier().getNamespace().equals(CivilCraft.MOD_ID)) {
				continue;
			}
			String path = holder.id().identifier().getPath();
			if (isBookRecipeUnlocked(player, path)) {
				unlocked.add(holder);
			} else {
				locked.add(holder);
			}
		}
		if (!locked.isEmpty()) {
			player.resetRecipes(locked);
		}
		if (!unlocked.isEmpty()) {
			player.awardRecipes(unlocked);
		}
	}

	private static boolean isBookRecipeUnlocked(ServerPlayer player, String recipePath) {
		List<Recipe> byId = Recipes.byResult(recipePath);
		if (byId.isEmpty() && recipePath.lastIndexOf('_') > 0) {
			String trimmed = recipePath.substring(0, recipePath.lastIndexOf('_'));
			byId = Recipes.byResult(trimmed);
		}
		if (byId.isEmpty()) {
			return true;
		}
		for (Recipe recipe : byId) {
			if (Gates.open(player, recipe)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Resolves crafting table and 2x2 inventory grid results cleanly without collisions:
	 * 1) Custom CivilCraft recipes that use custom ingredients or >1 count per slot take priority over vanilla.
	 * 2) Otherwise any matching non-CivilCraft vanilla recipe (e.g. iron helmet, copper pickaxe) is resolved so
	 *    shapeless recipe-book mirror files (like enchanted_iron) never block vanilla crafts when crafting manually.
	 */
	public static void fixResult(AbstractContainerMenu menu, ServerLevel level, ServerPlayer player, CraftingContainer craft, ResultContainer result) {
		ItemStack shown = result.getItem(0);
		CraftingInput input = craft.asCraftInput();
		Recipe.Match customMatch = match(player, craft);
		RecipeHolder<CraftingRecipe> vanillaHolder = findVanillaRecipe(level, input);

		ItemStack out = ItemStack.EMPTY;
		if (showsCustom(customMatch, vanillaHolder)) {
			out = CustomItems.resolve(customMatch.recipe().result(), customMatch.recipe().resultCount());
		} else if (vanillaHolder != null) {
			ItemStack assembled = vanillaHolder.value().assemble(input);
			if (assembled.isItemEnabled(level.enabledFeatures()) && result.setRecipeUsed(player, vanillaHolder)) {
				out = assembled;
			}
		} else if (TAKING.get() == null) {
			String hint = mismatchHint(player, craft);
			if (hint != null) {
				Txt.actionBar(player, hint);
			}
		}

		if (ItemStack.matches(out, shown)) {
			return;
		}
		result.setItem(0, out);
		menu.setRemoteSlot(0, out);
		player.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, out));
	}

	/** Finds the first matching non-CivilCraft vanilla crafting recipe for the given crafting input. */
	static @Nullable RecipeHolder<CraftingRecipe> findVanillaRecipe(ServerLevel level, CraftingInput input) {
		if (input.isEmpty()) {
			return null;
		}
		var map = ((RecipeManagerAccessor) level.getServer().getRecipeManager()).civilcraft$recipes();
		return map.getRecipesFor(RecipeType.CRAFTING, input, level)
			.filter(holder -> !CivilCraft.MOD_ID.equals(holder.id().identifier().getNamespace()))
			.findFirst()
			.orElse(null);
	}

	/** True if this custom recipe uses any custom ingredient or requires more than 1 item in any slot. */
	static boolean isDistinctCustom(Recipe.Match match) {
		for (Recipe.Ingredient ing : match.recipe().ingredients()) {
			if (ing.count() > 1 || !ing.id().startsWith("minecraft:")) {
				return true;
			}
		}
		return false;
	}

	/** Public mismatch hint helper for both Crafting Table and {@link CraftMenu}. */
	static @Nullable String mismatchHintForGrid(ServerPlayer player, ItemStack[] grid) {
		Recipe.Match matched = Recipes.matching(Station.GRID, grid);
		if (matched != null && !Gates.open(player, matched.recipe())) {
			String locked = firstLockedGate(player, matched.recipe());
			return locked == null ? null : "&c" + displayName(matched.recipe().result()) + " locked: &f" + locked;
		}
		ItemStack[] inflated = new ItemStack[grid.length];
		boolean anyNonEmpty = false;
		for (int i = 0; i < grid.length; i++) {
			if (grid[i].isEmpty()) {
				inflated[i] = ItemStack.EMPTY;
			} else {
				anyNonEmpty = true;
				inflated[i] = grid[i].copyWithCount(64);
			}
		}
		if (!anyNonEmpty) {
			return null;
		}
		Recipe.Match shapeOnly = Recipes.matching(Station.GRID, inflated);
		if (shapeOnly == null) {
			return null;
		}
		Recipe recipe = shapeOnly.recipe();
		for (int slot = 0; slot < shapeOnly.need().length; slot++) {
			int need = shapeOnly.need()[slot];
			if (need > 0 && grid[slot].getCount() < need) {
				return "&e" + displayName(recipe.result()) + " &7needs &f" + need + "x " + displayName(CustomItems.recipeId(grid[slot]))
					+ " &7in that slot (have &c" + grid[slot].getCount() + "&7)";
			}
		}
		return null;
	}

	/** Whether the result slot shows our recipe and not a vanilla one that fits the same grid. */
	private static boolean showsCustom(Recipe.@Nullable Match custom, @Nullable RecipeHolder<CraftingRecipe> vanilla) {
		return custom != null && (isDistinctCustom(custom) || vanilla == null);
	}

	/**
	 * Start of taking the result: remembers what each slot owes when it is one of ours. A shift click hands over the result
	 * stack first, so by now the stack passed in is empty: what is being made is read from the grid, as the result slot did.
	 */
	public static void startTake(ServerPlayer player, CraftingContainer craft) {
		TAKING.remove();
		Recipe.Match match = match(player, craft);
		if (match == null || !showsCustom(match, findVanillaRecipe(player.level(), craft.asCraftInput()))) {
			return;
		}
		int width = craft.getWidth();
		int[] need = new int[craft.getContainerSize()];
		for (int y = 0; y < craft.getHeight(); y++) {
			for (int x = 0; x < width; x++) {
				need[y * width + x] = match.need()[y * Recipe.SIZE + x];
			}
		}
		TAKING.set(need);
		Crafted.EVENT.invoker().crafted(player, CustomItems.itemId(match.recipe().result()), match.recipe().resultCount());
	}

	/** Our recipes leave nothing behind in the grid; vanilla would otherwise hand back what no vanilla recipe accounts for. */
	public static boolean leavesNothing() {
		return TAKING.get() != null;
	}

	/** End of taking the result: vanilla took one from each slot, so the rest of what each slot owes goes now. */
	public static void endTake(ServerPlayer player, CraftingContainer craft) {
		int[] need = TAKING.get();
		TAKING.remove();
		if (need == null) {
			return;
		}
		boolean shrunkExtra = false;
		for (int slot = 0; slot < need.length; slot++) {
			if (need[slot] > 1) {
				craft.removeItem(slot, need[slot] - 1);
				shrunkExtra = true;
			}
		}
		// Vanilla updated slot 0 after removing 1 per slot; re-evaluate now that the real per-slot amounts are gone.
		if (shrunkExtra) {
			player.containerMenu.slotsChanged(craft);
		}
	}

	/**
	 * Places a CivilCraft recipe from the vanilla recipe book using the real per-slot item counts.
	 * Normal click places 1 craft (or +1 if the same recipe is already in the grid); shift-click places max crafts.
	 * Returns null only if the id is not a known CivilCraft grid recipe.
	 */
	public static RecipeBookMenu.@Nullable PostPlaceAction placeFromBook(AbstractCraftingMenu menu, CraftingContainer craft,
		boolean useMaxItems, boolean isCreative, RecipeHolder<?> holder, ServerLevel level, Inventory inventory) {
		Recipe recipe = findBookRecipe(holder.id().identifier().getPath());
		if (recipe == null) {
			return null;
		}
		ServerPlayer player = inventory.player instanceof ServerPlayer sp ? sp : null;
		int width = menu.getGridWidth();
		int height = menu.getGridHeight();
		Recipe.@Nullable Ingredient[] layout = layoutForGrid(recipe, width, height);
		if (layout == null) {
			if (player != null) {
				Txt.actionBar(player, "&eUse a Crafting Table or /craft for this 3x3 recipe");
			}
			return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE;
		}

		// Compute how many crafts of this exact recipe are already sitting in the grid (so repeated clicks add +1 craft).
		int existingCrafts = 0;
		Recipe.Match existing = Recipes.matching(Station.GRID, to3x3(craft));
		if (existing != null && existing.recipe() == recipe) {
			existingCrafts = existing.maxCrafts(to3x3(craft));
		}

		// Count total items available across inventory (0..35) and current crafting grid.
		Map<String, Integer> available = new LinkedHashMap<>();
		for (int i = 0; i < 36; i++) {
			countInto(available, inventory.getItem(i));
		}
		for (int i = 0; i < craft.getContainerSize(); i++) {
			countInto(available, craft.getItem(i));
		}

		int maxCrafts = maxCraftsFrom(layout, available);
		if (maxCrafts < 1) {
			List<ItemStack> returned = clearGridToInventory(craft, inventory);
			for (ItemStack extra : returned) {
				if (!extra.isEmpty()) {
					inventory.placeItemBackInInventory(extra, Prediction.SERVER_ONLY);
				}
			}
			inventory.setChanged();
			if (player != null) {
				Txt.actionBar(player, missingMessage(recipe, available));
			}
			return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE;
		}

		int desiredCrafts = useMaxItems ? maxCrafts : Math.min(maxCrafts, existingCrafts + 1);
		List<ItemStack> leftovers = clearGridToInventory(craft, inventory);
		for (int slot = 0; slot < layout.length; slot++) {
			Recipe.Ingredient ing = layout[slot];
			if (ing == null) {
				continue;
			}
			int want = ing.count() * desiredCrafts;
			ItemStack placed = takeFrom(ing.id(), want, leftovers, inventory);
			craft.setItem(slot, placed);
		}
		for (ItemStack extra : leftovers) {
			if (!extra.isEmpty()) {
				inventory.placeItemBackInInventory(extra, Prediction.SERVER_ONLY);
			}
		}
		inventory.setChanged();

		if (player != null && !Gates.open(player, recipe)) {
			String locked = firstLockedGate(player, recipe);
			if (locked != null) {
				Txt.actionBar(player, "&c" + displayName(recipe.result()) + " locked: &f" + locked);
			}
		}
		return RecipeBookMenu.PostPlaceAction.NOTHING;
	}

	/** Whether this vanilla recipe-book holder corresponds to a registered CivilCraft grid recipe. */
	public static boolean hasBookRecipe(RecipeHolder<?> holder) {
		return findBookRecipe(holder.id().identifier().getPath()) != null;
	}

	/** Matches the filename convention emitted by {@code RecipeBookFilesTest} ({@code id}, {@code id_2}, ...). */
	static @Nullable Recipe findBookRecipe(String bookPath) {
		Map<String, Integer> seen = new LinkedHashMap<>();
		for (Recipe recipe : Recipes.all()) {
			if (recipe.station() != Station.GRID || recipe.isUpgrade() || EnchantBooks.isKey(recipe.result())) {
				continue;
			}
			int idx = seen.merge(recipe.result(), 1, Integer::sum);
			String expected = recipe.result() + (idx > 1 ? "_" + idx : "");
			if (expected.equals(bookPath)) {
				return recipe;
			}
		}
		return null;
	}

	/** Lays out a grid recipe into a {@code width x height} array, or returns null if it does not fit. */
	static Recipe.@Nullable Ingredient @Nullable [] layoutForGrid(Recipe recipe, int width, int height) {
		Recipe.@Nullable Ingredient[] out = new Recipe.Ingredient[width * height];
		if (!recipe.isShaped()) {
			List<Recipe.Ingredient> list = recipe.ingredients();
			if (list.size() > out.length) {
				return null;
			}
			for (int i = 0; i < list.size(); i++) {
				out[i] = list.get(i);
			}
			return out;
		}
		for (int y = 0; y < Recipe.SIZE; y++) {
			for (int x = 0; x < Recipe.SIZE; x++) {
				Recipe.Ingredient ing = recipe.displayCell(x, y);
				if (ing == null) {
					continue;
				}
				if (x >= width || y >= height) {
					return null;
				}
				out[y * width + x] = ing;
			}
		}
		return out;
	}

	/** Maximum crafts possible given per-slot needs, available stock and vanilla max stack sizes. */
	static int maxCraftsFrom(Recipe.@Nullable Ingredient[] layout, Map<String, Integer> available) {
		Map<String, Integer> totalNeed = new LinkedHashMap<>();
		int capByStack = Integer.MAX_VALUE;
		for (Recipe.Ingredient ing : layout) {
			if (ing == null) {
				continue;
			}
			totalNeed.merge(ing.id(), ing.count(), Integer::sum);
			int maxStack = Math.max(1, CustomItems.resolve(ing.id(), 1).getMaxStackSize());
			capByStack = Math.min(capByStack, maxStack / ing.count());
		}
		if (totalNeed.isEmpty() || capByStack < 1) {
			return 0;
		}
		int crafts = capByStack;
		for (Map.Entry<String, Integer> entry : totalNeed.entrySet()) {
			int have = available.getOrDefault(entry.getKey(), 0);
			crafts = Math.min(crafts, have / entry.getValue());
		}
		return Math.max(0, crafts);
	}

	private static List<ItemStack> clearGridToInventory(CraftingContainer craft, Inventory inventory) {
		List<ItemStack> leftovers = new ArrayList<>();
		for (int i = 0; i < craft.getContainerSize(); i++) {
			ItemStack stack = craft.removeItemNoUpdate(i);
			if (stack.isEmpty()) {
				continue;
			}
			inventory.add(stack);
			if (!stack.isEmpty()) {
				leftovers.add(stack);
			}
		}
		return leftovers;
	}

	private static ItemStack takeFrom(String id, int want, List<ItemStack> leftovers, Inventory inventory) {
		ItemStack built = ItemStack.EMPTY;
		int remaining = want;
		for (int i = 0; i < leftovers.size() && remaining > 0; i++) {
			ItemStack stack = leftovers.get(i);
			if (!stack.isEmpty() && id.equals(CustomItems.recipeId(stack))) {
				int take = Math.min(remaining, stack.getCount());
				if (built.isEmpty()) {
					built = stack.copyWithCount(take);
				} else {
					built.grow(take);
				}
				stack.shrink(take);
				remaining -= take;
			}
		}
		for (int i = 0; i < 36 && remaining > 0; i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.isEmpty() && id.equals(CustomItems.recipeId(stack))) {
				int take = Math.min(remaining, stack.getCount());
				if (built.isEmpty()) {
					built = stack.copyWithCount(take);
				} else {
					built.grow(take);
				}
				stack.shrink(take);
				remaining -= take;
			}
		}
		return built;
	}

	private static void countInto(Map<String, Integer> totals, ItemStack stack) {
		String id = CustomItems.recipeId(stack);
		if (id != null) {
			totals.merge(id, stack.getCount(), Integer::sum);
		}
	}

	private static String missingMessage(Recipe recipe, Map<String, Integer> available) {
		Map<String, Integer> totalNeed = new LinkedHashMap<>();
		Map<String, Integer> perSlot = new LinkedHashMap<>();
		for (Recipe.Ingredient ing : recipe.ingredients()) {
			totalNeed.merge(ing.id(), ing.count(), Integer::sum);
			perSlot.merge(ing.id(), ing.count(), Math::max);
		}
		for (Map.Entry<String, Integer> entry : totalNeed.entrySet()) {
			int have = available.getOrDefault(entry.getKey(), 0);
			if (have < entry.getValue()) {
				int slotNeed = perSlot.getOrDefault(entry.getKey(), entry.getValue());
				String slotNote = slotNeed > 1 ? " &8(" + slotNeed + "/slot)" : "";
				return "&e" + displayName(recipe.result()) + " &7needs &f" + entry.getValue() + "x " + displayName(entry.getKey())
					+ slotNote + " &7(have &c" + have + "&7)";
			}
		}
		return "&cNot enough ingredients for " + displayName(recipe.result());
	}

	private static @Nullable String mismatchHint(ServerPlayer player, CraftingContainer craft) {
		return mismatchHintForGrid(player, to3x3(craft));
	}

	private static @Nullable String firstLockedGate(ServerPlayer player, Recipe recipe) {
		return Gates.firstFailure(player, recipe);
	}

	static String displayName(@Nullable String id) {
		if (id == null) {
			return "item";
		}
		if (EnchantBooks.isKey(id)) {
			return EnchantBooks.title(id);
		}
		CustomItem custom = CustomItems.find(id);
		return custom != null ? custom.name() : CustomItems.resolve(id, 1).getHoverName().getString();
	}

	private static ItemStack[] to3x3(CraftingContainer craft) {
		ItemStack[] grid = new ItemStack[Recipe.SIZE * Recipe.SIZE];
		Arrays.fill(grid, ItemStack.EMPTY);
		int width = craft.getWidth();
		for (int y = 0; y < craft.getHeight() && y < Recipe.SIZE; y++) {
			for (int x = 0; x < width && x < Recipe.SIZE; x++) {
				grid[y * Recipe.SIZE + x] = craft.getItem(y * width + x);
			}
		}
		return grid;
	}

	private static Recipe.@Nullable Match match(ServerPlayer player, CraftingContainer craft) {
		return Recipes.matchingFor(Station.GRID, to3x3(craft), recipe -> Gates.open(player, recipe));
	}
}
