package com.civilcraft.politics;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Party;
import com.civilcraft.world.capitol.Capitol;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** {@code /party}: found one with two friends at the Capitol, or run the one you belong to. */
final class PartyMenu extends Menu {
	private static final double FOUNDER_RANGE = 16;

	PartyMenu(ServerPlayer player) {
		super(player, "&8Party", 4);
		autoRefresh(60);
	}

	@Override
	protected void draw() {
		UUID me = player.getUUID();
		long now = Government.now();
		Party party = Parties.of(me);
		if (party == null) {
			drawOutside(me, now);
		} else {
			drawInside(party, me);
		}
	}

	private void drawOutside(UUID me, long now) {
		int[] slots = Layout.row(1, 1 + (Parties.foundingFor(me, now) == null ? 0 : 1) + (Parties.invitedTo(me, now) == null ? 0 : 1));
		set(slots[0], Icon.of(Items.BANNER.white()).name("&6Found a party").lore("&7Three founders, together at the Capitol", "&7Fee &6" + Txt.num(Parties.FEE) + " &7(paid by you)",
			"&7The nation allows " + Parties.MAX_PARTIES + " parties", "&eClick to start"), this::found);
		Parties.Founding founding = Parties.foundingFor(me, now);
		if (founding != null) {
			set(slots[1], Icon.of(Items.BANNER.lime()).name("&aJoin as a founder").lore("&7" + Citizens.name(founding.leader) + " is founding &f" + founding.name, "&eClick to accept"), () -> {
				Politics.tell(player, Parties.acceptFounding(me, Government.now()), "You are a founder.");
				refresh();
			});
		}
		Party invited = Parties.invitedTo(me, now);
		if (invited != null) {
			set(slots[slots.length - 1], Icon.of(Items.BANNER.lime()).name("&aJoin " + invited.name).lore("&7You were invited", "&eClick to join"), () -> {
				Politics.tell(player, Parties.join(me, Government.now()), "You joined " + invited.name + ".");
				refresh();
			});
		}
		set(4, Icon.of(Items.BOOK).name("&6Registered parties").lore(partyLines()));
	}

	private List<String> partyLines() {
		List<String> lines = new ArrayList<>();
		for (Party party : Parties.all()) {
			lines.add(Parties.tag(party.leader) + " &7" + party.members.size() + " members");
		}
		if (lines.isEmpty()) {
			lines.add("&7None yet");
		}
		return lines;
	}

	private void drawInside(Party party, UUID me) {
		boolean leader = party.leader.equals(me);
		Icon info = Icon.of(Items.BANNER.white()).name(Parties.tag(me)).lore("&7Leader &f" + Citizens.name(party.leader), "&7Members &f" + party.members.size(),
			"&7Fund &6" + Txt.num(Parties.fund(party).balance()),
			party.perk == null ? "&7No perk chosen" : "&7Perk &f" + party.perk.label + (party.perkActive ? " &a(active)" : " &c(unpaid)"));
		if (party.members.size() < Parties.MIN_MEMBERS) {
			info.lore("&cBelow " + Parties.MIN_MEMBERS + " members: dissolved after 3 days");
		}
		set(4, info);
		set(10, Icon.of(Items.PLAYER_HEAD).name("&6Members").lore(leader ? "&eClick a member to remove them" : "&7Who belongs"), () -> new Members(player, party).open());
		set(12, Icon.of(Items.WRITABLE_BOOK).name("&6Invite a player").lore("&7From players online"), () -> invite(party));
		set(14, Icon.of(Items.GOLD_INGOT).name("&6Donate to the fund").lore("&7Pays the perk, filing fees and coups", "&7No refunds"),
			() -> TextInput.askAmount(player, "&8Donate (coins)", "", amount -> {
				Politics.tell(player, Parties.donate(me, amount), "Donated " + Txt.num(amount) + ".");
				open();
			}));
		set(16, Icon.of(Items.ENCHANTED_BOOK).name("&6Party perk").lore(party.perk == null ? "&7None chosen" : "&f" + party.perk.label + " &7: " + party.perk.description,
			"&7Upkeep &6" + Txt.num(PartyPerk.UPKEEP) + " &7a day from the fund", "&7Doubled while a member is Chair", leader ? "&eClick to choose" : "&7The leader chooses"),
			() -> new PerkPick(player).open());
		set(22, Icon.of(Items.BARRIER).name("&cLeave the party").lore("&7You cannot join another for 3 days"),
			() -> Confirm.ask(player, "&8Leave " + party.name, Icon.of(Items.BARRIER).name("&cLeave " + party.name), () -> {
				Politics.tell(player, Parties.leave(me, Government.now()), "You left the party.");
				open();
			}));
	}

	private void found() {
		if (!Capitol.contains(player.level(), player.blockPosition())) {
			Txt.send(player, "&cParties are registered at the Capitol.");
			return;
		}
		TextInput.ask(player, "&8Party name", "", raw -> {
			String name = Parties.normalise(raw);
			String problem = Parties.nameProblem(name);
			if (problem != null) {
				Txt.send(player, "&c" + problem);
				return;
			}
			new ColourPick(player, name).open();
		});
	}

