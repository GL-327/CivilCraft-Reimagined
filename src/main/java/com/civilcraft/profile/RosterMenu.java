package com.civilcraft.profile;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.level.PlayerLevels;
import eu.pb4.sgui.api.ClickType;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** Everyone online, as heads. Clicking one opens that player's file. */
final class RosterMenu extends PagedMenu<ServerPlayer> {
	private RosterMenu(ServerPlayer player) {
		super(player, "&8People on site");
	}

	static void open(ServerPlayer player) {
		new RosterMenu(player).open();
	}

	@Override
	protected List<ServerPlayer> entries() {
		return Tasks.server().getPlayerList().getPlayers().stream()
			.sorted(Comparator.comparing((ServerPlayer p) -> p != player).thenComparing(ServerPlayer::getPlainTextName, String.CASE_INSENSITIVE_ORDER))
			.toList();
	}

	@Override
	protected Icon icon(ServerPlayer entry) {
		return Icon.of(ProfileMenu.head(entry)).name("&f" + entry.getPlainTextName()).lore(
			"&7File level " + ProfileView.COLOUR + PlayerLevels.level(entry),
			"",
			entry == player ? "&eClick to read your own file" : "&eClick to read their file");
	}

	@Override
	protected void clicked(ServerPlayer entry, ClickType click) {
		if (entry.hasDisconnected()) {
			Txt.send(player, "&7" + entry.getPlainTextName() + " has left the site.");
			refresh();
			return;
		}
		ProfileMenu.open(player, entry);
	}

	@Override
	protected boolean searchable() {
		return true;
	}

	@Override
	protected String emptyText() {
		return "&7Nobody else is here";
	}
}
