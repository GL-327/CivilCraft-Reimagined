package com.civilcraft.items;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.Panel;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import java.util.ArrayList;
import java.util.List;
import com.civilcraft.vfx.Sfx;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/**
 * The portable 3x3 crafting grid ({@code /craft} and Workbench). Supports both CivilCraft custom recipes
 * and base-game vanilla crafting recipes, syncing inventory and cursor state cleanly after every craft.
 */
final class CraftMenu extends Menu {
	private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
	private static final int ARROW = 23;
	private static final int RESULT = 25;

	private boolean updating;
	private final SimpleContainer grid = new SimpleContainer(9) {
		@Override
		public void setChanged() {
			super.setChanged();
			if (!updating) {
				updateResult();
			}
		}
	};

	private CraftMenu(ServerPlayer player) {
		super(player, "&8Crafting Grid", 5);
	}

	static void open(ServerPlayer player) {
		new CraftMenu(player).open();
	}

	/** Opens with the grid already holding {@code stacks}, nine of them in grid order. */
	static void openFilled(ServerPlayer player, ItemStack[] stacks) {
		CraftMenu menu = new CraftMenu(player);
		menu.updating = true;
		for (int i = 0; i < GRID.length && i < stacks.length; i++) {
			menu.grid.setItem(i, stacks[i]);
		}
		menu.updating = false;
		menu.open();
	}

	/** A panel of its own, where the grid is the only block of slots in the middle. */
	@Override
	protected char panel() {
		return Panel.CRAFT;
	}

	@Override
	protected void draw() {
		set(1, Icon.of(Items.BEACON).name("&bResearch Tree").lore("&7Unlock new recipes & branches (/research)"),
			() -> com.civilcraft.research.ResearchMenu.open(player));
		set(3, Icon.of(Items.EMERALD).name("&aCraftable Now").lore("&7Recipes you have materials for right now"), () -> ItemBrowser.openCraftable(player));
		set(5, Icon.of(Items.KNOWLEDGE_BOOK).name("&eRecipes").lore("&7Browse everything you can craft"), () -> ItemBrowser.open(player, true, null));
		button(7, Icon.gui("search").name("&bCheck Recipe (/cr)").lore("&7Click any item in your bag to see recipes"), () -> CheckRecipeMenu.open(player));
		button(34, Icon.of(Items.CRAFTING_TABLE).name("&6Game Crafting Screen").lore("&7Opens the ordinary 3x3 crafting screen", "&7of the game. No crafting table needed.",
			"&7Anything in this grid comes back to you.", "", "&eClick to switch"), this::openGameScreen);
		for (int i = 0; i < GRID.length; i++) {
			setSlot(GRID[i], new Slot(grid, i, 0, 0, Slot.Section.CONTAINER));
		}
		updateResult();
		fill(9, 35, Icon.blank());
	}

