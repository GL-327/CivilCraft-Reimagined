package com.civilcraft.items.pet;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.items.pet.Pets.Entry;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The pets menu: click a pet to call it out or send it home, shift-click to take it back as an item. */
final class PetMenu extends PagedMenu<Integer> {
	private PetMenu(ServerPlayer player) {
		super(player, "&8Pets");
	}

	static void open(ServerPlayer player) {
		new PetMenu(player).open();
	}

	/** Places in the roster, leaving out any pet this version no longer has. */
	@Override
	protected List<Integer> entries() {
		Pets.Data data = Pets.data(player);
		List<Integer> shown = new ArrayList<>();
		for (int i = 0; i < data.pets.size() && i < Pets.ROSTER_LIMIT; i++) {
			if (PetTable.find(data.pets.get(i).id) != null) {
				shown.add(i);
			}
		}
		return shown;
	}

	@Override
	protected Icon icon(Integer index) {
		Pets.Data data = Pets.data(player);
		Entry entry = data.pets.get(index);
		Pet pet = PetTable.find(entry.id);
		List<String> lore = Pets.describe(pet, entry.level(), entry.xp);
		boolean active = data.active == index;
		lore.add(active ? "&aOut now. Click to send home" : "&eClick to call out");
		Icon icon = Icon.of(Pets.stack(entry.id, entry.xp)).name((active ? "&a" : "&e") + pet.name() + (active ? " &7(out)" : ""));
		return (active ? icon.glint() : icon).lore(lore);
	}

	@Override
	protected void clicked(Integer index, ClickType click) {
		if (click.shift) {
			Pets.withdraw(player, index);
		} else {
			Pets.activate(player, Pets.data(player).active == index ? -1 : index);
		}
		refresh();
	}

	@Override
	protected String emptyText() {
		return "&7No pets yet";
	}

	@Override
	protected void draw() {
		super.draw();
		set(2, Icon.of(Items.LEAD).name("&aAdd pets from your pack").lore("&7Every pet item you carry", "&7joins your pets here."), () -> {
			Pets.addFromPack(player);
			refresh();
		});
		set(4, Icon.of(Items.PAPER).name("&6Pets").lore("&eClick: call out or send home", "&eShift-click: take back as an item",
			"&7Pets gain XP from your skills.", "&7Right-click a pet item to add it here."));
	}
}
