package com.civilcraft.items;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The crafting grid. The nine input slots are a real container, so vanilla slot handling covers every way of moving items
 * (shift-click, number keys, drags, drops); only the result slot is ours. Whatever is left in the grid goes back to
 * the player when the menu closes for any reason.
 */
final class CraftMenu extends Menu {
	// The same place on screen as the grid of a recipe page.
	private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
	private static final int ARROW = 23;
	private static final int RESULT = 25;

	private final SimpleContainer grid = new SimpleContainer(9) {
		@Override
		public void setChanged() {
			super.setChanged();
			updateResult();
		}
	};

	private CraftMenu(ServerPlayer player) {
		super(player, "&8Crafting Grid", 5);
	}

	static void open(ServerPlayer player) {
		new CraftMenu(player).open();
	}

	@Override
	protected void draw() {
		set(4, Icon.of(Items.KNOWLEDGE_BOOK).name("&eRecipes").lore("&7Browse everything you can craft"), () -> ItemBrowser.open(player, true, null));
		for (int i = 0; i < GRID.length; i++) {
			setSlot(GRID[i], new Slot(grid, i, 0, 0));
		}
		updateResult();
		// Dark panes around the grid, so its nine open slots stand out; a light pane is almost the colour of an empty slot.
		fill(9, 35, Icon.of(Items.STAINED_GLASS_PANE.black()).name("&r"));
	}

	private ItemStack[] stacks() {
		ItemStack[] stacks = new ItemStack[GRID.length];
		for (int i = 0; i < stacks.length; i++) {
			stacks[i] = grid.getItem(i);
		}
		return stacks;
	}

	private void updateResult() {
		Recipe.Match match = Recipes.matching(Station.GRID, stacks());
		if (match == null) {
			set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&r"));
			set(RESULT, Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&7No recipe").lore("&8Place ingredients in the grid"));
			return;
		}
		Recipe recipe = match.recipe();
		ItemStack result = CustomItems.resolve(recipe.result(), recipe.resultCount());
		List<String> locked = new ArrayList<>();
		for (Recipe.Gate gate : recipe.gates()) {
			if (!Gates.open(player, gate)) {
				locked.add("&c" + Gates.describe(gate));
			}
		}
		if (!locked.isEmpty()) {
			set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.red()).name("&cLocked"));
			set(RESULT, Icon.of(result).lore(locked));
			return;
		}
		int crafts = match.maxCrafts(stacks());
		set(ARROW, Icon.of(Items.STAINED_GLASS_PANE.lime()).name("&aReady"));
		set(RESULT, Icon.of(result).lore("&eClick to craft", "&eShift-click to craft " + Txt.num(crafts * recipe.resultCount()) + " in all"), this::craft);
	}

	private void craft(ClickType click) {
		// Number keys, drops and drags on the result slot do nothing.
		if (!click.isLeft && !click.isRight) {
			return;
		}
		ItemStack[] stacks = stacks();
		Recipe.Match match = Recipes.matching(Station.GRID, stacks);
		if (match == null || !Gates.open(player, match.recipe())) {
			return;
		}
		Recipe recipe = match.recipe();
		ItemStack template = CustomItems.resolve(recipe.result(), 1);
		int crafts = Crafting.crafts(match, stacks, click.shift, roomFor(template));
		if (crafts < 1) {
			Txt.actionBar(player, "&cNo room in your inventory");
			return;
		}
		for (ItemStack made : Crafting.craft(match, stacks, crafts)) {
			player.getInventory().placeItemBackInInventory(made, Prediction.SERVER_ONLY);
		}
		for (int i = 0; i < stacks.length; i++) {
			if (stacks[i].isEmpty()) {
				grid.setItem(i, ItemStack.EMPTY);
			}
		}
		Crafted.EVENT.invoker().crafted(player, recipe.result(), crafts * recipe.resultCount());
		player.level().playSound(null, player.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, 0.6F, 1.0F);
		updateResult();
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
		// Runs on every way out, including disconnects and the player dying, and may run more than once.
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
