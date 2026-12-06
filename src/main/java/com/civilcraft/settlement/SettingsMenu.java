package com.civilcraft.settlement;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;

/** Name colour and who may invite. Mayor only. */
final class SettingsMenu extends Menu {
	private final Settlement settlement;

	private SettingsMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8Settings of " + settlement.name, 3);
		this.settlement = settlement;
	}

	static void open(ServerPlayer player, Settlement settlement) {
		if (settlement.role(player.getUUID()) == Role.MAYOR) {
			new SettingsMenu(player, settlement).open();
		}
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		backButton(22);
		closeButton(26);
		DyeColor dye = DyeColor.byName(settlement.color, DyeColor.WHITE);
		set(11, Icon.of(Items.BANNER.pick(dye)).name("&eName colour").lore("&7Now: " + ClaimRules.coloured(settlement), "", "&aClick for the next colour"), () -> {
			settlement.color = DyeColor.byId((dye.getId() + 1) % DyeColor.values().length).getName();
			Settlements.changed();
			Tags.refreshAll();
			refresh();
		});
		set(15, Icon.of(Items.WRITABLE_BOOK).name("&eWho may invite").lore("&7Now: &f" + settlement.invites.label, "", "&aClick to change"), () -> {
			settlement.invites = settlement.invites.next();
			Settlements.changed();
			refresh();
		});
	}
}
