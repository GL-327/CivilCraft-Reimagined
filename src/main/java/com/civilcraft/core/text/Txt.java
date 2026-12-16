package com.civilcraft.core.text;

import com.civilcraft.core.Tasks;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;

/** Text helpers: colour codes, number formats and the standard way to talk to players. */
public final class Txt {
	// Lore and names are italic by default, which is never what we want.
	private static final Style BASE = Style.EMPTY.withItalic(false);
	private static final String[] ROMAN_SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
	private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
	private static final String[] COMPACT_UNITS = {"", "k", "M", "B", "T"};

	public static final Component PREFIX = of("&6CC &8» &r");

	private Txt() {
	}

	/** Parses {@code &a}, {@code &l}, {@code &r} and {@code &#rrggbb}. A colour code clears earlier styles, like vanilla. */
	public static Component of(String text) {
		MutableComponent root = Component.empty().withStyle(BASE);
		Style style = BASE;
		StringBuilder run = new StringBuilder();
		int i = 0;
		while (i < text.length()) {
			char c = text.charAt(i);
			if (c == '&' && i + 1 < text.length()) {
				int hex = hexColorAt(text, i + 1);
				ChatFormatting format = hex < 0 ? ChatFormatting.getByCode(text.charAt(i + 1)) : null;
				if (hex >= 0 || format != null) {
					flush(root, run, style);
					if (hex >= 0) {
						style = BASE.withColor(hex);
						i += 8;
					} else {
						style = format == ChatFormatting.RESET ? BASE : style.applyLegacyFormat(format);
						i += 2;
					}
					continue;
				}
			}
			run.append(c);
			i++;
		}
		flush(root, run, style);
		return root;
	}

	public static Component gradient(String text, int fromRgb, int toRgb) {
		MutableComponent root = Component.empty().withStyle(BASE);
		int last = Math.max(1, text.length() - 1);
		for (int i = 0; i < text.length(); i++) {
			root.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(BASE.withColor(blend(fromRgb, toRgb, i / (double) last))));
		}
		return root;
	}

	/** Whole numbers with separators ("12,500"); small fractional values keep one decimal. */
	public static String num(double value) {
		if (Math.abs(value) >= 100 || value == Math.rint(value)) {
			return String.format(Locale.ROOT, "%,.0f", value);
		}
		return trimZero(String.format(Locale.ROOT, "%,.1f", value));
	}

	/** "999", "12.5k", "1.2M", "3B". */
	public static String compact(double value) {
		double abs = Math.abs(value);
		if (abs < 1000) {
			return num(value);
		}
		int unit = 0;
		double scaled = abs;
		while (unit < COMPACT_UNITS.length - 1 && scaled >= 1000) {
			scaled /= 1000;
			unit++;
		}
		// 999,960 must read "1M", not "1000k".
		if (unit < COMPACT_UNITS.length - 1 && Math.round(scaled * 10) / 10.0 >= 1000) {
			scaled /= 1000;
			unit++;
		}
		String text = trimZero(String.format(Locale.ROOT, "%.1f", scaled)) + COMPACT_UNITS[unit];
		return value < 0 ? "-" + text : text;
	}

	/** The two largest units: "2d 3h", "2h 5m", "5m 30s", "45s". */
	public static String time(long seconds) {
		long s = Math.max(0, seconds);
		if (s >= 86400) {
			return unit(s / 86400, "d", s % 86400 / 3600, "h");
		}
		if (s >= 3600) {
			return unit(s / 3600, "h", s % 3600 / 60, "m");
		}
		if (s >= 60) {
			return unit(s / 60, "m", s % 60, "s");
		}
		return s + "s";
	}

	public static String roman(int value) {
		if (value < 1 || value > 3999) {
			return String.valueOf(value);
		}
		StringBuilder out = new StringBuilder();
		int rest = value;
		for (int i = 0; i < ROMAN_VALUES.length; i++) {
			while (rest >= ROMAN_VALUES[i]) {
				out.append(ROMAN_SYMBOLS[i]);
				rest -= ROMAN_VALUES[i];
			}
		}
		return out.toString();
	}

	public static Component bar(double fraction, int width, int fullRgb, int emptyRgb) {
		int filled = (int) Math.round(Math.max(0, Math.min(1, fraction)) * width);
		return Component.empty().withStyle(BASE)
			.append(Component.literal("|".repeat(filled)).withStyle(BASE.withColor(fullRgb)))
			.append(Component.literal("|".repeat(width - filled)).withStyle(BASE.withColor(emptyRgb)));
	}

	public static void send(ServerPlayer player, String text) {
		player.sendSystemMessage(Component.empty().append(PREFIX).append(of(text)));
	}

	/**
	 * A short line over the hotbar for a couple of seconds. It goes through the stat line, which is sent on the same channel
	 * twice a second and wiped anything sent straight past it before it could be read.
	 */
	public static void actionBar(ServerPlayer player, String text) {
		com.civilcraft.core.hud.ActionBar.flash(player, of(text), ACTION_BAR_TICKS);
	}

	/** How long a line given to {@link #actionBar} stays: about as long as the game keeps one of its own. */
	static final int ACTION_BAR_TICKS = 50;

	public static void broadcast(String text) {
		Tasks.server().getPlayerList().broadcastSystemMessage(Component.empty().append(PREFIX).append(of(text)), false);
	}

	public static void title(ServerPlayer player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
		player.connection.send(new ClientboundSetSubtitleTextPacket(of(subtitle)));
		player.connection.send(new ClientboundSetTitleTextPacket(of(title)));
	}

	private static void flush(MutableComponent root, StringBuilder run, Style style) {
		if (!run.isEmpty()) {
			root.append(Component.literal(run.toString()).withStyle(style));
			run.setLength(0);
		}
	}

	/** The colour of a {@code #rrggbb} code that starts at {@code index} (after the '&'), or -1. */
	private static int hexColorAt(String text, int index) {
		if (text.charAt(index) != '#' || index + 7 > text.length()) {
			return -1;
		}
		try {
			return Integer.parseInt(text.substring(index + 1, index + 7), 16);
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static int blend(int from, int to, double t) {
		int r = (int) Math.round(((from >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
		int g = (int) Math.round(((from >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
		int b = (int) Math.round((from & 255) * (1 - t) + (to & 255) * t);
		return (r << 16) | (g << 8) | b;
	}

	private static String unit(long big, String bigUnit, long small, String smallUnit) {
		return small == 0 ? big + bigUnit : big + bigUnit + " " + small + smallUnit;
	}

	private static String trimZero(String text) {
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}
}
