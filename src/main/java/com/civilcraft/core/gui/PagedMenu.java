package com.civilcraft.core.gui;

import eu.pb4.sgui.api.ClickType;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * A list of entries over several pages, with optional text search and category tabs.
 * The bottom row holds Back, Search, Previous, the page number, Next and Close; tabs take the top row.
 */
public abstract class PagedMenu<T> extends Menu {
	public record Tab<T>(Icon icon, Predicate<T> filter) {
	}

	private final int rows;
	private int page;
	private int tab;
	private String query;

	protected PagedMenu(ServerPlayer player, String title, int rows) {
		super(player, title, Math.max(3, rows));
		this.rows = Math.max(3, rows);
	}

	protected abstract List<T> entries();

	protected abstract Icon icon(T entry);

	protected void clicked(T entry, ClickType click) {
	}

	/** Return true to show the search button. Entries are matched on the plain text of their icon name unless {@link #searchText} is overridden. */
	protected boolean searchable() {
		return false;
	}

	protected String searchText(T entry) {
		return ChatFormatting.stripFormatting(icon(entry).stack().getHoverName().getString());
	}

	/** Category tabs for the top row (at most 9). The first tab is selected first, so add an "All" tab yourself. */
	protected List<Tab<T>> tabs() {
		return List.of();
	}

	@Override
	protected void draw() {
		List<Tab<T>> tabs = tabs();
		int firstSlot = tabs.isEmpty() ? 0 : 9;
		int capacity = (rows - 1) * 9 - firstSlot;
		tab = Math.min(tab, Math.max(0, tabs.size() - 1));

		Predicate<T> inTab = tabs.isEmpty() ? entry -> true : tabs.get(tab).filter();
		List<T> shown = entries().stream().filter(inTab).filter(this::matchesQuery).toList();
		int pages = Math.max(1, (shown.size() + capacity - 1) / capacity);
		page = Math.min(page, pages - 1);

		for (int i = 0; i < capacity && page * capacity + i < shown.size(); i++) {
			T entry = shown.get(page * capacity + i);
			set(firstSlot + i, icon(entry), click -> clicked(entry, click));
		}
		for (int i = 0; i < tabs.size() && i < 9; i++) {
			int index = i;
			Icon icon = tabs.get(i).icon();
			set(i, index == tab ? icon.glint() : icon, () -> selectTab(index));
		}
		drawBottomRow(pages);
	}

	private void drawBottomRow(int pages) {
		int base = (rows - 1) * 9;
		backButton(base);
		if (searchable()) {
			set(base + 2, Icon.of(Items.SPYGLASS).name("&eSearch")
				.lore(query == null ? "&7Click to search" : "&7Showing: &f" + query, "&8Right click to clear"), this::searchClicked);
		}
		if (page > 0) {
			set(base + 3, Icon.of(Items.ARROW).name("&ePrevious page"), () -> turn(-1));
		}
		set(base + 4, Icon.of(Items.PAPER).name("&fPage " + (page + 1) + "/" + pages));
		if (page < pages - 1) {
			set(base + 5, Icon.of(Items.ARROW).name("&eNext page"), () -> turn(1));
		}
		closeButton(base + 8);
	}

	private boolean matchesQuery(T entry) {
		return query == null || searchText(entry).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
	}

	private void searchClicked(ClickType click) {
		if (click.isRight) {
			query = null;
			page = 0;
			refresh();
			return;
		}
		TextInput.ask(player, "&8Search", query == null ? "" : query, text -> {
			query = text.isBlank() ? null : text;
			page = 0;
			open();
		});
	}

	private void turn(int delta) {
		page += delta;
		refresh();
	}

	private void selectTab(int index) {
		tab = index;
		page = 0;
		refresh();
	}
}
