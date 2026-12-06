package com.civilcraft.politics;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Candidate;
import com.civilcraft.politics.State.Party;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Signing the podium book: file to stand for Chair or Judge, paying the fee yourself or from the party fund. */
final class NominationMenu extends Menu {
	NominationMenu(ServerPlayer player) {
		super(player, "&8Nominations", 3);
		autoRefresh(100);
	}

	@Override
	protected void draw() {
		fill(Icon.filler());
		slot(11, Office.CHAIR, Items.GOLDEN_HELMET);
		slot(15, Office.JUDGE, Items.BOOK);
		set(13, Icon.of(Items.WRITABLE_BOOK).name("&6Candidates")
			.lore(candidateLines()).lore("&7Nominations close in &f" + Txt.time(Election.timeLeft(Government.now()) / 1000)));
		backButton(18);
		closeButton(26);
	}

	private void slot(int slot, Office office, Item item) {
		long fee = Election.fee(office);
		String problem = Election.candidateProblem(player.getUUID(), office, Government.now());
		Party party = Parties.of(player.getUUID());
		boolean fund = party != null && Parties.fund(party).balance() >= fee;
		Icon icon = Icon.of(item).name("&6Stand for " + office.title).lore("&7Filing fee &6" + Txt.num(fee) + " &7to the Treasury");
		if (problem != null) {
			set(slot, icon.lore("&c" + problem));
			return;
		}
		icon.lore("&eLeft click: pay yourself");
		if (fund) {
			icon.lore("&eRight click: pay from the " + party.name + " fund");
		}
		set(slot, icon, click -> {
			String partyId = click.isRight && fund ? party.id : null;
			Confirm.ask(player, "&8File as " + office.title, Icon.of(item).name("&6Stand for " + office.title)
				.lore("&7Fee &6" + Txt.num(fee) + (partyId == null ? "" : " &7from the party fund")), () -> {
					Politics.tell(player, Election.file(player.getUUID(), office, partyId, Government.now()), "You are a candidate for " + office.title + ".");
				});
		});
	}

	private List<String> candidateLines() {
		List<String> lines = new ArrayList<>();
		for (Candidate candidate : Government.state().candidates) {
			lines.add("&7" + candidate.office.title + " &f" + Citizens.name(candidate.id));
		}
		if (lines.isEmpty()) {
			lines.add("&7Nobody has filed yet");
		}
		lines.add("&7Treasury &6" + Txt.num(Treasury.national().balance()));
		return lines;
	}
}
