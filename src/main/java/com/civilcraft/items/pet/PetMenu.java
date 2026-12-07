package com.civilcraft.items.pet;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.items.pet.Pets.Entry;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The pets menu: click a pet to call it out or send it home, shift-click to take it back as an item. */
final class PetMenu extends Menu {
	private PetMenu(ServerPlayer player) {
		super(player, "&8Pets", 5);
	}

	static void open(ServerPlayer player) {
		new PetMenu(player).open();
	}

	@Override
	protected void draw() {
		Pets.Data data = Pets.data(player);
		for (int i = 0; i < data.pets.size() && i < Pets.ROSTER_LIMIT; i++) {
			Entry entry = data.pets.get(i);
			Pet pet = PetTable.find(entry.id);
			if (pet == null) {
				continue;
			}
			int index = i;
			List<String> lore = Pets.describe(pet, entry.level(), entry.xp);
			boolean active = data.active == i;
			lore.add(active ? "&aOut now. Click to send home" : "&eClick to call out");
			Icon icon = Icon.of(Pets.stack(entry.id, entry.xp)).name((active ? "&a" : "&e") + pet.name() + (active ? " &7(out)" : ""));
			set(i, (active ? icon.glint() : icon).lore(lore), click -> {
				if (click.shift) {
					Pets.withdraw(player, index);
				} else {
					Pets.activate(player, active ? -1 : index);
				}
				refresh();
			});
		}
		if (data.pets.isEmpty()) {
			set(22, Icon.of(Items.BARRIER).name("&7No pets yet").lore("&7Right-click a pet item to add it here."));
		}
		backButton(36);
		set(40, Icon.of(Items.PAPER).name("&6Pets").lore("&eClick: call out or send home", "&eShift-click: take back as an item", "&7Pets gain XP from your skills."));
		closeButton(44);
	}
}
