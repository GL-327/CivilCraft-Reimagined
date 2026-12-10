package com.civilcraft.slayer;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Loot;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;

/** Menu text shared by the altar and the /slayer overview. */
final class SlayerText {
	private SlayerText() {
	}

	/** One line per drop: "8-16x Grave Silt" for guaranteed ones, "35% Rot Tusk" for chances. */
	static List<String> dropLines(Loot loot) {
		List<String> lines = new ArrayList<>();
		for (Loot.Drop drop : loot.drops()) {
			String name = itemName(drop.item());
			if (drop.chance() >= 1) {
				String count = drop.min() == drop.max() ? String.valueOf(drop.min()) : drop.min() + "-" + drop.max();
				lines.add("&7- &f" + count + "x " + name);
			} else {
				String chance = drop.chance() * 100 < 1 ? String.format(Locale.ROOT, "%.1f", drop.chance() * 100) : Txt.num(Math.round(drop.chance() * 100));
				String count = drop.max() > 1 ? " " + drop.min() + "-" + drop.max() + "x" : "";
				lines.add("&7- &e" + chance + "%" + count + " &f" + name);
			}
		}
		return lines;
	}

	/** What a tier costs, needs and pays, as menu lore. */
	static List<String> tierLines(SlayerTier tier) {
		List<String> lines = new ArrayList<>();
		lines.add("&7Matched gear: &f" + tier.gear().label);
		lines.add("&7Boss: " + Stat.HEALTH.code() + Txt.compact(tier.boss().profile().maxHp()) + " HP");
		lines.add("&7Fee: &e" + Txt.num(tier.fee()) + " coins");
		lines.add("&7Charge: &f" + Txt.num(tier.kills()) + " kills");
		lines.add("&7Reward: &d" + Txt.num(tier.xp()) + " XP &7and &e" + Txt.num(tier.coins()) + " coins");
		return lines;
	}

	static String bar(double fraction, int width) {
		int filled = (int) Math.round(Math.clamp(fraction, 0, 1) * width);
		return "&a" + "|".repeat(filled) + "&8" + "|".repeat(width - filled);
	}

	private static String itemName(String id) {
		ItemStack stack = Loot.resolve(id, 1);
		if (stack != null) {
			return ChatFormatting.stripFormatting(stack.getHoverName().getString());
		}
		String plain = id.contains(":") ? id.substring(id.lastIndexOf(':') + 1) : id;
		StringBuilder out = new StringBuilder();
		for (String word : plain.split("_")) {
			out.append(out.isEmpty() ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
		}
		return out.toString();
	}
}
