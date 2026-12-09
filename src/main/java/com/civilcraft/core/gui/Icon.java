package com.civilcraft.core.gui;

import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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

	/** The gray pane of the top and bottom bars. */
	public static Icon filler() {
		return of(Items.STAINED_GLASS_PANE.gray()).name("&r");
	}

	/** The light gray pane that sits between two icons. */
	public static Icon spacer() {
		return of(Items.STAINED_GLASS_PANE.lightGray()).name("&r");
	}

	/** The same icon again, so one can be changed without the other. */
	public Icon copy() {
		Icon copy = new Icon(base, plainTooltip);
		copy.name = name;
		copy.lore.addAll(lore);
		copy.glint = glint;
		copy.count = count;
		return copy;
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
		if (plainTooltip) {
			TooltipDisplay display = TooltipDisplay.DEFAULT;
			for (var component : stack.getComponents()) {
				DataComponentType<?> type = component.type();
				if (type != DataComponents.CUSTOM_NAME && type != DataComponents.ITEM_NAME && type != DataComponents.LORE) {
					display = display.withHidden(type, true);
				}
			}
			stack.set(DataComponents.TOOLTIP_DISPLAY, display);
		}
		return stack;
	}
}
