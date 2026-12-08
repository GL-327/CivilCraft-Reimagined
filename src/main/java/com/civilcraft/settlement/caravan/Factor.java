package com.civilcraft.settlement.caravan;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.text.Txt;
import com.civilcraft.vfx.Billboard;
import com.civilcraft.world.station.Dressing;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

/** Morrow, the Caravan Factor at the Capitol market: an admin-placed NPC who buys the goods of caravans bound for the Capitol. */
final class Factor {
	private static final int REFRESH_TICKS = 100;

	private Factor() {
	}

	static void register() {
		StationTypes.register(StationType.of("caravan_factor", "&6Morrow")
			.npc(VillagerProfession.CARTOGRAPHER)
			.prompt("Deliver")
			.dress((host, station) -> {
				Billboard label = Dressing.label(host, 2.3, lines());
				host.every(REFRESH_TICKS, () -> label.setLines(lines()));
			})
			.onUse((player, station) -> {
				if (!Caravans.deliverToFactor(player, station.anchor())) {
					Txt.send(player, "&6Morrow: &7Bring me a caravan of Trade Goods. My purse for today is &6" + Txt.num(Caravans.budgetLeft()) + "&7.");
				}
			}));
	}

	private static List<Component> lines() {
		return List.of(Txt.of("&6&lMorrow, Caravan Factor"), Txt.of("&8Receiving"),
			Txt.of("&7Purse today &6" + Txt.compact(Caravans.budgetLeft()) + "&8/&6" + Txt.compact(Config.get().caravanDailyBudget)));
	}
}
