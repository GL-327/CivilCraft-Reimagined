package com.civilcraft.settlement;

import com.civilcraft.core.Tasks;
import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Members with their roles, and for each rank what you can do to them. Also the list of invitations for someone with no settlement. */
final class MembersMenu extends PagedMenu<UUID> {
	private final Settlement settlement;

	private MembersMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8Members of " + settlement.name);
		this.settlement = settlement;
	}

	static void open(ServerPlayer player, Settlement settlement) {
		new MembersMenu(player, settlement).open();
	}

	@Override
	protected List<UUID> entries() {
		return settlement.members.keySet().stream()
			.sorted(Comparator.comparing((UUID id) -> settlement.role(id)).thenComparing(Settlements::nameOf))
			.toList();
	}

	@Override
	protected Icon icon(UUID member) {
		Role role = settlement.role(member);
		boolean online = Tasks.server().getPlayerList().getPlayer(member) != null;
		Role mine = settlement.role(player.getUUID());
		List<String> lines = new ArrayList<>();
		lines.add("&7" + role.label + (online ? " &8| &aonline" : " &8| &7offline"));
		lines.add("&7Joined &f" + Txt.time((System.currentTimeMillis() - settlement.members.get(member).joined) / 1000) + " &7ago");
		if (mine == Role.MAYOR && role != Role.MAYOR) {
			lines.add("");
			lines.add("&aLeft click: " + (role == Role.STEWARD ? "make member" : "make steward"));
			lines.add("&aRight click: remove");
			lines.add("&aShift + left click: hand over the settlement");
		} else if (mine == Role.STEWARD && role == Role.MEMBER) {
			lines.add("");
			lines.add("&aRight click: remove");
		}
		Item head = switch (role) {
			case MAYOR -> Items.GOLDEN_HELMET;
			case STEWARD -> Items.IRON_HELMET;
			case MEMBER -> Items.LEATHER_HELMET;
		};
		return Icon.of(head).name("&e" + Settlements.nameOf(member)).lore(lines);
	}

	@Override
	protected void clicked(UUID member, ClickType click) {
		Role role = settlement.role(member);
		Role mine = settlement.role(player.getUUID());
		if (mine == null || role == null || role == Role.MAYOR) {
			return;
		}
		String name = Settlements.nameOf(member);
		if (click.isRight && mine.atLeast(Role.STEWARD)) {
			Confirm.ask(player, "&4Remove " + name + "?", Icon.of(Items.BARRIER).name("&cRemove " + name), () -> report(TownActions.kick(settlement, player, member)));
		} else if (click.isLeft && click.shift && mine == Role.MAYOR) {
			Confirm.ask(player, "&4Hand over to " + name + "?", Icon.of(Items.GOLDEN_HELMET).name("&6Make " + name + " Mayor").lore("&7You become a steward."),
				() -> report(TownActions.transfer(settlement, player, member)));
		} else if (click.isLeft && mine == Role.MAYOR) {
			report(TownActions.setSteward(settlement, player, member, role != Role.STEWARD));
			refresh();
		}
	}

	@Override
	protected void draw() {
		super.draw();
		if (settlement.canInvite(player.getUUID())) {
			set(4, Icon.of(Items.WRITABLE_BOOK).name("&a+ Invite Player").lore("&7Pick an online player from a list."),
				() -> TownMenu.openInvitePicker(player, settlement, () -> open(player, settlement)));
		}
	}

	private void report(String problem) {
		if (problem != null) {
			Txt.send(player, "&c" + problem);
		}
	}

	/** For a player who belongs to no settlement: who has invited them. */
	static void openInvites(ServerPlayer player) {
		new Invites(player).open();
	}

	private static final class Invites extends PagedMenu<Settlement> {
		Invites(ServerPlayer player) {
			super(player, "&8Settlement invitations");
		}

		@Override
		protected List<Settlement> entries() {
			return Settlements.invitesFor(player.getUUID());
		}

		@Override
		protected Icon icon(Settlement settlement) {
			return Icon.of(Items.WRITABLE_BOOK).name("&e" + settlement.name)
				.lore("&7" + settlement.tierInfo().name() + " &8| &7" + settlement.members.size() + " members", "", "&aClick to join");
		}

		@Override
		protected void clicked(Settlement settlement, ClickType click) {
			String problem = TownActions.join(settlement, player);
			if (problem != null) {
				Txt.send(player, "&c" + problem);
			} else {
				TownMenu.open(player, settlement);
			}
		}
	}
}
