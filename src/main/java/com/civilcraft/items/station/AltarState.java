package com.civilcraft.items.station;

import com.civilcraft.core.data.Json;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What one Runic Altar holds: who is crafting, the recipe, the centre item, the eight pedestals and, once the ritual
 * is done, the result. All of it is saved with the station, so an item in progress is never only in memory.
 * Plain data and arithmetic: the altar block does the clicking, the displays and the ritual.
 */
public final class AltarState {
	public static final int PEDESTALS = 8;

	public enum Add {
		PLACED, NOT_NEEDED, TOO_FEW
	}

	private static final class Saved {
		String owner;
		String recipe;
		String centre = "";
		List<String> pedestals = new ArrayList<>();
		String result = "";
		long touched;
	}

	private @Nullable UUID owner;
	private @Nullable String recipeKey;
	private ItemStack centre = ItemStack.EMPTY;
	private final ItemStack[] pedestals = new ItemStack[PEDESTALS];
	private ItemStack result = ItemStack.EMPTY;
	private long touched;

	public AltarState() {
		Arrays.fill(pedestals, ItemStack.EMPTY);
	}

	public static AltarState fromJson(@Nullable String json) {
		AltarState state = new AltarState();
		if (json == null || json.isEmpty()) {
			return state;
		}
		Saved saved = Json.GSON.fromJson(json, Saved.class);
		state.owner = saved.owner == null ? null : UUID.fromString(saved.owner);
		state.recipeKey = saved.recipe;
		state.centre = StationItems.decode(saved.centre);
		for (int i = 0; i < PEDESTALS && i < saved.pedestals.size(); i++) {
			state.pedestals[i] = StationItems.decode(saved.pedestals.get(i));
		}
		state.result = StationItems.decode(saved.result);
		state.touched = saved.touched;
		return state;
	}

	public String toJson() {
		Saved saved = new Saved();
		saved.owner = owner == null ? null : owner.toString();
		saved.recipe = recipeKey;
		saved.centre = StationItems.encode(centre);
		for (ItemStack stack : pedestals) {
			saved.pedestals.add(StationItems.encode(stack));
		}
		saved.result = StationItems.encode(result);
		saved.touched = touched;
		return Json.GSON.toJson(saved);
	}

	/** The altar recipes the held stack can start: upgrades of that item, and recipes that list it as an ingredient it holds enough of. */
	public static List<Recipe> candidates(ItemStack held) {
		String id = CustomItems.idOf(held);
		List<Recipe> found = new ArrayList<>();
		if (id == null) {
			return found;
		}
		CustomItem item = CustomItems.of(held);
		for (Recipe recipe : Recipes.all()) {
			if (recipe.station() != Station.ALTAR) {
				continue;
			}
			if (recipe.isUpgrade()) {
				if (id.equals(recipe.base()) && item != null && item.hasUpgrade() && !item.isUpgraded(held)) {
					found.add(recipe);
				}
			} else if (recipe.ingredients().stream().anyMatch(in -> in.id().equals(id) && held.getCount() >= in.count())) {
				found.add(recipe);
			}
		}
		return found;
	}

	/** A stable name for a recipe, so a saved altar finds it again after a restart. */
	public static String keyOf(Recipe recipe) {
		int n = 0;
		for (Recipe other : Recipes.all()) {
			if (other == recipe) {
				break;
			}
			if (sameFamily(other, recipe)) {
				n++;
			}
		}
		return recipe.result() + (recipe.isUpgrade() ? "^" : "#") + n;
	}

	public static @Nullable Recipe recipeOf(@Nullable String key) {
		if (key == null) {
			return null;
		}
		for (Recipe recipe : Recipes.all()) {
			if (recipe.station() == Station.ALTAR && keyOf(recipe).equals(key)) {
				return recipe;
			}
		}
		return null;
	}

	private static boolean sameFamily(Recipe a, Recipe b) {
		return a.station() == Station.ALTAR && b.station() == Station.ALTAR && a.isUpgrade() == b.isUpgrade() && a.result().equals(b.result());
	}

	public @Nullable UUID owner() {
		return owner;
	}

	public boolean idle() {
		return owner == null;
	}

	public boolean hasResult() {
		return !result.isEmpty();
	}

	public ItemStack centre() {
		return centre;
	}

	public ItemStack pedestal(int index) {
		return pedestals[index];
	}

	public ItemStack result() {
		return result;
	}

	public long touched() {
		return touched;
	}

	public @Nullable Recipe recipe() {
		return recipeOf(recipeKey);
	}

	/** Starts a craft: takes the base item (one) or the first ingredient (exactly what the recipe asks for) out of the held stack. */
	public boolean begin(UUID by, Recipe recipe, ItemStack held, long now) {
		if (!idle() || !candidates(held).contains(recipe)) {
			return false;
		}
		int take = recipe.isUpgrade() ? 1 : slotFor(recipe.ingredients(), CustomItems.idOf(held), held.getCount()).count();
		owner = by;
		recipeKey = keyOf(recipe);
		centre = held.split(take);
		touched = now;
		return true;
	}

