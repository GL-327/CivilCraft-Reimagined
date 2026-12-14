package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.ActivePerk;
import eu.pb4.sgui.api.ClickType;
import java.util.Arrays;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The twelve National Perks: click to switch one on or off if you hold the office that may. */
final class PerkMenu extends PagedMenu<Perk> {
	PerkMenu(ServerPlayer player) {
		super(player, "&8National Perks");
		autoRefresh(40);
	}

	@Override
	protected List<Perk> entries() {
		return Arrays.asList(Perk.values());
	}

	@Override
	protected Icon icon(Perk perk) {
		boolean on = Perks.isActive(perk);
		Icon icon = Icon.of(on ? Items.ENCHANTED_BOOK : Items.BOOK).name((on ? "&a" : "&7") + perk.label)
			.lore("&f" + perk.description, "&7Upkeep &6" + Txt.num(perk.upkeep) + " &7a day from the Treasury");
		for (ActivePerk active : Government.state().perks) {
			if (active.perk == perk && active.viceSlot) {
				icon.lore("&7In the Vice Chair's slot");
			}
		}
		Long changed = Government.state().perkChanged.get(perk.name());
		long wait = changed == null ? 0 : Government.DAY - (Government.now() - changed);
		if (wait > 0) {
			icon.lore("&8Can switch again in " + Txt.time(wait / 1000));
		}
		icon.lore(on ? "&eClick to switch off" : Perks.active().size() < Perks.capacity() ? "&eClick to switch on" : "&7Every slot is in use",
			"&8" + Perks.active().size() + " of " + Perks.capacity() + " slots used" + (Government.viceChair() != null ? ", one is the Vice Chair's" : ""));
		return on ? icon.glint() : icon;
	}

	@Override
	protected void clicked(Perk perk, ClickType click) {
		long now = Government.now();
		boolean on = Perks.isActive(perk);
		String problem = on ? Perks.deactivate(player.getUUID(), perk, now) : Perks.activate(player.getUUID(), perk, now);
		Politics.tell(player, problem, perk.label + (on ? " is off." : " is on."));
		refresh();
	}
}
