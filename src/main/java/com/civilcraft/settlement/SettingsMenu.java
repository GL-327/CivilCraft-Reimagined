package com.civilcraft.settlement;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;

/** Name colour, who may invite and paid settlement rename. Mayor only. */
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
		DyeColor dye = DyeColor.byName(settlement.color, DyeColor.WHITE);
		set(10, Icon.of(Items.BANNER.pick(dye)).name("&eName colour").lore("&7Now: " + ClaimRules.coloured(settlement), "", "&aClick for the next colour"), () -> {
			settlement.color = DyeColor.byId((dye.getId() + 1) % DyeColor.values().length).getName();
			Settlements.changed();
			Tags.refreshAll();
			refresh();
		});
		long fee = Config.get().settlementRenameFee;
		set(13, Icon.of(Items.NAME_TAG).name("&eRename settlement")
			.lore("&7Now: &f" + settlement.name, "&7Fee: &6" + Txt.num(fee) + " coins", "", "&aClick to enter a new name"), () ->
			TextInput.ask(player, "&8Rename settlement", settlement.name, next -> {
				String problem = Settlements.rename(settlement, player, next);
				Txt.send(player, problem != null ? "&c" + problem : "&aRenamed settlement to &f" + settlement.name + "&a.");
				open(player, settlement);
			}));
		set(16, Icon.of(Items.WRITABLE_BOOK).name("&eWho may invite").lore("&7Now: &f" + settlement.invites.label, "", "&aClick to change"), () -> {
			settlement.invites = settlement.invites.next();
			Settlements.changed();
			refresh();
		});
	}
}
