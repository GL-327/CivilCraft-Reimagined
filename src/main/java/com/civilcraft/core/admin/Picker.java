package com.civilcraft.core.admin;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import eu.pb4.sgui.api.ClickType;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/**
 * A list to pick one value from: the players online or what the command itself suggests. Typing the value is one
 * click away, for the one that is not in the list.
 */
final class Picker extends PagedMenu<Picker.Choice> {
	/** One entry: the value as it goes into the command and how it looks in the list. */
	record Choice(String value, Icon icon) {
	}

	/** The middle of the top bar. */
	private static final int HEADING = 4;
	/** The free column of the top bar beside Search. */
	private static final int TYPE = 6;

	private final Icon heading;
	private final List<Choice> choices;
	private final Consumer<String> onPick;
	private final Runnable onType;
	private long drawn;

	Picker(ServerPlayer player, String title, Icon heading, List<Choice> choices, Consumer<String> onPick, Runnable onType) {
		super(player, title);
		this.heading = heading;
		this.choices = List.copyOf(choices);
		this.onPick = onPick;
		this.onType = onType;
	}

	@Override
	protected List<Choice> entries() {
		return choices;
	}

	@Override
	protected Icon icon(Choice entry) {
		return entry.icon();
	}

	@Override
	protected void clicked(Choice entry, ClickType click) {
		// As on a board: a click that comes straight after the list is drawn is the tail of a double click.
		if (Tasks.tick() - drawn > Board.SETTLE) {
			onPick.accept(entry.value());
		}
	}

	/** A list that fits on one page needs no search. */
	@Override
	protected boolean searchable() {
		return choices.size() > PAGE;
	}

	@Override
	protected void draw() {
		drawn = Tasks.tick();
		super.draw();
		set(HEADING, heading);
		set(TYPE, Icon.of(Items.NAME_TAG).name("&eType it instead").lore("&7For a value that is not in the list"), onType);
	}
}
