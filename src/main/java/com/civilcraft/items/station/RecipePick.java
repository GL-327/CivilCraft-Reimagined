package com.civilcraft.items.station;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;

/** The small menu that asks which recipe to start when the item in hand fits several. */
final class RecipePick extends Menu {

	private final List<Recipe> options;
	private final Consumer<Recipe> chosen;

	RecipePick(ServerPlayer player, List<Recipe> options, Consumer<Recipe> chosen) {
		super(player, "&5Choose a recipe", Layout.height(options.size()));
		this.options = options;
		this.chosen = chosen;
	}

	@Override
	protected void draw() {
		int[] slots = Layout.grid(1, Math.min(options.size(), 4 * Layout.PER_ROW));
		for (int i = 0; i < slots.length; i++) {
			Recipe recipe = options.get(i);
			set(slots[i], Icon.of(CustomItems.resolve(recipe.result(), 1)).name(title(recipe)).lore(needs(recipe)), () -> {
				close();
				chosen.accept(recipe);
			});
		}
	}

	static String title(Recipe recipe) {
		CustomItem item = CustomItems.find(recipe.result());
		String name = item == null ? recipe.result() : item.name(recipe.isUpgrade());
		return (recipe.isUpgrade() ? "&5Ascend: &f" : "&5Craft: &f") + name;
	}

	/** "32x Enchanted Iron" for each ingredient slot. */
	static List<String> needs(Recipe recipe) {
		List<String> lines = new ArrayList<>();
		lines.add("&7Needs:");
		for (Recipe.Ingredient in : recipe.ingredients()) {
			lines.add("&8- &f" + in.count() + "x &7" + nameOf(in.id()));
		}
		return lines;
	}

	static String nameOf(String id) {
		CustomItem item = CustomItems.find(id);
		return item != null ? item.name() : CustomItems.resolve(id, 1).getHoverName().getString();
	}
}
