package com.civilcraft.politics;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Petition;
import com.civilcraft.politics.State.Poll;
import eu.pb4.sgui.api.ClickType;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** Petitions, impeachment votes and fine appeals: sign, vote yes with a left click and no with a right click. */
final class ImpeachMenu extends Menu {

	ImpeachMenu(ServerPlayer player) {
		super(player, "&8Impeachment and votes", 4);
		autoRefresh(40);
	}

	@Override
	protected void draw() {
		Office[] offices = Office.values();
		int[] top = Layout.row(1, offices.length);
		for (int i = 0; i < top.length; i++) {
			Office office = offices[i];
			set(top[i], officeIcon(office), click -> clickedOffice(office, click));
		}
		List<Poll> appeals = Government.state().polls.stream().filter(p -> p.kind == Poll.Kind.APPEAL).limit(Layout.PER_ROW).toList();
		int[] below = Layout.row(2, appeals.size());
		for (int i = 0; i < below.length; i++) {
			Poll poll = appeals.get(i);
			set(below[i], pollIcon(poll, Icon.of(Items.PAPER).name("&6" + Polls.describe(poll))), click -> vote(poll, click));
		}
	}

	private Icon officeIcon(Office office) {
		long now = Government.now();
		UUID holder = Government.holder(office);
		Icon icon = Icon.of(Items.TNT).name("&6Impeach the " + office.title)
			.lore(holder == null ? "&7Nobody holds this office" : "&7Holder &f" + Citizens.name(holder));
		Poll poll = Impeachment.poll(office);
		Petition petition = Impeachment.petition(office);
		if (poll != null) {
			return pollIcon(poll, icon);
		}
		if (petition != null) {
			boolean signed = petition.signers.contains(player.getUUID());
			return icon.lore("&7Petition: &f" + Impeachment.count(petition, now) + "&7 of &f" + Impeachment.needed(office, now) + " &7signatures",
				"&7Runs out in &f" + Txt.time((petition.opened + Config.get().impeachPetitionDays * Government.DAY - now) / 1000),
				signed ? "&aYou signed" : "&eClick to sign");
		}
		return icon.lore("&7Needs &f" + Impeachment.signaturePercent(office) + "% &7of active players to sign,",
			"&7then a 24 hour vote: &f" + Impeachment.yesPercent(office) + "% &7yes, &f" + Impeachment.turnoutPercent(office) + "% &7turnout",
			"&7A petition costs &6" + Txt.num(Config.get().impeachPetitionCost), "&eClick to open one");
	}

	private Icon pollIcon(Poll poll, Icon icon) {
		long now = Government.now();
		UUID me = player.getUUID();
		String mine = poll.yes.contains(me) ? "&aYou voted yes" : poll.no.contains(me) ? "&cYou voted no" : "&7You have not voted";
		return icon.lore("&eVote open: &f" + Txt.time((poll.end - now) / 1000) + " &7left", "&7" + (poll.yes.size() + poll.no.size()) + " votes cast",
			"&7Needs &f" + poll.needPct + "% &7yes and &f" + poll.turnoutPct + "% &7turnout", mine, "&eLeft click: yes, right click: no").glint();
	}

	private void clickedOffice(Office office, ClickType click) {
		UUID me = player.getUUID();
		long now = Government.now();
		Poll poll = Impeachment.poll(office);
		if (poll != null) {
			vote(poll, click);
		} else if (Impeachment.petition(office) != null) {
			Politics.tell(player, Impeachment.sign(me, office, now), "You signed the petition.");
			refresh();
		} else {
			Confirm.ask(player, "&8Petition", Icon.of(Items.TNT).name("&6Petition to impeach the " + office.title)
				.lore("&7Costs &6" + Txt.num(Config.get().impeachPetitionCost) + " &7and cannot be refunded"), () -> {
					Politics.tell(player, Impeachment.open(me, office, Government.now()), "Petition opened.");
				});
		}
	}

	private void vote(Poll poll, ClickType click) {
		if (!click.isLeft && !click.isRight) {
			return;
		}
		Politics.tell(player, Polls.vote(player.getUUID(), poll.id, click.isLeft, Government.now()), "Vote recorded: " + (click.isLeft ? "yes" : "no") + ".");
		refresh();
	}
}
