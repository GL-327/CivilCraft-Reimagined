package com.civilcraft.world.tunnel;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The tunnel at a copy's point of entry: on down, back up, or all the way back to the site. */
final class CopyGateMenu extends Menu {
	private final int copy;

	CopyGateMenu(ServerPlayer player, int copy) {
		super(player, "&bCopy " + copy, 3);
		this.copy = copy;
	}

	@Override
	protected void draw() {
		if (copy < Depth.LAST_OPEN) {
			set(11, Icon.of(Items.ENDER_EYE).name("&bOn down").lore("&7To copy " + (copy + 1), "&7Fidelity &f" + Depth.fidelity(copy + 1) + "%", "", "&eClick to go"),
				() -> go(copy + 1));
		} else if (copy == Depth.LAST_OPEN && CopyWorlds.mayEnter(player, Depth.HEAVEN)) {
			set(11, Icon.of(Items.NETHER_STAR).name("&dOn down").lore("&7To copy 101", "&8The system has no readings for it.", "&8It lets you through anyway.", "",
				"&eClick to go"), () -> go(Depth.HEAVEN));
		} else if (copy == Depth.LAST_OPEN) {
			set(11, Icon.of(Items.BARRIER).name("&cThe system stops here").lore("&7It will not open copy 101.", "&7Its readings say the ground there",
				"&7could not be crossed.", "", "&8That is what it says, at least."));
		} else {
			set(11, Icon.of(Items.BARRIER).name("&7It goes no further").lore("&8There is nothing past this one."));
		}
		set(13, Icon.of(Items.COMPASS).name("&bCopy " + copy).lore(Depth.heaven(copy) ? "&dNot a copy of this world" : "&7Fidelity &f" + Depth.fidelity(copy) + "%",
			"&7Deepest you have walked: &f" + CopyWorlds.deepest(player)));
		set(15, Icon.of(Items.ENDER_PEARL).name("&aBack up").lore(copy > 1 ? "&7To copy " + (copy - 1) : "&7To the site", "", "&eClick to go"),
			() -> go(copy - 1));
		if (copy > 1) {
			set(22, Icon.of(Items.BELL).name("&6Back to the site").lore("&7Straight up, past every copy between.", "", "&eClick to go"), () -> go(0));
		}
	}

	private void go(int to) {
		player.closeContainer();
		if (to <= 0) {
			CopyWorlds.home(player);
		} else {
			CopyWorlds.send(player, to);
		}
	}
}
