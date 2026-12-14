package com.civilcraft.items.compare;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Gates;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemPages;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Source;
import com.civilcraft.items.VanillaGear;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The next few steps up for the weapon or tool in the hand and for each piece worn: items of the same kind that are a
 * little better than what the player has, with how to get each one. An empty slot is offered a starter piece.
 */
final class UpgradesMenu extends Menu {
	private static final int MAX_STEPS = 3;
	private static final int[] PICKERS = Layout.row(1, 5);
	private static final int CURRENT = 22;
	private static final int[] STEPS = Layout.row(3, MAX_STEPS);
	private static final int INFO = 4;
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final String[] SLOT_NAMES = {"Hand", "Head", "Chest", "Legs", "Feet"};
	private static final ItemKind[] ARMOUR_KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] EMPTY_ICONS = {Items.IRON_SWORD, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** Where a starter piece should not come from: a new player cannot get these yet. */
	private static final Set<Source> HARD_TO_GET = Set.of(Source.BOSS, Source.SLAYER, Source.EVENT, Source.AUCTION);

	private int selected;

	private UpgradesMenu(ServerPlayer player) {
		super(player, "&8Upgrades", 5);
	}

	static void open(ServerPlayer player) {
		new UpgradesMenu(player).open();
	}

	@Override
	protected void draw() {
		set(INFO, Icon.gui("info").name("&eGear upgrades").lore("&7Pick the hand or a worn piece.", "&7You get the next few items of the same",
			"&7kind that are a little better than yours,", "&7and how to get each one.", "", "&7These are steps, not the best there is."));
		for (int i = 0; i < SLOTS.length; i++) {
			drawPicker(i);
		}
		ItemStack worn = stackOf(selected);
		ItemKind kind = kindOf(selected, worn);
		Gear gear = kind == null ? null : Gear.of(worn);
		if (gear == null) {
			set(CURRENT, Icon.of(Items.PAPER).name("&7" + SLOT_NAMES[selected] + ": nothing useful")
				.lore("&7Here are starter pieces to aim for."));
		} else {
			set(CURRENT, Icon.of(gear.stack()));
		}
		List<Ladder.Entry<CustomItem>> steps = stepsFor(kind == null ? starterKind(selected) : kind, gear);
		if (steps.isEmpty()) {
			locked(STEPS.length > 1 ? STEPS[1] : STEPS[0], "Nothing better to suggest", "&7You already have the best step this", "&7list knows of for this slot.");
			return;
		}
		for (int i = 0; i < steps.size(); i++) {
			CustomItem def = steps.get(i).value();
			set(STEPS[i], stepIcon(def, gear == null ? new StatMap() : gear.stats(), gear == null), () -> openItem(def));
		}
	}

	private void drawPicker(int index) {
		ItemStack stack = stackOf(index);
		ItemKind kind = kindOf(index, stack);
		boolean picked = index == selected;
		Icon icon = kind != null
			? Icon.of(stack.copyWithCount(1)).lore("", picked ? "&aShowing upgrades for this." : "&eClick to see its upgrades")
			: Icon.of(EMPTY_ICONS[index]).name("&7" + SLOT_NAMES[index] + ": empty").lore(picked ? "&aShowing starter pieces." : "&eClick to see a starter piece");
		set(PICKERS[index], picked ? icon.glint() : icon, () -> {
			selected = index;
			refresh();
		});
	}

	private ItemStack stackOf(int index) {
		return SLOTS[index] == EquipmentSlot.MAINHAND ? player.getMainHandItem() : player.getItemBySlot(SLOTS[index]);
	}

	/** The kind of gear a stack is for this slot, or null when it is empty or not gear for the slot. */
	private @Nullable ItemKind kindOf(int index, ItemStack stack) {
		Gear gear = Gear.of(stack);
		if (gear == null || gear.kind() == null) {
			return null;
		}
		ItemKind kind = gear.kind();
		return index == 0 ? (kind.isWeapon() || kind.isTool() ? kind : null) : kind == ARMOUR_KINDS[index - 1] ? kind : null;
	}

	private static ItemKind starterKind(int index) {
		return index == 0 ? ItemKind.SWORD : ARMOUR_KINDS[index - 1];
	}

	private List<Ladder.Entry<CustomItem>> stepsFor(ItemKind kind, @Nullable Gear current) {
		List<Ladder.Entry<CustomItem>> pool = new ArrayList<>();
		List<CustomItem> all = new ArrayList<>(CustomItems.all());
		all.addAll(VanillaGear.profiles());
		all.sort(Comparator.comparing(CustomItem::id));
		for (CustomItem def : all) {
			boolean same = current != null && def.id().equals(current.id());
			if (def.kind() != kind || same || (current == null && HARD_TO_GET.contains(def.source()))) {
				continue;
			}
			pool.add(new Ladder.Entry<>(def, StatDiff.power(def.stats(false))));
		}
		return current == null ? Ladder.starters(pool, MAX_STEPS) : Ladder.above(StatDiff.power(current.stats()), pool, MAX_STEPS);
	}

	private Icon stepIcon(CustomItem def, StatMap now, boolean starter) {
		boolean vanilla = def.id().startsWith("vanilla_");
		Icon icon = Icon.of(vanilla ? def.look().base() : def.item());
		List<String> lore = new ArrayList<>();
		lore.add(String.format("&#%06x%s &7%s", def.rarity().color(), def.rarity().displayName(), def.kind().footer().toLowerCase(java.util.Locale.ROOT)));
		for (StatDiff.Row row : StatDiff.rows(starter ? new StatMap() : now, def.stats(false))) {
			if (lore.size() > 7) {
				break;
			}
			lore.add(row.stat().code() + row.stat().symbol() + " " + row.stat().displayName() + " &f" + StatDiff.value(row.stat(), row.right())
				+ (starter || row.delta() == 0 ? "" : (row.delta() > 0 ? " &a(" : " &c(") + StatDiff.signed(row.delta()) + ")"));
		}
		lore.add("");
		lore.add("&6How to get it");
		lore.addAll(howToGet(def, vanilla));
		lore.add("");
		lore.add(vanilla ? "&eClick for its recipe" : "&eClick for its item page");
		return icon.name((starter ? "&aStarter: &f" : "&f") + prettyName(def, vanilla)).lore(lore);
	}

	private static String prettyName(CustomItem def, boolean vanilla) {
		if (!vanilla) {
			return def.name();
		}
		String[] words = def.name().replace('_', ' ').split(" ");
		StringBuilder out = new StringBuilder();
		for (String word : words) {
			out.append(out.length() > 0 ? " " : "").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return out.toString();
	}

	private List<String> howToGet(CustomItem def, boolean vanilla) {
		List<String> lines = new ArrayList<>();
		if (vanilla) {
			lines.add("&7A base game item. Craft it or find it.");
			return lines;
		}
		List<Recipe> recipes = Recipes.byResult(def.id());
		if (recipes.isEmpty()) {
			lines.add("&7" + sourceText(def.source()));
			return lines;
		}
		Recipe recipe = recipes.get(0);
		lines.add("&7Made at: &f" + recipe.station().displayName());
		int shown = 0;
		for (Recipe.Ingredient ingredient : recipe.ingredients()) {
			if (shown++ >= 4) {
				lines.add("&8  and more");
				break;
			}
			lines.add("&7  " + ingredient.count() + " x " + CustomItems.resolve(ingredient.id(), 1).getHoverName().getString());
		}
		lines.addAll(Gates.requirementLines(player, recipe));
		if (recipes.size() > 1) {
			lines.add("&8" + (recipes.size() - 1) + " other recipe" + (recipes.size() > 2 ? "s" : "") + " on its page");
		}
		return lines;
	}

	private static String sourceText(Source source) {
		return switch (source) {
			case CRAFTED -> "Crafted. Its page shows how.";
			case MOB_DROP -> "Dropped by mobs.";
			case SLAYER -> "A reward from slayer fights.";
			case BOSS -> "Dropped by a boss.";
			case FISHING -> "Fished up.";
			case SHOP -> "Sold in a shop.";
			case AUCTION -> "Bought on the auction house.";
			case EVENT -> "A reward from events.";
		};
	}

	private void openItem(CustomItem def) {
		if (def.id().startsWith("vanilla_")) {
			ItemPages.checkRecipe(player, new ItemStack(def.look().base()));
		} else {
			ItemPages.open(player, def);
		}
	}
}
