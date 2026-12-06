package com.civilcraft.core.gui;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Items;

/**
 * A chest menu. Subclasses fill it in {@link #draw()}, which runs when it opens and on every {@link #refresh()}.
 * A menu opened from inside another one remembers it, so {@link #backButton} can return there.
 */
public abstract class Menu extends SimpleGui {
	private Menu parent;
	private int refreshEvery;

	protected Menu(ServerPlayer player, String title, int rows) {
		super(typeFor(rows), player, false);
		setTitle(Txt.of(title));
	}

	protected abstract void draw();

	/** Redraws every slot from scratch. */
	public void refresh() {
		for (int slot = 0; slot < getVirtualSize(); slot++) {
			clearSlot(slot);
		}
		draw();
	}

	/** Refreshes every {@code ticks} ticks while open; 0 turns it off. */
	protected void autoRefresh(int ticks) {
		refreshEvery = ticks;
	}

	protected void set(int slot, Icon icon) {
		setSlot(slot, icon.stack());
	}

	protected void set(int slot, Icon icon, Runnable onClick) {
		set(slot, icon, type -> onClick.run());
	}

	protected void set(int slot, Icon icon, Consumer<ClickType> onClick) {
		setSlot(slot, new GuiElementBuilder(icon.stack())
			.setCallback((index, type, action, gui) -> onClick.accept(type))
			.build());
	}

	/** Fills every empty slot. */
	protected void fill(Icon icon) {
		for (int slot = 0; slot < getVirtualSize(); slot++) {
			if (getGuiElement(slot) == null) {
				set(slot, icon);
			}
		}
	}

	protected void border(Icon icon) {
		int rows = getHeight();
		for (int slot = 0; slot < getVirtualSize(); slot++) {
			int row = slot / 9;
			int col = slot % 9;
			if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
				set(slot, icon);
			}
		}
	}

	protected void closeButton(int slot) {
		set(slot, Icon.of(Items.BARRIER).name("&cClose"), () -> close());
	}

	/** Does nothing unless this menu was opened from another one. */
	protected void backButton(int slot) {
		if (parent != null) {
			set(slot, Icon.of(Items.ARROW).name("&eBack"), () -> back());
		}
	}

	/** Returns to the menu this one was opened from, or just closes. */
	protected void back() {
		if (parent != null) {
			parent.open();
		} else {
			close();
		}
	}

	@Override
	public boolean open() {
		if (parent == null && SguiUtils.getCurrentGui(player) instanceof Menu current && current != this) {
			parent = current;
		}
		return super.open();
	}

	@Override
	public void onOpen() {
		refresh();
	}

	@Override
	public void onTick() {
		if (refreshEvery > 0 && player.tickCount % refreshEvery == 0) {
			refresh();
		}
	}

	@Override
	public void handleException(Throwable throwable) {
		CivilCraft.LOGGER.error("Menu error for {}", player.getPlainTextName(), throwable);
	}

	private static MenuType<?> typeFor(int rows) {
		return switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 2 -> MenuType.GENERIC_9x2;
			case 3 -> MenuType.GENERIC_9x3;
			case 4 -> MenuType.GENERIC_9x4;
			case 5 -> MenuType.GENERIC_9x5;
			case 6 -> MenuType.GENERIC_9x6;
			default -> throw new IllegalArgumentException("A chest menu has 1 to 6 rows");
		};
	}
}
