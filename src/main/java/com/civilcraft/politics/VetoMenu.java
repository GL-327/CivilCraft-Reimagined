package com.civilcraft.politics;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Decision;
import eu.pb4.sgui.api.ClickType;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The Vice Chair's veto: the Chair's decisions from the last 24 hours. One veto a term. */
final class VetoMenu extends PagedMenu<Decision> {
	VetoMenu(ServerPlayer player) {
		super(player, "&8Veto", 4);
	}

	@Override
	protected List<Decision> entries() {
		return Decisions.vetoable(Government.now());
	}

	@Override
	protected Icon icon(Decision decision) {
		long left = Government.DAY - (Government.now() - decision.time);
		return Icon.of(Items.SHIELD).name("&f" + decision.text).lore("&7" + decision.kind.name().toLowerCase() + " decision",
			"&7Can be vetoed for &f" + Txt.time(left / 1000), "&eClick to veto");
	}

	@Override
	protected void clicked(Decision decision, ClickType click) {
		Confirm.ask(player, "&8Veto", Icon.of(Items.SHIELD).name("&6Veto: " + decision.text).lore("&7You have one veto a term"),
			() -> Politics.tell(player, Powers.veto(player.getUUID(), decision.id, Government.now()), "Vetoed."));
	}
}
