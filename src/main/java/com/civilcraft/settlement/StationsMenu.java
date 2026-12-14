package com.civilcraft.settlement;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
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
		super(player, "&8Stations of " + settlement.name, Layout.height(offers().size()));
		this.settlement = settlement;
	}

	static void open(ServerPlayer player, Settlement settlement) {
		new StationsMenu(player, settlement).open();
	}

	private record Offer(Tiers.Tier tier, StationType type) {
	}

	/** Every station a settlement can place, in the order the tiers unlock them. */
	private static List<Offer> offers() {
		List<Offer> offers = new ArrayList<>();
		for (Tiers.Tier tier : Tiers.ALL) {
			for (String id : tier.stations()) {
				StationType type = StationTypes.get(id);
				if (type != null && type.settlementsMayPlace()) {
					offers.add(new Offer(tier, type));
				}
			}
		}
		return offers;
	}

	@Override
	protected void draw() {
		List<Offer> offers = offers();
		int[] slots = Layout.grid(1, offers.size());
		for (int i = 0; i < slots.length; i++) {
			Tiers.Tier tier = offers.get(i).tier();
			StationType type = offers.get(i).type();
			boolean unlocked = tier.level() <= settlement.tier;
			boolean placed = Stations.ofType(type).stream().anyMatch(s -> settlement.id.equals(s.get(Cornerstone.OWNER_KEY)));
			List<String> lines = new ArrayList<>();
			lines.add(unlocked ? (placed ? "&7Already in town." : "&aUnlocked.") : "&cUnlocks at " + tier.name() + ".");
			if (unlocked && !placed) {
				lines.add("&7Aim at the ground, then click.");
			}
			set(slots[i], (unlocked ? Icon.of(Items.LECTERN) : Icon.gui("locked")).name(type.name()).lore(lines), () -> {
				if (unlocked && !placed) {
					close();
					String problem = TownBoard.place(player, settlement, type);
					Txt.send(player, problem != null ? "&c" + problem : "&7Placed " + type.name() + "&7.");
				}
			});
		}
	}
}
