package com.civilcraft.items.mastery;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.Layout;
import com.civilcraft.core.gui.Menu;
import com.civilcraft.core.text.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** {@code /mastery}: one icon per weapon type with its level, progress, kinds killed and next bonus. */
final class MasteryMenu extends Menu {
	private static final int BAR_WIDTH = 20;

	private MasteryMenu(ServerPlayer player) {
		super(player, "&8Weapon Mastery", Layout.height(WeaponType.values().length));
	}

	static void open(ServerPlayer player) {
		new MasteryMenu(player).open();
	}

	@Override
	protected void draw() {
		WeaponType[] types = WeaponType.values();
		int[] slots = Layout.grid(1, types.length);
		for (int i = 0; i < slots.length; i++) {
			set(slots[i], icon(types[i]));
		}
	}

	private Icon icon(WeaponType type) {
		MasteryData.Record record = Mastery.record(player, type);
		int level = MasteryCurve.levelFor(record.xp);
		List<String> lore = new ArrayList<>();
		lore.add("&7Level: &f" + level + "&7/" + MasteryCurve.MAX_LEVEL);
		if (level < MasteryCurve.MAX_LEVEL) {
			int filled = (int) Math.round(BAR_WIDTH * MasteryCurve.progress(record.xp));
			lore.add("&a" + "|".repeat(filled) + "&8" + "|".repeat(BAR_WIDTH - filled) + " &f" + Txt.num(record.xp)
				+ "&7/&f" + Txt.num(MasteryCurve.totalFor(level + 1)));
		}
		lore.add("&7Kinds killed: &f" + record.kinds.size());
		lore.add("&7Damage dealt: &f" + Txt.num(record.damage));
		lore.add("&7Bonus now: &f+" + Txt.num(level * MasteryCurve.DAMAGE_PERCENT_PER_LEVEL) + "% damage"
			+ (MasteryCurve.milestones(level) > 0 ? "&7, &f+" + Txt.num(MasteryCurve.milestones(level) * type.milestoneAmount) + " " + type.milestoneStat.displayName() : ""));
		if (level < MasteryCurve.MAX_LEVEL) {
			int next = (level / MasteryCurve.MILESTONE_EVERY + 1) * MasteryCurve.MILESTONE_EVERY;
			lore.add("&7Level " + (level + 1) + ": &f+" + Txt.num(MasteryCurve.DAMAGE_PERCENT_PER_LEVEL) + "% damage");
			lore.add("&7Level " + next + ": &f+" + Txt.num(type.milestoneAmount) + " " + type.milestoneStat.displayName());
		}
		return Icon.of(type.icon).name("&f" + type.displayName + " &7Lv &f" + level).lore(lore);
	}
}
