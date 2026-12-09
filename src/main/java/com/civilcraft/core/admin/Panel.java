package com.civilcraft.core.admin;

import com.civilcraft.core.gui.Icon;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * What can come next at one point of a command: a button for each word or value and Run when the command is
 * complete as it stands. The panel of a group is also where a command reports back: what the last one said shows
 * in the middle of the top bar.
 */
final class Panel extends Board {
	/** As much of a command line as the title of a chest has room for. */
	private static final int TITLE = 30;

	private @Nullable Outcome last;

	Panel(ServerPlayer player, String line, Icon heading, List<Button> buttons) {
		super(player, title(line), heading, buttons);
	}

	/** A command line as the title of a chest. When the whole does not fit, the end of it is what shows. */
	static String title(String line) {
		return "&8/" + Words.plain(Words.tail(line, TITLE));
	}

	/** Takes what a command said. {@code show} brings the panel back to the front with it. */
	void report(Outcome outcome, boolean show) {
		last = outcome;
		if (show) {
			show();
		}
	}

	/** Brings the panel to the front, whether or not it is the screen the player is looking at. */
	void show() {
		if (isOpen()) {
			refresh();
		} else {
			open();
		}
	}

	@Override
	protected @Nullable Icon heading() {
		if (last == null) {
			return super.heading();
		}
		return Icon.of(last.ok() ? Items.WOOL.lime() : Items.WOOL.red())
			.name(last.ok() ? "&aThe last command ran" : "&cThe last command failed")
			.lore(last.lore());
	}
}
