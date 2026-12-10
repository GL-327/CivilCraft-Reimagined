package com.civilcraft.world.tunnel.run;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.world.tunnel.CopyWorlds;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The desk at the gate: what signing on costs, how deep this contractor has been, and the button. */
final class GateMenu extends Menu {
	GateMenu(ServerPlayer player) {
		super(player, "&bThe Way Out", 3);
		autoRefresh(20);
	}

	@Override
	protected void draw() {
		set(21, Icon.of(Items.ENDER_EYE).name("&bWalk in").lore("&7Through to copy 1, on foot.", "&7No fee and no team.", "", "&eClick to go"), () -> {
			player.closeContainer();
			CopyWorlds.send(player, 1);
		});
		int walked = CopyWorlds.deepest(player);
		if (walked > 1) {
			set(23, Icon.of(Items.ENDER_PEARL).name("&bBack down").lore("&7To copy " + walked + ", the deepest you have walked.", "", "&eClick to go"), () -> {
				player.closeContainer();
				CopyWorlds.send(player, walked);
			});
		}
		set(11, Icon.of(Items.GOLD_INGOT).name("&6Transfer fee").lore("&f" + Txt.num(Config.get().transferFee) + " coins"));
		int deepest = Profiles.of(player).get(RunData.KEY).deepest;
		set(13, Icon.of(Items.ENDER_EYE).name("&bDeepest copy").lore(deepest == 0 ? "&7None yet" : "&f" + Txt.roman(deepest)));
		if (TunnelRuns.signedOn(player.getUUID())) {
			List<String> lore = new ArrayList<>();
			lore.add("&7Transfer in &f" + TunnelRuns.signupSeconds() + " &7seconds");
			lore.add("&7Team: &f" + String.join("&7, &f", TunnelRuns.signupNames()));
			set(15, Icon.of(Items.CLOCK).name("&aSigned on").lore(lore));
		} else {
			set(15, Icon.of(Items.EMERALD).name("&a&lSign on").lore("&7Up to 4 people", "", "&eClick to sign on"), () -> {
				TunnelRuns.signOn(player);
				refresh();
			});
		}
	}
}
