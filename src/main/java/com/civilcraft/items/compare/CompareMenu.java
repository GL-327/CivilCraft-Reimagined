package com.civilcraft.items.compare;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.items.Ability;
import com.civilcraft.items.ItemPages;
import com.civilcraft.items.Trigger;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Two items side by side: a row for every stat with both values and the difference, and each item's abilities with a
 * short list of pros and cons. Clicking a stack in the player's own pack picks it. Nothing is moved, it only reads.
 */
final class CompareMenu extends Menu {
	private static final int SIZE = 54;
	private static final int STATS_TAB = 3;
	private static final int ABILITIES_TAB = 5;
	private static final int LEFT = 10;
	private static final int MIDDLE = 13;
	private static final int RIGHT = 16;
	private static final int FIRST_STAT = 18;
	private static final int LAST_STAT = 44;
	private static final int WRAP = 38;

	private ItemStack left;
	private ItemStack right;
	/** The side the next click in the pack goes to. */
	private boolean pickRight;
	private boolean showAbilities;

	private CompareMenu(ServerPlayer player, ItemStack left, ItemStack right) {
		super(player, "&8Compare Items", 6);
		this.left = left.copyWithCount(1);
		this.right = right.copyWithCount(1);
		this.pickRight = !this.left.isEmpty() && this.right.isEmpty();
		setLockPlayerInventory(true);
	}

	/** Opens the screen on the main hand and the off hand. */
	static void open(ServerPlayer player) {
		new CompareMenu(player, player.getMainHandItem(), player.getOffhandItem()).open();
	}

	@Override
	protected void draw() {
		Gear a = Gear.of(left);
		Gear b = Gear.of(right);
		drawTabs();
		drawItem(LEFT, "Left", left, a, !pickRight);
		drawItem(RIGHT, "Right", right, b, pickRight);
		button(bottom(4), Icon.of(Items.ENDER_EYE).name("&eSwap sides").lore("&7Puts the left item on the right", "&7and the right one on the left."), () -> {
			ItemStack held = left;
			left = right;
			right = held;
			refresh();
		});
		if (a == null && b == null) {
			set(MIDDLE, pickInfo(null));
			locked(31, "Nothing to compare yet", "&7Hold an item in each hand and use /compare,", "&7or click items in your pack below.");
			return;
		}
		if (showAbilities) {
			set(MIDDLE, pickInfo(null));
			drawAbilities(a, b);
		} else {
			drawStats(a, b);
		}
	}

	private void drawTabs() {
		Icon stats = Icon.of(Items.IRON_SWORD).name((showAbilities ? "&e" : "&a&l") + "Stats").lore("&7One row for every stat", showAbilities ? "&eClick to show" : "&aShowing now");
		Icon abilities = Icon.of(Items.ENCHANTED_BOOK).name((showAbilities ? "&a&l" : "&e") + "Abilities")
			.lore("&7What each item can do, with pros and cons", showAbilities ? "&aShowing now" : "&eClick to show");
		set(STATS_TAB, showAbilities ? stats : stats.glint(), () -> {
			showAbilities = false;
			refresh();
		});
		set(ABILITIES_TAB, showAbilities ? abilities.glint() : abilities, () -> {
			showAbilities = true;
			refresh();
		});
	}

	private void drawItem(int slot, String side, ItemStack stack, @Nullable Gear gear, boolean picking) {
		List<String> hint = new ArrayList<>();
		hint.add("");
		hint.add(picking ? "&aThe next item you click in your pack goes here." : "&7Click to put the next pack item here.");
		if (gear != null && gear.custom() != null) {
			hint.add("&7Right click for its item page.");
		}
		Icon icon = stack.isEmpty()
			? Icon.of(Items.PAPER).name("&7" + side + " item: empty").lore(hint)
			: Icon.of(stack).lore(hint);
		set(slot, picking ? icon.glint() : icon, click -> {
			if (click.isRight && gear != null && gear.custom() != null) {
				ItemPages.open(player, gear.custom());
				return;
			}
			pickRight = slot == RIGHT;
			refresh();
		});
	}

	private Icon pickInfo(@Nullable List<StatDiff.Row> rows) {
		List<String> lore = new ArrayList<>();
		if (rows != null) {
			Gear a = Gear.of(left);
			Gear b = Gear.of(right);
			lore.add("&7Stats the right item wins: &a" + StatDiff.wins(rows, StatDiff.Side.RIGHT));
			lore.add("&7Stats the left item wins: &c" + StatDiff.wins(rows, StatDiff.Side.LEFT));
			lore.add("&7Level: &f" + StatDiff.number(power(a)) + " &7against &f" + StatDiff.number(power(b)));
			lore.add("");
		}
		lore.add("&aGreen &7means the right item is better.");
		lore.add("&cRed &7means it is worse.");
		lore.add("");
		lore.add("&7Click any item in your pack to pick it.");
		lore.add("&7Nothing is moved, this only reads.");
		return Icon.of(Items.KNOWLEDGE_BOOK).name("&bHow to read this").lore(lore);
	}

	private static double power(@Nullable Gear gear) {
		return gear == null ? 0 : StatDiff.power(gear.stats());
	}

