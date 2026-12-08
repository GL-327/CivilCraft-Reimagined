package com.civilcraft.world.tunnel.run;

import com.civilcraft.core.gui.Confirm;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The two choices at an open tunnel. Each asks again before it does anything. */
final class TunnelMenu extends Menu {
	private final Run run;

	TunnelMenu(ServerPlayer player, Run run) {
		super(player, "&bOrigin", 3);
		this.run = run;
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		set(11, Icon.of(Items.ENDER_EYE).name("&bContinue to origin").lore("&7The tunnel is open.", "", "&eClick to choose"),
			() -> Confirm.ask(player, "&bContinue to origin", Icon.of(Items.ENDER_EYE).name("&bContinue to origin").lore("&7Your team goes with you."), run::next));
		set(15, Icon.of(Items.BELL).name("&6Signal for recovery").lore("&7Return to the site with the case.", "", "&eClick to choose"),
			() -> Confirm.ask(player, "&6Signal for recovery", Icon.of(Items.BELL).name("&6Signal for recovery").lore("&7Your team goes with you."), run::recover));
		closeButton(22);
	}
}
