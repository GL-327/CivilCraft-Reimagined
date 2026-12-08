package com.civilcraft.records;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.drius.Drius;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.BookElementBuilder;
import eu.pb4.sgui.api.gui.BookGui;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The recovered paperwork, one icon per record and a tab for each kind. Click a found one to read it. */
public final class RecordsMenu extends PagedMenu<Doc> {
	private static final int ROWS = 5;

	private RecordsMenu(ServerPlayer player) {
		super(player, "&8Records", ROWS);
	}

	public static void open(ServerPlayer player) {
		new RecordsMenu(player).open();
	}

	private Set<String> found() {
		return Records.data(player).found;
	}

	@Override
	protected List<Doc> entries() {
		Set<String> found = found();
		return Records.catalog().all().stream()
			.filter(doc -> !doc.hidden() || found.contains(doc.id()))
			.sorted(Comparator.comparing(Doc::kind))
			.toList();
	}

	@Override
	protected List<Tab<Doc>> tabs() {
		List<Tab<Doc>> tabs = new ArrayList<>();
		tabs.add(new Tab<>(Icon.of(Items.BOOKSHELF).name("&fAll"), doc -> true));
		for (Doc.Kind kind : Doc.Kind.values()) {
			tabs.add(new Tab<>(Icon.of(kind.icon).name("&f" + kind.label), doc -> doc.kind() == kind));
		}
		return tabs;
	}

	@Override
	protected Icon icon(Doc doc) {
		if (!found().contains(doc.id())) {
			return Icon.of(Items.DYE.gray()).name("&7Not recovered");
		}
		return Icon.of(doc.kind().icon).name("&f" + doc.title()).lore("&8" + doc.kind().label, "", "&eClick to read");
	}

	@Override
	protected void clicked(Doc doc, ClickType click) {
		if (found().contains(doc.id())) {
			read(player, doc);
		}
	}

	@Override
	protected void draw() {
		super.draw();
		Set<String> found = found();
		long recovered = Records.catalog().all().stream().filter(doc -> !doc.hidden() && found.contains(doc.id())).count();
		set((ROWS - 1) * 9 + 7, Icon.of(Items.WRITABLE_BOOK).name("&f" + recovered + " of " + Records.catalog().countable() + " recovered"));
	}

	/** Opens the record as a book: the title on the first page, then the text. */
	static void read(ServerPlayer player, Doc doc) {
		if (doc.hidden() && Drius.restrictsRecord(player)) {
			return;
		}
		BookElementBuilder book = new BookElementBuilder().setTitle(doc.title()).setAuthor("MFLUX");
		List<String> pages = Pages.split(doc.title(), doc.body());
		for (int i = 0; i < pages.size(); i++) {
			String page = pages.get(i);
			if (i == 0) {
				book.addPage(Component.literal(doc.title()).withStyle(ChatFormatting.BOLD).append(Component.literal(page.substring(doc.title().length()))));
			} else {
				book.addPage(Component.literal(page));
			}
		}
		new BookGui(player, book).open();
	}
}