	private void invite(Party party) {
		List<ServerPlayer> options = Tasks.server().getPlayerList().getPlayers().stream()
			.filter(p -> p != player && Parties.of(p.getUUID()) == null).toList();
		PlayerPicker.choose(player, "&8Invite", options, target -> {
			if (Politics.tell(player, Parties.invite(player.getUUID(), target.getUUID(), Government.now()), "Invited " + target.getPlainTextName() + ".")) {
				Txt.send(target, "&aYou were invited to the &f" + party.name + " &aparty. Open /party to join.");
			}
			close();
		});
	}

	/** Picks a colour no other party has, then the two other founders. */
	private static final class ColourPick extends Menu {
		private final String name;

		ColourPick(ServerPlayer player, String name) {
			super(player, "&8Party colour", Layout.height(Parties.COLOURS.size()));
			this.name = name;
		}

		@Override
		protected void draw() {
			int[] slots = Layout.grid(1, Parties.COLOURS.size());
			for (int i = 0; i < slots.length; i++) {
				int index = i;
				Parties.Colour colour = Parties.COLOURS.get(i);
				boolean taken = Parties.colourTaken(i);
				Icon icon = Icon.of(Items.BANNER.white()).name("&#" + String.format("%06x", colour.rgb()) + "[" + name + "]")
					.lore(taken ? "&cTaken by another party" : "&e" + colour.name());
				if (taken) {
					set(slots[i], icon);
				} else {
					set(slots[i], icon, () -> founders(index));
				}
			}
		}

		private void founders(int colour) {
			List<ServerPlayer> nearby = player.level().players().stream()
				.filter(p -> p != player && p.distanceToSqr(player) <= FOUNDER_RANGE * FOUNDER_RANGE && Parties.of(p.getUUID()) == null)
				.map(p -> (ServerPlayer) p).toList();
			Set<UUID> picked = new LinkedHashSet<>();
			PlayerPicker.select(player, "&8Two founders within " + (int) FOUNDER_RANGE + " blocks", nearby, picked,
				Icon.of(Items.CONCRETE.lime()).name("&aSend the request").lore("&7Both must accept within 2 minutes"), () -> {
					String problem = Parties.startFounding(player.getUUID(), name, colour, picked, Government.now());
					if (!Politics.tell(player, problem, "Request sent. The party is registered once both accept.")) {
						return;
					}
					for (UUID id : picked) {
						ServerPlayer founder = Tasks.server().getPlayerList().getPlayer(id);
						if (founder != null) {
							Txt.send(founder, "&f" + player.getPlainTextName() + " &aasks you to found the &f" + name + " &aparty. Open /party to accept.");
						}
					}
					close();
				});
		}
	}

	private static final class Members extends PagedMenu<UUID> {
		private final Party party;

		Members(ServerPlayer player, Party party) {
			super(player, "&8Members");
			this.party = party;
		}

		@Override
		protected List<UUID> entries() {
			return new ArrayList<>(party.members);
		}

		@Override
		protected Icon icon(UUID member) {
			return Icon.of(Items.PLAYER_HEAD).name("&f" + Citizens.name(member)).lore(member.equals(party.leader) ? "&6Leader" : "&7Member");
		}

		@Override
		protected void clicked(UUID member, ClickType click) {
			if (!party.leader.equals(player.getUUID()) || member.equals(player.getUUID())) {
				return;
			}
			Confirm.ask(player, "&8Remove " + Citizens.name(member), Icon.of(Items.BARRIER).name("&cRemove " + Citizens.name(member)).lore("&7They cannot join another party for 3 days"),
				() -> {
					Politics.tell(player, Parties.kick(player.getUUID(), member, Government.now()), "Removed.");
					open();
				});
		}
	}

	private static final class PerkPick extends PagedMenu<PartyPerk> {
		PerkPick(ServerPlayer player) {
			super(player, "&8Party perk");
		}

		@Override
		protected List<PartyPerk> entries() {
			return Arrays.asList(PartyPerk.values());
		}

		@Override
		protected Icon icon(PartyPerk perk) {
			Party party = Parties.of(player.getUUID());
			boolean mine = party != null && party.perk == perk;
			Icon icon = Icon.of(Items.ENCHANTED_BOOK).name((mine ? "&a" : "&6") + perk.label).lore("&f" + perk.description, "&7Doubled while a member is Chair",
				"&7Fund &6" + Txt.num(party == null ? 0 : Treasury.account("party:" + party.id).balance()), "&eClick to choose");
			return mine ? icon.glint() : icon;
		}

		@Override
		protected void clicked(PartyPerk perk, ClickType click) {
			Politics.tell(player, Parties.pickPerk(player.getUUID(), perk, Government.now()), perk.label + " is your perk.");
			refresh();
		}
	}
}
