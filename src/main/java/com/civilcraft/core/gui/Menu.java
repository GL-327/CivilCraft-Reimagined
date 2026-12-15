package com.civilcraft.core.gui;

import com.civilcraft.CivilCraft;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A chest menu. Subclasses fill it in {@link #draw()}, which runs when it opens and on every {@link #refresh()}.
 * A menu opened from inside another one remembers it, so Back can return there.
 *
 * <p>Every menu has the same frame. The top and bottom rows are bars of gray panes: the top one takes a heading or
 * filters, the bottom one takes Back on the left and Close on the right. The rows between hold the icons with a light
 * gray pane between any two of them; {@link Layout} gives the slots. {@link #draw()} only places icons. Back, Close
 * and the panes are put in whatever it left empty.
 */
public abstract class Menu extends SimpleGui {
	/** How long a button stays pushed in before what it does happens. Long enough to see, short enough not to wait for. */
	private static final int PRESS_TICKS = 2;
	/** Most letters of the menu before this one that the title shows. */
	private static final int CRUMB = 12;

	private final BitSet bare = new BitSet();
	private final String title;
	private final int rows;
	private Menu parent;
	private int refreshEvery;
	private boolean pressing;

	protected Menu(ServerPlayer player, String title, int rows) {
		this(player, title, rows, false);
	}

	/**
	 * {@code wholeWindow} gives the menu the player's own rows as well: four more rows of slots under the chest's. The
	 * pack is not touched. It is hidden while the menu is open and shown again when it closes.
	 */
	protected Menu(ServerPlayer player, String title, int rows, boolean wholeWindow) {
		super(typeFor(rows), player, wholeWindow);
		this.title = title;
		this.rows = rows;
		setTitle(Panel.title(panel(), title));
	}

	/** The art behind this menu. One with bars at the top and bottom unless the menu draws its own background. */
	protected char panel() {
		return framed() ? Panel.framed(rows) : Panel.plain(rows);
	}

	/** Says something else in the band at the top, over the same panel. */
	protected void retitle(String text) {
		setTitle(Panel.title(panel(), text));
	}

	protected abstract void draw();

	/** Redraws every slot from scratch. */
	public void refresh() {
		// Every slot, the rows of the pack under a whole-window menu included. The virtual size stops at the chest's own rows,
		// so a page with less on it than the last one kept the old icons down there.
		for (int slot = 0; slot < getSize(); slot++) {
			clearSlot(slot);
		}
		bare.clear();
		draw();
		if (framed()) {
			frame();
		}
	}

	/** False for a menu that draws its own background. */
	protected boolean framed() {
		return true;
	}

	/** False for a menu that has its own way out, such as a yes or no question. */
	protected boolean cornerButtons() {
		return true;
	}

	/** Back and Close in the corners of the bottom bar, then panes in every slot that is still empty. */
	private void frame() {
		int bottom = bottom(0);
		if (cornerButtons() && isFree(bottom)) {
			backButton(bottom);
		}
		if (cornerButtons() && isFree(bottom + 8)) {
			closeButton(bottom + 8);
		}
		for (int slot = 0; slot < getVirtualSize(); slot++) {
			if (isFree(slot)) {
				set(slot, slot < 9 || slot >= bottom ? Icon.filler() : Icon.spacer());
			}
		}
	}

	private boolean isFree(int slot) {
		return !bare.get(slot) && getGuiElement(slot) == null && getCustomSlot(slot) == null;
	}

	/** A slot of the bottom bar by column. */
	protected int bottom(int column) {
		return (getHeight() - 1) * 9 + column;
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

	/** Keeps a slot bare when the panes go in, for an empty cell of a crafting grid. */
	protected void leaveEmpty(int slot) {
		bare.set(slot);
	}

	/**
	 * A button that steps through options. Its name shows the current one and its lore lists them all.
	 * Left click goes on to the next, right click goes back.
	 */
	protected void cycle(int slot, Icon icon, String label, List<String> options, int current, IntConsumer chosen) {
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < options.size(); i++) {
			lines.add((i == current ? "&a» &f" : "&8  &7") + options.get(i));
		}
		lines.add("");
		lines.add("&eClick: next");
		lines.add("&eRight click: previous");
		set(slot, icon.name("&e" + label + ": &f" + options.get(current)).lore(lines),
			click -> chosen.accept(Math.floorMod(current + (click.isRight ? -1 : 1), options.size())));
	}

	/** Fills the empty slots from {@code first} to {@code last}, for an area with a background of its own such as a chart. */
	protected void fill(int first, int last, Icon icon) {
		for (int slot = first; slot <= last && slot < getVirtualSize(); slot++) {
			if (isFree(slot)) {
				set(slot, icon);
			}
		}
	}

	/** Fills every empty slot. */
	protected void fill(Icon icon) {
		for (int slot = 0; slot < getVirtualSize(); slot++) {
			if (isFree(slot)) {
				set(slot, icon);
			}
		}
	}

	protected void closeButton(int slot) {
		set(slot, Icon.gui("close").name("&cClose"), () -> close());
	}

	/**
	 * A button that is seen to go in: the slot shows a pushed well for a moment and then does what it does. For buttons
	 * that lead somewhere else, where the click would otherwise show nothing.
	 */
	protected void button(int slot, Icon icon, Runnable onClick) {
		set(slot, icon, () -> {
			if (pressing) {
				return;
			}
			pressing = true;
			setSlot(slot, Icon.gui("pressed").name("&r").stack());
			Tasks.later(PRESS_TICKS, () -> {
				pressing = false;
				if (isOpen()) {
					onClick.run();
				}
			});
		});
	}

	/** Something the player cannot use yet: a padlock, and the reason when the pointer is on it. */
	protected void locked(int slot, String name, String... why) {
		set(slot, Icon.gui("locked").name("&7" + name).lore(why));
	}

	/** Does nothing unless this menu was opened from another one. */
	protected void backButton(int slot) {
		if (parent != null) {
			set(slot, Icon.gui("back").name("&eBack"), () -> back());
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
			String trail = trail();
			if (trail != null) {
				retitle(trail);
			}
		}
		return super.open();
	}

	/** The title led by the menu this one was opened from, so the way back is plain. Null when the two do not fit the band. */
	private @Nullable String trail() {
		String from = Txt.of(parent.title).getString().strip();
		String own = Txt.of(title).getString().strip();
		if (from.isEmpty() || from.equalsIgnoreCase(own)) {
			return null;
		}
		if (from.length() > CRUMB) {
			from = from.substring(0, CRUMB - 1).strip() + ".";
		}
		return from.length() + 3 + own.length() > Panel.HEADING ? null : "&7" + from + " \u203a " + title;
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