	private void drawStats(@Nullable Gear a, @Nullable Gear b) {
		List<StatDiff.Row> rows = StatDiff.rows(a == null ? new StatMap() : a.stats(), b == null ? new StatMap() : b.stats());
		set(MIDDLE, pickInfo(rows));
		if (rows.isEmpty()) {
			locked(31, "No stats to compare", "&7Neither item has any stats.");
			return;
		}
		String leftName = a == null ? "Nothing" : a.name();
		String rightName = b == null ? "Nothing" : b.name();
		int slot = FIRST_STAT;
		for (StatDiff.Row row : rows) {
			if (slot > LAST_STAT) {
				break;
			}
			set(slot++, statIcon(row, leftName, rightName));
		}
	}

	private static Icon statIcon(StatDiff.Row row, String leftName, String rightName) {
		Stat stat = row.stat();
		boolean rightBetter = row.better() == StatDiff.Side.RIGHT;
		boolean leftBetter = row.better() == StatDiff.Side.LEFT;
		Icon base = switch (row.better()) {
			case RIGHT -> Icon.of(Items.STAINED_GLASS_PANE.lime());
			case LEFT -> Icon.of(Items.STAINED_GLASS_PANE.red());
			case SAME -> Icon.of(Items.STAINED_GLASS_PANE.gray());
		};
		String verdict = switch (row.better()) {
			case RIGHT -> "&aThe right item has " + StatDiff.value(stat, row.delta()) + " more";
			case LEFT -> "&cThe right item has " + StatDiff.value(stat, -row.delta()) + " less";
			case SAME -> "&7Both the same";
		};
		return base.name(stat.code() + stat.symbol() + " " + stat.displayName())
			.lore("&7" + leftName + ": &f" + StatDiff.value(stat, row.left()),
				"&7" + rightName + ": " + (rightBetter ? "&a" : leftBetter ? "&c" : "&f") + StatDiff.value(stat, row.right()),
				"",
				verdict);
	}

	private void drawAbilities(@Nullable Gear a, @Nullable Gear b) {
		drawSide(a, b, 0);
		drawSide(b, a, 5);
	}

	/** One item's abilities in the four columns from {@code firstColumn}, each judged against the other item's. */
	private void drawSide(@Nullable Gear mine, @Nullable Gear other, int firstColumn) {
		List<Ability> abilities = mine == null ? List.of() : mine.abilities();
		if (abilities.isEmpty()) {
			set(FIRST_STAT + firstColumn, Icon.of(Items.PAPER).name("&7No abilities")
				.lore("&7" + (mine == null ? "Nothing is selected here." : mine.name() + " has no ability.")));
			return;
		}
		List<AbilityNotes.Facts> theirs = other == null ? List.of() : other.facts();
		int index = 0;
		for (Ability ability : abilities) {
			if (index >= 12) {
				break;
			}
			int slot = FIRST_STAT + (index / 4) * 9 + firstColumn + index % 4;
			set(slot, abilityIcon(ability, AbilityNotes.judge(Gear.factsOf(ability), theirs)));
			index++;
		}
	}

	private static Icon abilityIcon(Ability ability, AbilityNotes.Verdict verdict) {
		List<String> lore = new ArrayList<>();
		for (String line : AbilityNotes.wrap(ability.description(), WRAP)) {
			lore.add("&7" + line);
		}
		lore.add("");
		lore.add(ability.trigger() == Trigger.PASSIVE ? "&7Passive"
			: "&7Mana: &f" + ability.mana() + "  &7Cooldown: &f" + StatDiff.number(ability.cooldownSeconds()) + "s");
		if (!verdict.pros().isEmpty() || !verdict.cons().isEmpty()) {
			lore.add("");
		}
		for (String pro : verdict.pros()) {
			addWrapped(lore, "&a+ ", pro);
		}
		for (String con : verdict.cons()) {
			addWrapped(lore, "&c- ", con);
		}
		return Icon.of(Items.ENCHANTED_BOOK).name("&6" + ability.name() + " &8" + ability.trigger().label()).lore(lore);
	}

	private static void addWrapped(List<String> lore, String prefix, String text) {
		String colour = prefix.substring(0, 2);
		boolean first = true;
		for (String line : AbilityNotes.wrap(text, WRAP)) {
			lore.add(first ? prefix + line : colour + "  " + line);
			first = false;
		}
	}

	@Override
	public boolean onClick(int slotIndex, ClickType type, ContainerInput action, @Nullable GuiElement element) {
		int pack = packSlot(slotIndex);
		if (pack >= 0) {
			ItemStack clicked = player.getInventory().getItem(pack);
			if (!clicked.isEmpty()) {
				if (pickRight) {
					right = clicked.copyWithCount(1);
				} else {
					left = clicked.copyWithCount(1);
				}
				pickRight = !pickRight;
				refresh();
			}
			return true;
		}
		return super.onClick(slotIndex, type, action, element);
	}

	/** The inventory slot behind a click below the chest: the 27 pack slots first, then the hotbar. -1 for a click inside the menu. */
	private static int packSlot(int slotIndex) {
		int relative = slotIndex - SIZE;
		if (relative < 0 || relative >= 36) {
			return -1;
		}
		return relative < 27 ? relative + 9 : relative - 27;
	}
}
