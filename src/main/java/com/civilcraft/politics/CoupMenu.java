package com.civilcraft.politics;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Party;
import com.civilcraft.world.station.Station;
import eu.pb4.sgui.api.ClickType;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** Starting a coup at the monument: name the conspirators from the players beside you, then pay. */
final class CoupMenu extends PagedMenu<ServerPlayer> {
	static final double GATHER_RANGE = 32;

	private final Station station;
	private final Set<UUID> picked = new LinkedHashSet<>();
	private boolean fromFund;

	CoupMenu(ServerPlayer player, Station station) {
		super(player, "&8Seize the Capitol", 5);
		this.station = station;
	}

	@Override
	protected List<ServerPlayer> entries() {
		return Tasks.server().getPlayerList().getPlayers().stream()
			.filter(p -> p != player && p.level() == player.level() && p.distanceToSqr(station.anchor()) <= GATHER_RANGE * GATHER_RANGE).toList();
	}

	@Override
	protected Icon icon(ServerPlayer other) {
		Icon icon = Icon.of(Items.PLAYER_HEAD).name("&f" + other.getPlainTextName()).lore(picked.contains(other.getUUID()) ? "&aIn your party" : "&7Click to add");
		return picked.contains(other.getUUID()) ? icon.glint() : icon;
	}

	@Override
	protected void clicked(ServerPlayer other, ClickType click) {
		if (!picked.remove(other.getUUID())) {
			picked.add(other.getUUID());
		}
		refresh();
	}

	@Override
	protected void draw() {
		super.draw();
		int base = (getHeight() - 1) * 9;
		String kind = Coup.isRevolution() ? "Revolution" : "Coup";
		long fee = Coup.fee();
		Party party = Parties.of(player.getUUID());
		boolean fundCovers = party != null && Parties.fund(party).balance() >= fee;
		set(base + 1, Icon.of(Items.NETHER_STAR).name("&c" + kind).lore("&7Costs &6" + Txt.num(fee) + " &7(lost if it fails)",
			"&7Needs " + Coup.partySize() + " players including you, all here",
			"&7Hold the ring with two of you for &f" + Txt.time(Coup.HOLD_MS / 1000) + " &7inside &f" + Txt.time(Coup.WINDOW_MS / 1000),
			"&7Selected &f" + (picked.size() + 1) + "&7 of " + Coup.partySize()));
		if (fundCovers) {
			set(base + 7, Icon.of(Items.GOLD_INGOT).name(fromFund ? "&aPaying from the party fund" : "&7Paying from your purse").lore("&eClick to switch"), () -> {
				fromFund = !fromFund;
				refresh();
			});
		}
		set(base + 6, Icon.of(Items.TNT).name("&c&lBegin the " + kind.toLowerCase()).lore("&7This announces it to the whole server"), this::begin);
	}

	private void begin() {
		Set<UUID> members = new LinkedHashSet<>(picked);
		members.add(player.getUUID());
		Confirm.ask(player, "&8Begin the " + (Coup.isRevolution() ? "revolution" : "coup"), Icon.of(Items.TNT).name("&cSeize the Capitol")
			.lore("&7" + members.size() + " conspirators, &6" + Txt.num(Coup.fee()) + " &7coins"), () -> {
				for (UUID id : members) {
					ServerPlayer member = Tasks.server().getPlayerList().getPlayer(id);
					if (member == null || member.level() != player.level() || member.distanceToSqr(station.anchor()) > GATHER_RANGE * GATHER_RANGE) {
						Txt.send(player, "&cEveryone must be online and within " + (int) GATHER_RANGE + " blocks.");
						return;
					}
				}
				String problem = Coup.start(player.getUUID(), members, station.pos, fromFund, Government.now());
				if (problem != null) {
					Txt.send(player, "&c" + problem);
					return;
				}
				CoupEvent.announceStart(Coup.current());
			});
	}
}
