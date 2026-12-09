package com.civilcraft.core.gui;

import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * A list of entries over several pages, with optional text search and category tabs. Every list is six rows: the
 * entries sit five to a row between the bars, the top bar holds the tabs and Search, and the bottom bar holds Back,
 * Previous, the page number, Next and Close. A subclass with buttons of its own puts them on the free even columns
 * of the top bar after calling {@code super.draw()}.
 */
public abstract class PagedMenu<T> extends Menu {
	public record Tab<T>(Icon icon, Predicate<T> filter) {
	}

	/** Entries on one page. */
	public static final int PAGE = 4 * Layout.PER_ROW;
	/** The slot of the top bar that Search takes. */
	protected static final int SEARCH = 8;

	private int page;
	private int tab;
	private String query;

	protected PagedMenu(ServerPlayer player, String title) {
		super(player, title, 6);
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
		return icon(entry).plainName();
	}

	/** Category tabs for the top bar. The first tab is selected first, so add an "All" tab yourself. */
	protected List<Tab<T>> tabs() {
		return List.of();
	}

	/**
	 * How many tabs fit on the top bar, placed from the left with a pane between each. With more tabs than this they
	 * become one button on the left that steps through them. Lower it to keep columns free for your own buttons.
	 */
	protected int tabSlots() {
		return searchable() ? 4 : 5;
	}

	/** What the middle of an empty list says. */
	protected String emptyText() {
		return query == null ? "&7Nothing here yet" : "&7Nothing matches &f" + query;
	}

	@Override
	protected void draw() {
		List<Tab<T>> tabs = tabs();
		tab = Math.min(tab, Math.max(0, tabs.size() - 1));
		Predicate<T> inTab = tabs.isEmpty() ? entry -> true : tabs.get(tab).filter();
		List<T> shown = entries().stream().filter(inTab).filter(this::matchesQuery).toList();
		int pages = Math.max(1, (shown.size() + PAGE - 1) / PAGE);
		page = Math.min(page, pages - 1);
		for (int i = 0; i < PAGE && page * PAGE + i < shown.size(); i++) {
			T entry = shown.get(page * PAGE + i);
			set(Layout.list(1, i), icon(entry), click -> clicked(entry, click));
		}
		if (shown.isEmpty()) {
			set(22, Icon.of(Items.COBWEB).name(emptyText()));
		}
		drawTabs(tabs);
		if (searchable()) {
			set(SEARCH, Icon.of(Items.SPYGLASS).name("&eSearch")
				.lore(query == null ? "&7Click to type a search" : "&7Showing: &f" + query, "&8Right click to clear"), this::searchClicked);
		}
		if (page > 0) {
			set(bottom(2), Icon.of(Items.ARROW).name("&ePrevious page"), () -> turn(-1));
		}
		set(bottom(4), Icon.of(Items.PAPER).name("&fPage " + (page + 1) + " of " + pages)
			.lore("&7" + shown.size() + (shown.size() == 1 ? " entry" : " entries")).count(Math.min(page + 1, 64)));
		if (page < pages - 1) {
			set(bottom(6), Icon.of(Items.ARROW).name("&eNext page"), () -> turn(1));
		}
	}

	private void drawTabs(List<Tab<T>> tabs) {
		if (tabs.size() <= tabSlots()) {
			for (int i = 0; i < tabs.size(); i++) {
				int index = i;
				Icon icon = tabs.get(i).icon();
				set(i * 2, index == tab ? icon.glint() : icon, () -> selectTab(index));
			}
			return;
		}
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < tabs.size(); i++) {
			lines.add((i == tab ? "&a\u00bb &f" : "&8  &7") + tabs.get(i).icon().plainName());
		}
		lines.add("");
		lines.add("&eClick: next");
		lines.add("&eRight click: previous");
		Icon current = tabs.get(tab).icon();
		set(0, current.copy().name("&eShowing: &f" + current.plainName()).lore(lines).glint(),
			click -> selectTab(Math.floorMod(tab + (click.isRight ? -1 : 1), tabs.size())));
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
