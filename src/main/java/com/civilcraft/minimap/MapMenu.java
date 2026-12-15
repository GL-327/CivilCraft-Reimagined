package com.civilcraft.minimap;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The maps: the corner map, the survey chart and its zoom, and the waypoints. */
final class MapMenu extends Menu {
	MapMenu(ServerPlayer player) {
		super(player, "Maps", 3);
	}

	@Override
	protected void draw() {
		Minimap.Prefs prefs = Minimap.prefs(player);
		set(10, Icon.of(Items.MAP).name("&aCorner map " + (prefs.hud ? "&aon" : "&coff"))
			.lore("&7The ground round you in the top left,", "&7with your team, your waypoints and events.", "",
				"&eLeft click &7to turn it " + (prefs.hud ? "off" : "on"), "&eRight click &7to make it " + (prefs.big ? "smaller" : "bigger")), click -> {
					if (click.isRight) {
						Minimap.toggleSize(player);
					} else {
						Minimap.toggleHud(player);
					}
					refresh();
				});
		set(12, Icon.of(Items.FILLED_MAP).name("&6Survey chart " + (prefs.chart ? "&aopen" : "&7closed"))
			.lore("&7Everywhere your chip has filed,", "&7over the middle of the screen.", "&8You can walk with it open.", "",
				"&eClick &7to " + (prefs.chart ? "close" : "open") + " it", "&8/map world does the same"), () -> {
					Minimap.toggleChart(player);
					close();
				});
		int zoom = Minimap.ZOOMS[Math.clamp(prefs.zoom, 0, Minimap.ZOOMS.length - 1)];
		set(14, Icon.of(Items.SPYGLASS).name("&eZoom: &f" + zoom + " &7blocks a square")
			.lore("&7The chart shows &f" + zoom * Minimap.CHART_TILES + " &7blocks across.", "",
				"&eLeft click &7to zoom out", "&eRight click &7to zoom in"), click -> {
					Minimap.zoom(player, click.isRight ? -1 : 1, false);
					refresh();
				});
		set(16, Icon.of(Items.LODESTONE).name("&dWaypoints")
			.lore("&7You have &f" + Waypoints.owned(player.getUUID()).size() + "&7. The next costs &6"
				+ Txt.num(Waypoints.price(player.getUUID())) + " coins&7.", "", "&eClick &7to manage them"), () -> Waypoints.open(player));
	}
}
