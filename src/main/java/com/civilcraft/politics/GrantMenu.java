package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.gui.TextInput;
import com.civilcraft.core.text.Txt;
import com.civilcraft.economy.Treasury;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import eu.pb4.sgui.api.ClickType;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The Chair picks a settlement and an amount from the Treasury. The rules are in {@link Powers#grant}. */
final class GrantMenu extends PagedMenu<Settlement> {
	GrantMenu(ServerPlayer player) {
		super(player, "&8Settlement grants");
	}

	@Override
	protected List<Settlement> entries() {
		return Settlements.all().stream().sorted(Comparator.comparing(settlement -> settlement.name, String.CASE_INSENSITIVE_ORDER)).toList();
	}

	@Override
	protected Icon icon(Settlement settlement) {
		return Icon.of(Items.CAMPFIRE).name("&e" + settlement.name).lore(
			"&7Tier &f" + settlement.tier + " &8| &7" + settlement.members.size() + (settlement.members.size() == 1 ? " member" : " members"),
			"&7Its treasury holds &6" + Txt.num(Treasury.account(settlement.treasuryId()).balance()),
			"&7The national one holds &6" + Txt.num(Treasury.national().balance()), "",
			"&7One grant a settlement a week, and all of a", "&7week's grants under a tenth of the Treasury.", "", "&eClick to give a grant");
	}

	@Override
	protected String emptyText() {
		return "&7No settlement has been founded yet";
	}

	@Override
	protected void clicked(Settlement settlement, ClickType click) {
		TextInput.askAmount(player, "&8Grant to " + settlement.name, "1000", amount -> {
			Politics.tell(player, Powers.grant(player.getUUID(), settlement.id, amount, Government.now()),
				Txt.num(amount) + " coins went to " + settlement.name + ".");
			open();
		});
	}
}