	/** Puts an ingredient the recipe still needs on a pedestal, taking exactly the needed count out of the held stack. */
	public Add add(ItemStack held, long now) {
		Recipe recipe = recipe();
		String id = CustomItems.idOf(held);
		if (recipe == null || id == null || hasResult()) {
			return Add.NOT_NEEDED;
		}
		List<Recipe.Ingredient> open = remaining();
		if (open.stream().noneMatch(in -> in.id().equals(id))) {
			return Add.NOT_NEEDED;
		}
		Recipe.Ingredient slot = slotFor(open, id, held.getCount());
		if (slot == null) {
			return Add.TOO_FEW;
		}
		for (int i = 0; i < PEDESTALS; i++) {
			if (pedestals[i].isEmpty()) {
				pedestals[i] = held.split(slot.count());
				touched = now;
				return Add.PLACED;
			}
		}
		return Add.NOT_NEEDED;
	}

	/** The most demanding open slot of this item that the held count can pay, or null. */
	private static Recipe.@Nullable Ingredient slotFor(List<Recipe.Ingredient> open, @Nullable String id, int have) {
		Recipe.Ingredient best = null;
		for (Recipe.Ingredient in : open) {
			if (in.id().equals(id) && in.count() <= have && (best == null || in.count() > best.count())) {
				best = in;
			}
		}
		return best;
	}

	/** The smallest count of the item still missing, for the "need 32" message when the held stack is too small. */
	public int shortBy(ItemStack held) {
		String id = CustomItems.idOf(held);
		return remaining().stream().filter(in -> in.id().equals(id)).mapToInt(Recipe.Ingredient::count).min().orElse(0);
	}

	/** What the recipe still needs: its ingredients minus the stacks already placed. */
	public List<Recipe.Ingredient> remaining() {
		Recipe recipe = recipe();
		if (recipe == null) {
			return List.of();
		}
		List<Recipe.Ingredient> open = new ArrayList<>(recipe.ingredients());
		if (!recipe.isUpgrade()) {
			settle(open, centre);
		}
		for (ItemStack stack : pedestals) {
			settle(open, stack);
		}
		return open;
	}

	private static void settle(List<Recipe.Ingredient> open, ItemStack placed) {
		String id = CustomItems.idOf(placed);
		for (int i = 0; i < open.size(); i++) {
			Recipe.Ingredient in = open.get(i);
			if (in.id().equals(id) && in.count() == placed.getCount()) {
				open.remove(i);
				return;
			}
		}
	}

	/** Everything is in place and the ritual has not run yet. */
	public boolean ready() {
		return owner != null && !hasResult() && recipe() != null && remaining().isEmpty();
	}

	/** Consumes the ingredients and makes the result. An upgrade keeps the item itself: reforge, enchants, counters, only the flag changes. */
	public void finish(long now) {
		Recipe recipe = recipe();
		if (!ready() || recipe == null) {
			throw new IllegalStateException("The altar is not ready");
		}
		if (recipe.isUpgrade()) {
			result = centre;
			ItemData.setUpgraded(result, true);
		} else {
			ItemStack made = CustomItems.resolve(recipe.result(), recipe.resultCount());
			result = made.copyWithCount(Math.min(recipe.resultCount(), made.getMaxStackSize()));
		}
		centre = ItemStack.EMPTY;
		Arrays.fill(pedestals, ItemStack.EMPTY);
		touched = now;
	}

	/** Hands out the result and leaves the altar empty. */
	public ItemStack takeResult() {
		ItemStack out = result;
		reset();
		return out;
	}

	/** Everything the altar holds, for the pedestal displays and the ritual. */
	public List<ItemStack> contents() {
		List<ItemStack> all = new ArrayList<>();
		for (ItemStack stack : allHeld()) {
			all.add(stack.copy());
		}
		return all;
	}

	/** Empties the altar and returns what it held (the unfinished craft, or the result). */
	public List<ItemStack> cancel() {
		List<ItemStack> back = allHeld();
		reset();
		return back;
	}

	private List<ItemStack> allHeld() {
		List<ItemStack> all = new ArrayList<>();
		for (ItemStack stack : new ItemStack[] {centre, result}) {
			if (!stack.isEmpty()) {
				all.add(stack);
			}
		}
		for (ItemStack stack : pedestals) {
			if (!stack.isEmpty()) {
				all.add(stack);
			}
		}
		return all;
	}

	private void reset() {
		owner = null;
		recipeKey = null;
		centre = ItemStack.EMPTY;
		result = ItemStack.EMPTY;
		Arrays.fill(pedestals, ItemStack.EMPTY);
	}
}
