package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Treasury;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The Chair picks a settlement and an amount from the Treasury. The rules are in {@link Powers#grant}. */
final class GrantMenu extends Menu {
	private static final int SHOWN = 36;

	GrantMenu(ServerPlayer player) {
		super(player, "&8Settlement grants", 6);
	}

	@Override
	protected void draw() {
		set(4, Icon.of(Items.GOLD_INGOT).name("&6Treasury: &f" + Txt.num(Treasury.national().balance()))
			.lore("&7One grant a settlement a week.", "&7All grants of a week together stay under", "&7a tenth of the Treasury."));
		List<Settlement> all = Settlements.all();
		for (int i = 0; i < Math.min(SHOWN, all.size()); i++) {
			Settlement settlement = all.get(i);
			set(9 + i, Icon.of(Items.CAMPFIRE).name("&e" + settlement.name).lore(
				"&7Tier &f" + settlement.tier + " &8| &7" + settlement.members.size() + (settlement.members.size() == 1 ? " member" : " members"),
				"&7Its treasury holds &6" + Txt.num(Treasury.account(settlement.treasuryId()).balance()), "", "&eClick to give a grant"), () -> ask(settlement));
		}
		if (all.isEmpty()) {
			set(22, Icon.of(Items.PAPER).name("&7No settlement has been founded yet"));
		}
	}

	private void ask(Settlement settlement) {
		TextInput.askAmount(player, "&8Grant to " + settlement.name, "1000", amount -> {
			Politics.tell(player, Powers.grant(player.getUUID(), settlement.id, amount, Government.now()),
				Txt.num(amount) + " coins went to " + settlement.name + ".");
			open();
		});
	}
}
