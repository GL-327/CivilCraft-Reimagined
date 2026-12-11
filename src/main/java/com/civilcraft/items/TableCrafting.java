package com.civilcraft.items;

import com.civilcraft.CivilCraft;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/**
 * Grid recipes at the vanilla crafting table and in the inventory grid. Every one is also a plain vanilla recipe file
 * (data/civilcraft/recipe, written by RecipeBookFilesTest) so it shows in the recipe book, which every player has unlocked.
 * The table itself asks {@link Recipes} what the grid makes, so the amounts per slot and the gates count there as well.
 */
public final class TableCrafting {
	/** What each slot of the grid gives up for the craft being taken, between the start and the end of the take. */
	private static final ThreadLocal<int @Nullable []> TAKING = new ThreadLocal<>();

	private TableCrafting() {
	}

	static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			List<RecipeHolder<?>> ours = new ArrayList<>();
			for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
				if (holder.id().identifier().getNamespace().equals(CivilCraft.MOD_ID)) {
					ours.add(holder);
				}
			}
			handler.player.awardRecipes(ours);
		});
	}

	/** After vanilla picked a result: a vanilla craft stays, anything else is what our own recipes make of the grid. */
	public static void fixResult(AbstractContainerMenu menu, ServerPlayer player, CraftingContainer craft, ResultContainer result) {
		ItemStack shown = result.getItem(0);
		if (!shown.isEmpty() && CustomItems.of(shown) == null) {
			return;
		}
		Recipe.Match match = match(player, craft);
		ItemStack out = match == null ? ItemStack.EMPTY : CustomItems.resolve(match.recipe().result(), match.recipe().resultCount());
		if (ItemStack.matches(out, shown)) {
			return;
		}
		result.setItem(0, out);
		menu.setRemoteSlot(0, out);
		player.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, out));
	}

	/** Start of taking the result: remembers what each slot owes when it is one of ours. */
	public static void startTake(ServerPlayer player, CraftingContainer craft, ItemStack taken) {
		TAKING.remove();
		if (CustomItems.of(taken) == null) {
			return;
		}
		Recipe.Match match = match(player, craft);
		if (match == null) {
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
		Crafted.EVENT.invoker().crafted(player, match.recipe().result(), match.recipe().resultCount());
	}

	/** Our recipes leave nothing behind in the grid; vanilla would otherwise hand back what no vanilla recipe accounts for. */
	public static boolean leavesNothing() {
		return TAKING.get() != null;
	}

	/** End of taking the result: vanilla took one from each slot, so the rest of what each slot owes goes now. */
	public static void endTake(CraftingContainer craft) {
		int[] need = TAKING.get();
		TAKING.remove();
		if (need == null) {
			return;
		}
		for (int slot = 0; slot < need.length; slot++) {
			if (need[slot] > 1) {
				craft.removeItem(slot, need[slot] - 1);
			}
		}
	}

	private static Recipe.@Nullable Match match(ServerPlayer player, CraftingContainer craft) {
		ItemStack[] grid = new ItemStack[Recipe.SIZE * Recipe.SIZE];
		Arrays.fill(grid, ItemStack.EMPTY);
		for (int y = 0; y < craft.getHeight(); y++) {
			for (int x = 0; x < craft.getWidth(); x++) {
				grid[y * Recipe.SIZE + x] = craft.getItem(y * craft.getWidth() + x);
			}
		}
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		return match != null && Gates.open(player, match.recipe()) ? match : null;
	}
}
