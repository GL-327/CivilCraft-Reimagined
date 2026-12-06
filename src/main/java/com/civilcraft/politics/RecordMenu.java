package com.civilcraft.politics;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.PagedMenu;
import com.civilcraft.core.text.Txt;
import com.civilcraft.politics.State.Entry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** The public record: the last 50 acts of the government, newest first. */
final class RecordMenu extends PagedMenu<Entry> {
	private static final int WRAP = 40;

	RecordMenu(ServerPlayer player) {
		super(player, "&8Public record", 6);
	}

	@Override
	protected List<Entry> entries() {
		return ActLog.recent();
	}

	@Override
	protected Icon icon(Entry entry) {
		List<String> lines = new ArrayList<>();
		String rest = entry.text;
		while (rest.length() > WRAP) {
			int cut = rest.lastIndexOf(' ', WRAP);
			cut = cut <= 0 ? WRAP : cut;
			lines.add("&f" + rest.substring(0, cut));
			rest = rest.substring(cut).stripLeading();
		}
		lines.add("&f" + rest);
		return Icon.of(Items.PAPER).name("&7" + Txt.time((Government.now() - entry.time) / 1000) + " ago").lore(lines);
	}
}
