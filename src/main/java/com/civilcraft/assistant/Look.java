package com.civilcraft.assistant;

import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

/**
 * How one player's M.I.C.A looks: the colour of her hair and of her eyes, and what she wears. Saved with the profile. Her pictures are
 * drawn in greys where the colours go, so any colour works without a new picture.
 */
public final class Look {
	/** A colour with a name, to pick from. */
	public record Swatch(String name, int rgb) {
	}

	/** Something she can wear: the form of the part it draws, what the menu calls it, how a sentence says it, and whether only staff may choose it. */
	public record Piece(String id, String label, String worn, boolean staff) {
		public Piece(String id, String label, String worn) {
			this(id, label, worn, false);
		}
	}

	public static final List<Swatch> HAIR = List.of(
		new Swatch("Lilac", 0xB98CE0), new Swatch("Orchid", 0xE79AD6), new Swatch("Rose", 0xE08AA6), new Swatch("Blossom", 0xF6B3CF),
		new Swatch("Plum", 0x8A5AA8), new Swatch("Silver", 0xD8DCEC), new Swatch("Snow", 0xF4F4FA), new Swatch("Honey", 0xE8C873),
		new Swatch("Copper", 0xD07A4A), new Swatch("Chestnut", 0x8A5A44), new Swatch("Raven", 0x4A4458), new Swatch("Mint", 0x9FE0C4),
		new Swatch("Sky", 0x8FC6F2), new Swatch("Scarlet", 0xD8454F));
	public static final List<Swatch> EYES = List.of(
		new Swatch("Pink", 0xFF5FB0), new Swatch("Red", 0xF0406E), new Swatch("Amber", 0xFFB347), new Swatch("Gold", 0xFFD24A),
		new Swatch("Green", 0x5FD38A), new Swatch("Teal", 0x3FC8C0), new Swatch("Blue", 0x5AA8FF), new Swatch("Violet", 0xB06AFF),
		new Swatch("Grey", 0xB8C0D0));
	public static final List<Piece> TOPS = List.of(new Piece("blouse", "Blouse", "a blouse"), new Piece("tucked", "Tucked blouse", "a tucked-in blouse"),
		new Piece("tube", "Tube top", "a tube top", true));
	public static final List<Piece> BOTTOMS = List.of(
		new Piece("skirt", "Skirt", "a skirt"), new Piece("skirt_short", "Short skirt", "a short skirt"),
		new Piece("skirt_long", "Long skirt", "a long skirt"), new Piece("shorts", "Shorts", "shorts"));
	public static final List<Piece> LEGS = List.of(
		new Piece("thigh_highs", "Thigh-high stockings", "thigh-high stockings"), new Piece("tights", "Tights", "tights"),
		new Piece("socks", "Knee socks", "knee socks"), new Piece("bare", "Bare legs", "bare legs"));
	/** A colour darker than this in every channel is lifted, or her hair would be a black shape. */
	static final int DARKEST = 0x58;

	public int hair = HAIR.getFirst().rgb();
	public int eyes = EYES.getFirst().rgb();
	public String top = "blouse";
	public String bottom = BOTTOMS.getFirst().id();
	public String legs = LEGS.getFirst().id();
	/** True once the player has been shown the choice. Nobody is asked twice. */
	public boolean chosen;

	/** A colour from what a player typed: a name from the list, or six hex digits with or without the hash. */
	static OptionalInt colour(String typed, List<Swatch> named) {
		String text = typed.strip();
		for (Swatch swatch : named) {
			if (swatch.name().equalsIgnoreCase(text)) {
				return OptionalInt.of(swatch.rgb());
			}
		}
		String digits = text.startsWith("#") ? text.substring(1) : text;
		if (digits.length() != 6) {
			return OptionalInt.empty();
		}
		try {
			return OptionalInt.of(readable(HexFormat.fromHexDigits(digits)));
		} catch (IllegalArgumentException notHex) {
			return OptionalInt.empty();
		}
	}

	/** The same colour, brightened if it is too dark to see her by. */
	static int readable(int rgb) {
		int r = rgb >> 16 & 0xFF;
		int g = rgb >> 8 & 0xFF;
		int b = rgb & 0xFF;
		int brightest = Math.max(r, Math.max(g, b));
		if (brightest >= DARKEST) {
			return rgb & 0xFFFFFF;
		}
		if (brightest == 0) {
			return DARKEST << 16 | DARKEST << 8 | DARKEST;
		}
		return r * DARKEST / brightest << 16 | g * DARKEST / brightest << 8 | b * DARKEST / brightest;
	}

	static String hex(int rgb) {
		return String.format(Locale.ROOT, "%06x", rgb & 0xFFFFFF);
	}

	/** The name of the listed colour nearest to this one, in lower case: what she would call it. */
	static String nameOf(int rgb, List<Swatch> named) {
		Swatch best = named.getFirst();
		long least = Long.MAX_VALUE;
		for (Swatch swatch : named) {
			long dr = (swatch.rgb() >> 16 & 0xFF) - (rgb >> 16 & 0xFF);
			long dg = (swatch.rgb() >> 8 & 0xFF) - (rgb >> 8 & 0xFF);
			long db = (swatch.rgb() & 0xFF) - (rgb & 0xFF);
			long far = dr * dr + dg * dg + db * db;
			if (far < least) {
				least = far;
				best = swatch;
			}
		}
		return best.name().toLowerCase(Locale.ROOT);
	}

	private static String worn(List<Piece> pieces, String id) {
		for (Piece piece : pieces) {
			if (piece.id().equals(id)) {
				return piece.worn();
			}
		}
		return pieces.getFirst().worn();
	}

	/** Her look in words, for the model: "lilac hair and pink eyes, a blouse, a skirt and thigh-high stockings". */
	String describe() {
		return nameOf(hair, HAIR) + " hair and " + nameOf(eyes, EYES) + " eyes, " + worn(TOPS, top) + ", " + worn(BOTTOMS, bottom) + " and " + worn(LEGS, legs);
	}
}
