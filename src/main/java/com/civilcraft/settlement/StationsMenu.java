package com.civilcraft.settlement;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.station.StationType;
import com.civilcraft.world.station.StationTypes;
import com.civilcraft.world.station.Stations;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The stations a settlement can put up, by tier. */
final class StationsMenu extends Menu {
	private final Settlement settlement;

	private StationsMenu(ServerPlayer player, Settlement settlement) {
		super(player, "&8Stations of " + settlement.name, 3);
		this.settlement = settlement;
	}

	static void open(ServerPlayer player, Settlement settlement) {
		new StationsMenu(player, settlement).open();
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		backButton(22);
		closeButton(26);
		int slot = 10;
		for (Tiers.Tier tier : Tiers.ALL) {
			for (String id : tier.stations()) {
				StationType type = StationTypes.get(id);
				if (type == null || !type.settlementsMayPlace()) {
					continue;
				}
				boolean unlocked = tier.level() <= settlement.tier;
				boolean placed = Stations.ofType(type).stream().anyMatch(s -> settlement.id.equals(s.get(Cornerstone.OWNER_KEY)));
				List<String> lines = new ArrayList<>();
				lines.add(unlocked ? (placed ? "&7Already in town." : "&aUnlocked.") : "&cUnlocks at " + tier.name() + ".");
				if (unlocked && !placed) {
					lines.add("&7Aim at the ground, then click.");
				}
						set(slot++, Icon.of(unlocked ? Items.LECTERN : Items.BARRIER).name(type.name()).lore(lines), () -> {
					if (unlocked && !placed) {
						close();
						String problem = TownBoard.place(player, settlement, type);
						Txt.send(player, problem != null ? "&c" + problem : "&7Placed " + type.name() + "&7.");
					}
				});
			}
		}
	}
}
