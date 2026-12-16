package com.civilcraft.items;

import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Moves one craft of a grid recipe out of the player's bag and into a fresh /craft grid, laid out the way the recipe shows. */
final class RecipeMover {
	private RecipeMover() {
	}

	/** Fills /craft from the bag, or says in the action bar what is missing and leaves everything where it was. */
	static void send(ServerPlayer player, Recipe recipe) {
		Recipe.@Nullable Ingredient[] layout = recipe.station() == Station.GRID && !recipe.isUpgrade()
			? TableCrafting.layoutForGrid(recipe, Recipe.SIZE, Recipe.SIZE) : null;
		if (layout == null) {
			Txt.actionBar(player, "&cThis recipe is not made on a crafting grid");
			return;
		}
		List<ItemStack> bag = player.getInventory().getNonEquipmentItems();
		ItemStack[] grid = place(layout, copyOf(bag));
		if (grid == null) {
			Txt.actionBar(player, missing(layout, bag));
			return;
		}
		grid = place(layout, bag);
		if (grid == null) {
			return;
		}
		player.getInventory().setChanged();
		player.inventoryMenu.broadcastChanges();
		CraftMenu.openFilled(player, grid);
		Txt.actionBar(player, "&aMoved the ingredients for " + TableCrafting.displayName(recipe.result()) + " into the grid");
	}

	/**
	 * Takes what each slot of the layout asks for out of {@code bag} and returns the stacks by slot, or null when the bag cannot
	 * pay for all of it, in which case the bag may be part spent: run it on a copy first. A slot is filled from stacks that are
	 * the same down to their components, so a reforged piece is never merged into a plain one.
	 */
	static ItemStack @Nullable [] place(Recipe.@Nullable Ingredient[] layout, List<ItemStack> bag) {
		ItemStack[] grid = new ItemStack[layout.length];
		for (int slot = 0; slot < layout.length; slot++) {
			grid[slot] = ItemStack.EMPTY;
			Recipe.Ingredient ingredient = layout[slot];
			if (ingredient == null) {
				continue;
			}
			ItemStack taken = takeOne(ingredient, bag);
			if (taken == null) {
				return null;
			}
			grid[slot] = taken;
		}
		return grid;
	}

	private static @Nullable ItemStack takeOne(Recipe.Ingredient ingredient, List<ItemStack> bag) {
		for (ItemStack candidate : bag) {
			if (candidate.isEmpty() || !ingredient.id().equals(CustomItems.recipeId(candidate))) {
				continue;
			}
			int have = 0;
			for (ItemStack stack : bag) {
				if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, candidate)) {
					have += stack.getCount();
				}
			}
			if (have < ingredient.count() || ingredient.count() > candidate.getMaxStackSize()) {
				continue;
			}
			ItemStack out = candidate.copyWithCount(ingredient.count());
			int left = ingredient.count();
			for (int i = 0; i < bag.size() && left > 0; i++) {
				ItemStack stack = bag.get(i);
				if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, out)) {
					int take = Math.min(left, stack.getCount());
					stack.shrink(take);
					left -= take;
					if (stack.isEmpty()) {
						bag.set(i, ItemStack.EMPTY);
					}
				}
			}
			return out;
		}
		return null;
	}

	/** The action bar line for a bag that cannot pay: every ingredient it is short of, with how many it lacks. */
	static String missing(Recipe.@Nullable Ingredient[] layout, List<ItemStack> bag) {
		Map<String, Integer> need = new LinkedHashMap<>();
		for (Recipe.Ingredient ingredient : layout) {
			if (ingredient != null) {
				need.merge(ingredient.id(), ingredient.count(), Integer::sum);
			}
		}
		Map<String, Integer> have = new LinkedHashMap<>();
		for (ItemStack stack : bag) {
			String id = CustomItems.recipeId(stack);
			if (id != null && !stack.isEmpty()) {
				have.merge(id, stack.getCount(), Integer::sum);
			}
		}
		List<String> shortOf = new ArrayList<>();
		for (Map.Entry<String, Integer> entry : need.entrySet()) {
			int lack = entry.getValue() - have.getOrDefault(entry.getKey(), 0);
			if (lack > 0) {
				shortOf.add("&f" + lack + "x " + TableCrafting.displayName(entry.getKey()));
			}
		}
		if (shortOf.isEmpty()) {
			return "&cThe ingredients in your bag differ in their data, so no one stack holds enough for a slot";
		}
		return "&cMissing " + joined(shortOf);
	}

	/** A, B and C, with no comma before the and. */
	static String joined(List<String> parts) {
		if (parts.size() == 1) {
			return parts.get(0);
		}
		return String.join("&c, ", parts.subList(0, parts.size() - 1)) + " &cand " + parts.get(parts.size() - 1);
	}

	private static List<ItemStack> copyOf(List<ItemStack> bag) {
		List<ItemStack> copy = new ArrayList<>(bag.size());
		for (ItemStack stack : bag) {
			copy.add(stack.copy());
		}
		return copy;
	}
}
