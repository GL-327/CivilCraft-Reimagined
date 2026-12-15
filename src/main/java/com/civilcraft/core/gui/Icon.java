package com.civilcraft.core.gui;

import com.civilcraft.core.Ids;
import com.civilcraft.core.text.Txt;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

/** Menu item builder: {@code Icon.of(Items.GOLD_INGOT).name("&eBank").lore("&7Deposit coins").glint()}. */
public final class Icon {
	// Built on demand: features declare menu icons while the mod loads, before item components are bound.
	private final Supplier<ItemStack> base;
	private final boolean plainTooltip;
	private Component name;
	private final List<Component> lore = new ArrayList<>();
	private boolean glint;
	private int count = -1;
	/** A model of the menu art in place of the item's own. See {@code tools/gui.py}. */
	private Identifier model;
	/** Shows nothing when the pointer is on it. */
	private boolean silent;
	/** The frame every menu button's tooltip is drawn in. */
	private static final Identifier TOOLTIP = Ids.of("panel");
	/** The game's own tooltip settings with the whole tooltip switched off. */
	private static final TooltipDisplay HIDDEN = new TooltipDisplay(TooltipDisplay.DEFAULT.splitLines(), true, new LinkedHashSet<>());

	private Icon(Supplier<ItemStack> base, boolean plainTooltip) {
		this.base = base;
		this.plainTooltip = plainTooltip;
	}

	/** A menu button: attributes, enchantments and other item details stay out of the tooltip. */
	public static Icon of(Item item) {
		return new Icon(item::getDefaultInstance, true);
	}

	/** Shows a real item with its own tooltip, plus whatever name and lore you add. */
	public static Icon of(ItemStack stack) {
		ItemStack copy = stack.copy();
		return new Icon(() -> copy, false);
	}

	/** A menu button made from a prepared item, such as a head with a player's face. Only the name and lore you add are shown. */
	public static Icon plain(ItemStack stack) {
		ItemStack copy = stack.copy();
		return new Icon(() -> copy, true);
	}

	/** A button drawn by the menu art: back, close, search and the rest of {@code tools/gui.py}. */
	public static Icon gui(String art) {
		Icon icon = new Icon(Items.PAPER::getDefaultInstance, true);
		icon.model = Ids.of("gui/" + art);
		return icon;
	}

	/** Nothing to see and nothing to read: the panel behind the menu shows through. It still stops a click reaching the slot. */
	public static Icon blank() {
		Icon icon = gui("blank").name("&r");
		icon.silent = true;
		return icon;
	}

	/** No tooltip at all, for a piece of art laid over the panel. */
	public Icon silent() {
		silent = true;
		return this;
	}

	/** An empty place in a tool bar. The panel draws the bar, so this is blank. */
	public static Icon filler() {
		return blank();
	}

	/** An empty place between two icons. The panel draws the slot, so this is blank. */
	public static Icon spacer() {
		return blank();
	}

	/** The same icon again, so one can be changed without the other. */
	public Icon copy() {
		Icon copy = new Icon(base, plainTooltip);
		copy.name = name;
		copy.lore.addAll(lore);
		copy.glint = glint;
		copy.count = count;
		copy.model = model;
		copy.silent = silent;
		return copy;
	}

	/** The same name, lore and glint on another item. */
	public Icon withItem(Item item) {
		return new Icon(item::getDefaultInstance, true).like(this);
	}

	private Icon like(Icon other) {
		name = other.name;
		lore.addAll(other.lore);
		glint = other.glint;
		count = other.count;
		return this;
	}

	/** The name without colours, for searching and for lists. */
	public String plainName() {
		return name == null ? base.get().getHoverName().getString() : name.getString();
	}

	public Icon name(String text) {
		name = Txt.of(text);
		return this;
	}

	public Icon lore(String... lines) {
		return lore(List.of(lines));
	}

	public Icon lore(List<String> lines) {
		for (String line : lines) {
			lore.add(Txt.of(line));
		}
		return this;
	}

	public Icon glint() {
		glint = true;
		return this;
	}

	public Icon count(int count) {
		this.count = count;
		return this;
	}

	/** A fresh stack each call, so menus can never share and mutate one. */
	public ItemStack stack() {
		ItemStack stack = base.get().copy();
		if (count >= 0) {
			stack.setCount(Math.max(1, count));
		}
		if (name != null) {
			stack.set(DataComponents.CUSTOM_NAME, name);
		}
		if (!lore.isEmpty()) {
			stack.set(DataComponents.LORE, new ItemLore(List.copyOf(lore)));
		}
		if (glint) {
			stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		}
		if (model != null) {
			stack.set(DataComponents.ITEM_MODEL, model);
		}
		if (silent) {
			stack.set(DataComponents.TOOLTIP_DISPLAY, HIDDEN);
		} else if (plainTooltip) {
			stack.set(DataComponents.TOOLTIP_STYLE, TOOLTIP);
			TooltipDisplay display = TooltipDisplay.DEFAULT;
			for (var component : stack.getComponents()) {
				DataComponentType<?> type = component.type();
				if (type != DataComponents.CUSTOM_NAME && type != DataComponents.ITEM_NAME && type != DataComponents.LORE) {
					display = display.withHidden(type, true);
				}
			}
			stack.set(DataComponents.TOOLTIP_DISPLAY, display);
		}
		if (!lore.isEmpty()) {
			Lore.keepLines(stack);
		}
		return stack;
	}
}