	/** The game's own crafting screen, with no block behind it, so it stays open wherever the player stands. */
	private void openGameScreen() {
		player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new CraftingMenu(id, inventory, ContainerLevelAccess.NULL),
			Component.translatable("container.crafting")));
	}

	/** Always return true for GUI button slots so SGUI immediately broadcasts slot/cursor/inventory changes. */
	@Override
	public boolean onClick(int slotIndex, ClickType type, ContainerInput action, @Nullable GuiElement element) {
		if (slotIndex >= 0 && slotIndex < getSize() && getCustomSlot(slotIndex) == null) {
			return true;
		}
		return super.onClick(slotIndex, type, action, element);
	}

	private ItemStack[] stacks() {
		ItemStack[] stacks = new ItemStack[GRID.length];
		for (int i = 0; i < stacks.length; i++) {
			stacks[i] = grid.getItem(i);
		}
		return stacks;
	}

	private CraftingInput asCraftingInput(ItemStack[] stacks) {
		List<ItemStack> items = new ArrayList<>(9);
		for (int i = 0; i < 9; i++) {
			items.add(stacks[i]);
		}
		return CraftingInput.of(3, 3, items);
	}

	private void updateResult() {
		ItemStack[] stacks = stacks();
		Recipe.Match customMatch = Recipes.matchingFor(Station.GRID, stacks, r -> Gates.open(player, r));
		CraftingInput input = asCraftingInput(stacks);
		RecipeHolder<CraftingRecipe> vanillaHolder = TableCrafting.findVanillaRecipe(player.level(), input);

		if (customMatch != null && (TableCrafting.isDistinctCustom(customMatch) || vanillaHolder == null)) {
			drawCustomResult(customMatch, stacks);
			return;
		}
		if (vanillaHolder != null) {
			ItemStack assembled = vanillaHolder.value().assemble(input);
			if (!assembled.isEmpty() && assembled.isItemEnabled(player.level().enabledFeatures())) {
				drawVanillaResult(vanillaHolder, assembled, stacks);
				return;
			}
		}
		Recipe.Match lockedMatch = Recipes.matching(Station.GRID, stacks);
		if (lockedMatch != null) {
			drawCustomResult(lockedMatch, stacks);
			return;
		}

		String hint = TableCrafting.mismatchHintForGrid(player, stacks);
		if (hint != null) {
			set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.yellow()).name("&eAlmost there"));
			set(RESULT, Icon.of(Items.STAINED_GLASS_PANE.yellow()).name("&eIncomplete Recipe").lore(hint));
		} else {
			set(ARROW, Icon.blank());
			set(RESULT, Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&7No recipe").lore("&8Place ingredients in the grid"));
		}
	}

	private void drawCustomResult(Recipe.Match match, ItemStack[] stacks) {
		Recipe recipe = match.recipe();
		ItemStack result = CustomItems.resolve(recipe.result(), recipe.resultCount());
		String failure = Gates.firstFailure(player, recipe);
		if (failure != null) {
			List<String> locked = new ArrayList<>(Gates.requirementLines(player, recipe));
			locked.add("");
			locked.add("&eClick to open Research Tree!");
			set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.red()).name("&cLocked"));
			set(RESULT, Icon.of(result).lore(locked), () -> Gates.openResearchFor(player, recipe));
			return;
		}
		int crafts = match.maxCrafts(stacks);
		set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.lime()).name("&aReady"));
		set(RESULT, Icon.of(result).lore("&eClick to craft", "&eShift-click to craft " + Txt.num(crafts * recipe.resultCount()) + " in all"), this::craftCustom);
	}

	private void drawVanillaResult(RecipeHolder<CraftingRecipe> holder, ItemStack assembled, ItemStack[] stacks) {
		int maxCrafts = maxVanillaCrafts(stacks);
		set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.lime()).name("&aReady &7(Vanilla)"));
		set(RESULT, Icon.of(assembled).lore("&eClick to craft", "&eShift-click to craft " + Txt.num(maxCrafts * assembled.getCount()) + " in all"),
			click -> craftVanilla(click, holder));
	}

	private void craftCustom(ClickType click) {
		if (click.isDragging || (!click.isLeft && !click.isRight && click != ClickType.MOUSE_DOUBLE_CLICK)) {
			return;
		}
		ItemStack[] stacks = stacks();
		Recipe.Match match = Recipes.matchingFor(Station.GRID, stacks, r -> Gates.open(player, r));
		if (match == null) {
			return;
		}
		Recipe recipe = match.recipe();
		ItemStack template = CustomItems.resolve(recipe.result(), 1);
		int crafts = Crafting.crafts(match, stacks, click.shift, roomFor(template));
		if (crafts < 1) {
			Txt.actionBar(player, "&cNo room in your inventory");
			syncAfterCraft();
			return;
		}
		List<ItemStack> outputs = Crafting.craft(match, stacks, crafts);
		updating = true;
		try {
			for (int i = 0; i < stacks.length; i++) {
				grid.setItem(i, stacks[i].isEmpty() ? ItemStack.EMPTY : stacks[i]);
			}
		} finally {
			updating = false;
		}
		int totalMade = 0;
		for (ItemStack made : outputs) {
			totalMade += made.getCount();
			giveOutput(made);
		}
		Crafted.EVENT.invoker().crafted(player, CustomItems.itemId(recipe.result()), totalMade);
		Sfx.playTo(player, SoundEvents.UI_STONECUTTER_TAKE_RESULT, 0.6F, 1.0F);
		Txt.actionBar(player, "&aCrafted " + totalMade + "x " + template.getHoverName().getString());
		updateResult();
		syncAfterCraft();
	}

	private void craftVanilla(ClickType click, RecipeHolder<CraftingRecipe> expected) {
		if (click.isDragging || (!click.isLeft && !click.isRight && click != ClickType.MOUSE_DOUBLE_CLICK)) {
			return;
		}
		ItemStack[] stacks = stacks();
		CraftingInput input = asCraftingInput(stacks);
		RecipeHolder<CraftingRecipe> holder = TableCrafting.findVanillaRecipe(player.level(), input);
		if (holder == null || holder != expected) {
			updateResult();
			syncAfterCraft();
			return;
		}
		CraftingRecipe recipe = holder.value();
		ItemStack sample = recipe.assemble(input);
		if (sample.isEmpty()) {
			return;
		}
		int room = roomFor(sample);
		int maxByRoom = room / Math.max(1, sample.getCount());
		int maxCrafts = Math.min(maxVanillaCrafts(stacks), maxByRoom);
		int crafts = click.shift ? maxCrafts : Math.min(1, maxCrafts);
		if (crafts < 1) {
			Txt.actionBar(player, "&cNo room in your inventory");
			syncAfterCraft();
			return;
		}
		int totalMade = 0;
		updating = true;
		try {
			for (int c = 0; c < crafts; c++) {
				ItemStack[] cur = stacks();
				CraftingInput curInput = asCraftingInput(cur);
				if (!recipe.matches(curInput, player.level())) {
					break;
				}
				ItemStack made = recipe.assemble(curInput);
				if (made.isEmpty()) {
					break;
				}
				NonNullList<ItemStack> remaining = recipe.getRemainingItems(curInput);
				for (int i = 0; i < 9; i++) {
					ItemStack slotStack = cur[i];
					ItemStack rem = i < remaining.size() ? remaining.get(i) : ItemStack.EMPTY;
					if (!slotStack.isEmpty()) {
						slotStack.shrink(1);
						if (slotStack.isEmpty()) {
							grid.setItem(i, rem.isEmpty() ? ItemStack.EMPTY : rem.copy());
						} else {
							grid.setItem(i, slotStack);
							if (!rem.isEmpty()) {
								giveOutput(rem.copy());
							}
						}
					} else if (!rem.isEmpty()) {
						grid.setItem(i, rem.copy());
					}
				}
				totalMade += made.getCount();
				giveOutput(made);
			}
		} finally {
			updating = false;
		}
		if (totalMade > 0) {
			String craftedId = CustomItems.idOf(sample);
			if (craftedId != null) {
				Crafted.EVENT.invoker().crafted(player, craftedId, totalMade);
			}
			Sfx.playTo(player, SoundEvents.UI_STONECUTTER_TAKE_RESULT, 0.6F, 1.0F);
			Txt.actionBar(player, "&aCrafted " + totalMade + "x " + sample.getHoverName().getString());
		}
		updateResult();
		syncAfterCraft();
	}

	private void giveOutput(ItemStack stack) {
		// add says yes when only part of a stack fitted, so what counts is whether anything is left.
		player.getInventory().add(stack);
		if (!stack.isEmpty()) {
			player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		}
		player.getInventory().setChanged();
	}

	private void syncAfterCraft() {
		// Force full container & inventory sync so client-predicted cursor icons clear and crafted items appear immediately.
		if (player.containerMenu != null) {
			player.containerMenu.broadcastFullState();
		}
		player.inventoryMenu.broadcastChanges();
	}

	private static int maxVanillaCrafts(ItemStack[] stacks) {
		int min = Integer.MAX_VALUE;
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				min = Math.min(min, stack.getCount());
			}
		}
		return min == Integer.MAX_VALUE ? 0 : min;
	}

	/** How many of this item the main inventory can take without anything being dropped. */
	private int roomFor(ItemStack template) {
		int room = 0;
		for (ItemStack slot : player.getInventory().getNonEquipmentItems()) {
			if (slot.isEmpty()) {
				room += template.getMaxStackSize();
			} else if (ItemStack.isSameItemSameComponents(slot, template)) {
				room += Math.max(0, slot.getMaxStackSize() - slot.getCount());
			}
		}
		return room;
	}

	@Override
	public void onRemoved() {
		for (int i = 0; i < grid.getContainerSize(); i++) {
			ItemStack left = grid.removeItemNoUpdate(i);
			if (left.isEmpty()) {
				continue;
			}
			boolean gone = player.hasDisconnected() || player.isRemoved() && player.getRemovalReason() != Entity.RemovalReason.CHANGED_DIMENSION;
			if (gone) {
				player.drop(left, false, Prediction.SERVER_ONLY);
			} else {
				player.getInventory().placeItemBackInInventory(left, Prediction.SERVER_ONLY);
			}
		}
	}
}
