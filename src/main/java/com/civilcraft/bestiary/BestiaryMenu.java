package com.civilcraft.bestiary;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** {@code /bestiary}: one icon per family with its kills, progress to the next tier and every tier's reward. */
final class BestiaryMenu extends Menu {
	private static final int BAR_WIDTH = 20;

	private BestiaryMenu(ServerPlayer player) {
		super(player, "&8Bestiary", Layout.height(BestiaryFamily.values().length));
	}

	static void open(ServerPlayer player) {
		new BestiaryMenu(player).open();
	}

	@Override
	protected void draw() {
		BestiaryFamily[] families = BestiaryFamily.values();
		int[] slots = Layout.grid(1, families.length);
		for (int i = 0; i < slots.length; i++) {
			set(slots[i], icon(families[i]));
		}
	}

	private Icon icon(BestiaryFamily family) {
		long kills = Bestiary.kills(player, family);
		int tier = Bestiary.tierOf(kills);
		List<String> lore = new ArrayList<>();
		lore.add("&7Kills: &f" + Txt.num(kills) + " &7Tier: &f" + (tier == 0 ? "none" : Txt.roman(tier)));
		if (tier < Bestiary.MAX_TIER) {
			long low = tier == 0 ? 0 : Bestiary.threshold(tier);
			long high = Bestiary.threshold(tier + 1);
			int filled = (int) Math.round(BAR_WIDTH * (double) (kills - low) / (high - low));
			lore.add("&a" + "|".repeat(filled) + "&8" + "|".repeat(BAR_WIDTH - filled) + " &f" + Txt.num(kills) + "&7/&f" + Txt.num(high));
		}
		lore.add("");
		for (int t = 1; t <= Bestiary.MAX_TIER; t++) {
			String reward = "+" + t + " Magic Find vs " + family.displayName + ", " + Txt.num(Bestiary.coins(t)) + " coins"
				+ (Bestiary.healthAt(t) > Bestiary.healthAt(t - 1) ? ", +1 HP" : "") + (Bestiary.strengthAt(t) > 0 ? ", +1 STR" : "");
			lore.add((t <= tier ? "&a" : "&8") + Txt.roman(t) + " &7(" + Txt.num(Bestiary.threshold(t)) + ") " + (t <= tier ? "&f" : "&8") + reward);
		}
		return Icon.of(family.icon).name("&f" + family.displayName).lore(lore);
	}
}
