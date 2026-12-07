package com.civilcraft.settlement.war;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The defender's two siege windows: days across, hours down. Left click sets the first window, right click the second. */
final class WindowMenu extends Menu {
	private static final int[] COLUMNS = {2, 4, 6};

	private final War war;

	private WindowMenu(ServerPlayer player, War war) {
		super(player, "&8Siege windows", 6);
		this.war = war;
	}

	static void open(ServerPlayer player, War war) {
		new WindowMenu(player, war).open();
	}

	@Override
	protected void draw() {
		border(Icon.filler());
		backButton(45);
		LocalDate declared = Instant.ofEpochMilli(war.declaredAt).atZone(Wars.ZONE).toLocalDate();
		long now = System.currentTimeMillis();
		for (int column = 0; column < COLUMNS.length; column++) {
			LocalDate day = declared.plusDays(2 + column);
			set(COLUMNS[column], Icon.of(Items.CLOCK).name("&e" + day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
				+ " " + day.getDayOfMonth() + "/" + day.getMonthValue()));
			for (int hour = WarRules.FIRST_WINDOW_HOUR; hour <= WarRules.LAST_WINDOW_HOUR; hour++) {
				long start = WarRules.at(day, hour, Wars.ZONE);
				int slot = COLUMNS[column] + 9 * (hour - WarRules.FIRST_WINDOW_HOUR + 1);
				String label = hour + ":00";
				if (start == war.windows[0] || start == war.windows[1]) {
					boolean first = start == war.windows[0];
					set(slot, (first ? Icon.of(Items.STAINED_GLASS_PANE.lime()) : Icon.of(Items.STAINED_GLASS_PANE.cyan())).name("&a" + label)
						.lore(first ? "&7First window" : "&7Second window").glint());
				} else if (WarRules.windowProblem(start, war.declaredAt, now, Wars.ZONE) != null) {
					set(slot, Icon.of(Items.STAINED_GLASS_PANE.gray()).name("&8" + label));
				} else {
					set(slot, Icon.of(Items.STAINED_GLASS_PANE.white()).name("&f" + label).lore("&aLeft click: first window", "&aRight click: second window"), click ->
						choose(click.isRight ? war.windows[0] : start, click.isRight ? start : war.windows[1]));
				}
			}
		}
		set(49, Icon.of(Items.BELL).name("&eSiege windows").lore("&7Each lasts one hour. Attackers must hold your",
			"&7Cornerstone for 10 minutes in total across both.", "&7Locked an hour before the first window."));
	}

	private void choose(long first, long second) {
		String problem = Wars.setWindows(player, war, first, second);
		if (problem != null) {
			Txt.send(player, "&c" + problem);
		}
		refresh();
	}
}
