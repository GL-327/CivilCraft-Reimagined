package com.civilcraft.slayer;

import com.civilcraft.core.text.Txt;
import com.civilcraft.mobs.Loot;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Words and small drawings the bounty menus share. Every family keeps one colour everywhere: its text, its panes, its
 * charge bar and its altar flame.
 */
final class SlayerText {
	/** Wide enough to read at a glance, short enough to sit on one tooltip line. */
	static final int BAR_WIDTH = 20;
	/** The bounty desk's own colour, taken from the altar's idle ember. */
	static final String HOUSE = "&#ff8a2a";
	private static final String BLOCK = "■";

	private SlayerText() {
	}

	/** The family's colour as a text code. */
	static String colour(SlayerFamily family) {
		return String.format(Locale.ROOT, "&#%06x", family.colour() & 0xFFFFFF);
	}

	/** A glass pane in the family's colour, for the bars of its own screen. */
	static Item pane(SlayerFamily family) {
		return Items.STAINED_GLASS_PANE.pick(switch (family.mobs()) {
			case ZOMBIE -> DyeColor.GREEN;
			case SPIDER -> DyeColor.PURPLE;
			case SKELETON -> DyeColor.WHITE;
			case SLIME -> DyeColor.LIME;
			case ENDERMAN -> DyeColor.MAGENTA;
			case WARDEN -> DyeColor.CYAN;
			case PIGLIN -> DyeColor.YELLOW;
			default -> DyeColor.GRAY;
		});
	}

	/** A bar of blocks: the filled share in {@code colour}, the rest in dark gray. */
	static String bar(double fraction, int width, String colour) {
		int filled = (int) Math.round(Math.clamp(fraction, 0, 1) * width);
		return colour + BLOCK.repeat(filled) + "&8" + BLOCK.repeat(width - filled);
	}

	/** "III" for a level, "none" before the first one. */
	static String level(int level) {
		return level == 0 ? "none" : Txt.roman(level);
	}

	/** The level, a bar to the next one and what is left to earn, or a note that the top has been reached. */
	static List<String> levelLines(SlayerFamily family, long xp) {
		int level = Levels.forXp(xp);
		List<String> lines = new ArrayList<>();
		lines.add("&7Bounty level: &f" + level(level) + " &8of " + Txt.roman(Levels.MAX));
		if (level >= Levels.MAX) {
			lines.add(bar(1, BAR_WIDTH, colour(family)));
			lines.add("&7Top level. &f" + Txt.num(xp) + " XP &7on file.");
			return lines;
		}
		long from = Levels.xpFor(level);
		long to = Levels.xpFor(level + 1);
		lines.add(bar((double) (xp - from) / (to - from), BAR_WIDTH, colour(family)));
		lines.add("&f" + Txt.num(xp - from) + "&7/&f" + Txt.num(to - from) + " XP &7to level " + Txt.roman(level + 1));
		return lines;
	}

	/** The specimen at one tier: how tough it is, what gear the desk expects and what the contract costs and pays. */
	static List<String> tierLines(SlayerTier tier, long fee) {
		List<String> lines = new ArrayList<>();
		lines.add("&7Health: " + Stat.HEALTH.code() + Stat.HEALTH.symbol() + " " + Txt.compact(tier.boss().profile().maxHp()));
		lines.add("&7Damage: " + Stat.DAMAGE.code() + Stat.DAMAGE.symbol() + " " + Txt.compact(tier.boss().profile().damage()) + " &7a hit");
		lines.add("&7Fitted for &f" + tier.gear().label + " &7gear");
		lines.add("");
		lines.add("&7Fee: &e" + Txt.num(fee) + " coins" + (fee < tier.fee() ? " &8(was " + Txt.num(tier.fee()) + ")" : ""));
		lines.add("&7Charge: &f" + Txt.num(tier.kills()) + " &7kills");
		lines.add("&7Pay: &e" + Txt.num(tier.coins()) + " coins &7and &f" + Txt.num(tier.xp()) + " bounty XP");
		return lines;
	}

	/** One line per thing a tier asks for, ticked when the player has it. */
	static List<String> conditionLines(List<SlayerFamily.Condition> conditions) {
		List<String> lines = new ArrayList<>();
		for (SlayerFamily.Condition condition : conditions) {
			String text = condition.text().substring(0, 1).toUpperCase(Locale.ROOT) + condition.text().substring(1);
			lines.add((condition.met() ? "&a✔ &7" : "&c✘ &7") + text);
		}
		return lines;
	}

	/** One line per drop: "Grave Silt x8-16" for certain ones, "Rot Tusk 35%" for chances. */
	static List<String> dropLines(Loot loot) {
		List<String> lines = new ArrayList<>();
		for (Loot.Drop drop : loot.drops()) {
			String name = itemName(drop.item());
			if (drop.chance() >= 1) {
				String count = drop.min() == drop.max() ? String.valueOf(drop.min()) : drop.min() + "-" + drop.max();
				lines.add("&8  &f" + name + " &8x" + count);
			} else {
				double percent = drop.chance() * 100;
				String chance = percent < 1 ? String.format(Locale.ROOT, "%.1f", percent) : Txt.num(Math.round(percent));
				String count = drop.max() > 1 ? " &8x" + drop.min() + "-" + drop.max() : "";
				lines.add("&8  &f" + name + count + " " + (percent < 1 ? "&d" : percent < 10 ? "&e" : "&7") + chance + "%");
			}
		}
		return lines;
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
