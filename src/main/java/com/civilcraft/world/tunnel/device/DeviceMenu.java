package com.civilcraft.world.tunnel.device;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.world.tunnel.Depth;
import com.civilcraft.world.tunnel.Tunnel;
import eu.pb4.sgui.api.ClickType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The device's one menu: every copy by band, where you are, the guard at the edge of your band and Return. */
final class DeviceMenu extends PagedMenu<Integer> {
	private static final int HERE_SLOT = 2;
	private static final int GUARD_SLOT = 4;
	private static final int RETURN_SLOT = 8;

	private DeviceMenu(ServerPlayer player) {
		super(player, "&bTransit Device");
	}

	static void open(ServerPlayer player) {
		new DeviceMenu(player).open();
	}

	@Override
	protected List<Integer> entries() {
		List<Integer> copies = new ArrayList<>();
		for (int copy = 1; copy <= Depth.LAST_OPEN; copy++) {
			copies.add(copy);
		}
		return copies;
	}

	@Override
	protected List<Tab<Integer>> tabs() {
		List<Tab<Integer>> tabs = new ArrayList<>();
		int guards = Travel.data(player).guards;
		for (int band = 1; band <= DeviceRules.BANDS; band++) {
			int each = band;
			Icon icon = band <= DeviceRules.openBands(guards) ? Icon.of(Items.ENDER_EYE) : Icon.gui("locked");
			tabs.add(new Tab<>(icon.name("&bCopies " + DeviceRules.first(band) + " to " + DeviceRules.edge(band)), copy -> DeviceRules.bandOf(copy) == each));
		}
		return tabs;
	}

	@Override
	protected int tabSlots() {
		return 1;
	}

	@Override
	protected Icon icon(Integer copy) {
		int guards = Travel.data(player).guards;
		if (!DeviceRules.mayGo(copy, guards)) {
			return Icon.gui("locked").name("&8Copy " + copy).lore("&7Closed to you.",
				"&7Beat the guard at copy " + DeviceRules.edge(DeviceRules.openBands(guards)) + " to open it.");
		}
		boolean here = Tunnel.copyNumber(player.level()) == copy;
		Icon icon = Icon.of(here ? Items.COMPASS : Items.ENDER_PEARL).name("&bCopy " + copy).lore(
			"&7Fidelity &f" + Depth.fidelity(copy) + "%",
			"&7Mobs are level about &f" + Pressure.level(copy),
			"&c" + Pressure.hitsLine(copy),
			"&c" + Pressure.healthLine(copy),
			"&7" + Pressure.namedLine(copy),
			"",
			here ? "&aYou are here" : "&eClick to go");
		return here ? icon.glint() : icon;
	}

	@Override
	protected void clicked(Integer copy, ClickType click) {
		if (!DeviceRules.mayGo(copy, Travel.data(player).guards)) {
			return;
		}
		go(copy);
	}

	@Override
	protected void draw() {
		super.draw();
		int here = Tunnel.copyNumber(player.level());
		int guards = Travel.data(player).guards;
		set(HERE_SLOT, Icon.of(Items.RECOVERY_COMPASS).name(here == 0 ? "&bYou are in the server world" : "&bYou are in copy " + here).lore(
			"&7Open to you: copies 1 to &f" + DeviceRules.limit(guards),
			"&7Guards beaten: &f" + guards + " of " + DeviceRules.BANDS));
		int guard = DeviceRules.guardHere(here, guards);
		if (guard != 0) {
			set(GUARD_SLOT, Icon.of(Items.WITHER_SKELETON_SKULL).name("&cWake the guard").lore(
				"&7It waits at the edge of this band.",
				guard >= DeviceRules.BANDS ? "&7It is the last one. Copies 1 to 100 are open to you already."
					: "&7Beat it to open copies " + DeviceRules.first(guard + 1) + " and on.",
				"&7It is a copy of you, geared like a",
				"&7run's keeper at this depth.", "", "&eClick to wake it"), this::wake);
		} else {
			set(GUARD_SLOT, Icon.of(Items.IRON_BARS).name("&7No guard here").lore(
				"&7The guard of a band waits in its last copy:",
				"&7copy " + DeviceRules.edge(DeviceRules.openBands(guards)) + " for you."));
		}
		if (here > 0) {
			set(RETURN_SLOT, Icon.of(Items.BELL).name("&6Return").lore("&7Back to where you left the server world.",
				"&7If that spot is gone you come out at the Capitol.", "", "&eClick to go"), () -> go(0));
		}
	}

	private void go(int target) {
		player.closeContainer();
		Travel.request(player, target);
	}

	private void wake() {
		player.closeContainer();
		String why = Guards.challenge(player);
		if (why != null) {
			Txt.actionBar(player, "&c" + why);
		}
	}
}
