package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Candidate;
import com.civilcraft.records.Records;
import eu.pb4.sgui.api.ClickType;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The secret ballot: one Chair and one Judge candidate, changeable until voting ends. */
final class BallotMenu extends PagedMenu<Candidate> {
	BallotMenu(ServerPlayer player) {
		super(player, "&8Ballot", 5);
		autoRefresh(100);
	}

	@Override
	protected List<Candidate> entries() {
		return Government.state().candidates;
	}

	@Override
	protected List<Tab<Candidate>> tabs() {
		return List.of(
			new Tab<>(Icon.of(Items.GOLDEN_HELMET).name("&6Chair").lore("&7Choose the Chair; the runner-up", "&7becomes Vice Chair"), c -> c.office == Office.CHAIR),
			new Tab<>(Icon.of(Items.BOOK).name("&6Judge"), c -> c.office == Office.JUDGE));
	}

	@Override
	protected Icon icon(Candidate candidate) {
		boolean mine = candidate.id.equals(Election.ballot(player.getUUID(), candidate.office));
		Icon icon = Icon.of(Items.PLAYER_HEAD).name("&f" + Citizens.name(candidate.id))
			.lore("&7Playtime &f" + Txt.time(Citizens.playMs(candidate.id) / 1000));
		String tag = Parties.tag(candidate.id);
		if (!tag.isEmpty()) {
			icon.lore("&7Party " + tag);
		}
		icon.lore(mine ? "&aYour vote. Click another to change it." : "&eClick to vote", "&8Ballots are secret. " + Txt.time(Election.timeLeft(Government.now()) / 1000) + " left.");
		return mine ? icon.glint() : icon;
	}

	@Override
	protected void clicked(Candidate candidate, ClickType click) {
		String problem = Election.vote(player.getUUID(), candidate.office, candidate.id, Government.now());
		if (problem == null) {
			Records.vote(player);
			Txt.actionBar(player, "&aVote cast for " + Citizens.name(candidate.id));
		} else {
			Txt.send(player, "&c" + problem);
		}
		refresh();
	}
}
